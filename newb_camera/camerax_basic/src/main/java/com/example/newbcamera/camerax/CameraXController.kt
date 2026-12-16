package com.example.newbcamera.camerax

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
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
) {
    /** CameraSelector.LENS_FACING_BACK or LENS_FACING_FRONT. */
    var lensFacing = CameraSelector.LENS_FACING_BACK

    private var cameraProvider: ProcessCameraProvider? = null

    // Use case 1: the live preview. PreviewView handles rotation, scaling and
    // front-camera mirroring for us, so there is no matrix code here.
    private val preview = Preview.Builder().build()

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
            provider.bindToLifecycle(lifecycleOwner, selector, preview)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "No camera with lens facing $lensFacing", e)
        }
    }

    private companion object {
        const val TAG = "CameraXController"
    }
}
