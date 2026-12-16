package com.example.newbcamera.camerax

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner

/**
 * Everything CameraX lives here.
 *
 * CameraX works with "use cases": Preview shows frames, ImageCapture takes
 * photos. We bind them to a lifecycle (the activity), and CameraX opens and
 * closes the camera by itself when the activity starts and stops.
 */
class CameraXController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val onPhotoSaved: (Uri?) -> Unit, // called on the main thread
) {
    /** CameraSelector.LENS_FACING_BACK or LENS_FACING_FRONT. */
    var lensFacing = CameraSelector.LENS_FACING_BACK

    private var cameraProvider: ProcessCameraProvider? = null

    // Use case 1: the live preview. PreviewView handles rotation, scaling and
    // front-camera mirroring for us, so there is no matrix code here.
    private val preview = Preview.Builder().build()

    // Use case 2: taking photos.
    private val imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()

    private val photoSaver = PhotoSaver(context)

    /**
     * How the phone is held (Surface.ROTATION_*). CameraX uses it to write the
     * photo upright. Preview does not need it: PreviewView follows the display.
     */
    fun setTargetRotation(rotation: Int) {
        imageCapture.targetRotation = rotation
    }

    /** Take one photo. CameraX saves it and then calls onPhotoSaved. */
    fun takePhoto() {
        imageCapture.takePicture(
            photoSaver.outputOptions(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    onPhotoSaved(output.savedUri)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo failed", exception)
                    onPhotoSaved(null)
                }
            },
        )
    }

    /** Get the camera provider (async), then bind the use cases. */
    fun start() {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            cameraProvider = future.get()
            bindUseCases()
        }, ContextCompat.getMainExecutor(context))
    }

    /** Flip between back and front camera by binding again with the other lens. */
    fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        bindUseCases()
    }

    // Unbind whatever was bound, then bind the use cases to the chosen camera.
    private fun bindUseCases() {
        val provider = cameraProvider ?: return
        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

        provider.unbindAll()
        preview.setSurfaceProvider(previewView.surfaceProvider)
        try {
            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "No camera with lens facing $lensFacing", e)
        }
    }

    private companion object {
        const val TAG = "CameraXController"
    }
}
