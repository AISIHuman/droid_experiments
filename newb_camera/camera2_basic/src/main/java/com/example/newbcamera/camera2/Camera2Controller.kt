package com.example.newbcamera.camera2

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.util.Log
import android.util.Size
import android.view.Surface
import android.view.TextureView

/**
 * Everything Camera2 lives here: pick a camera, open it, and stream the
 * preview into a TextureView.
 *
 * Threading: Camera2 callbacks run on the main thread (context.mainExecutor).
 * They are short, and one thread means open/close can never race.
 */
class Camera2Controller(
    private val context: Context,
    private val textureView: TextureView,
) {
    private val cameraManager = context.getSystemService(CameraManager::class.java)

    /** Which camera to use: LENS_FACING_BACK or LENS_FACING_FRONT. */
    var lensFacing = CameraMetadata.LENS_FACING_BACK

    // True between open() and close(). Lets late callbacks know we gave up.
    private var wantOpen = false

    // Things we create while open, and must release in close().
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var previewSurface: Surface? = null

    // Facts about the open camera, needed for rotation maths.
    private var sensorOrientation = 0
    private var previewSize = Size(0, 0)
    private var afMode = CaptureRequest.CONTROL_AF_MODE_OFF

    /** Start the camera. Call only after CAMERA permission is granted. */
    fun open() {
        wantOpen = true
        // The TextureView's surface may not exist yet; if not, wait for it.
        if (textureView.isAvailable) {
            openCamera()
        } else {
            textureView.surfaceTextureListener = surfaceListener
        }
    }

    /** Stop the camera and free everything. Safe to call twice. */
    fun close() {
        wantOpen = false
        session?.close()
        session = null
        device?.close()
        device = null
        previewSurface?.release()
        previewSurface = null
    }

    /** Flip between back and front camera: close, change lens, open again. */
    fun switchCamera() {
        if (!wantOpen) return
        close()
        lensFacing = if (lensFacing == CameraMetadata.LENS_FACING_BACK) {
            CameraMetadata.LENS_FACING_FRONT
        } else {
            CameraMetadata.LENS_FACING_BACK
        }
        open()
    }

    /** Re-apply the preview matrix, e.g. after the display rotated. */
    fun updatePreviewTransform() {
        val displayDegrees = Orientation.surfaceRotationToDegrees(textureView.display?.rotation ?: Surface.ROTATION_0)
        textureView.setTransform(
            PreviewTransform.build(textureView.width, textureView.height, previewSize, sensorOrientation, displayDegrees)
        )
    }

    // Called when the TextureView's surface is ready or changes size.
    private val surfaceListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
            if (wantOpen) openCamera()
        }

        override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
            updatePreviewTransform()
        }

        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture) = true
        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
    }

    // MainActivity checks the permission before calling open().
    @SuppressLint("MissingPermission")
    private fun openCamera() {
        // 1. Find the camera id that faces the way we want.
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == lensFacing
        } ?: run {
            Log.w(TAG, "No camera with lens facing $lensFacing")
            return
        }

        // 2. Read what we need from this camera's characteristics.
        val chars = cameraManager.getCameraCharacteristics(cameraId)
        sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0
        val sizes = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)!!
        previewSize = pick4by3(sizes.getOutputSizes(SurfaceTexture::class.java), maxWidth = 1920)
        // Continuous auto-focus if the camera has it (fixed-focus front cameras do not).
        val afModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: IntArray(0)
        afMode = if (CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE in afModes) {
            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        } else {
            CaptureRequest.CONTROL_AF_MODE_OFF
        }

        // 3. Open the camera. The result comes back in the callback.
        cameraManager.openCamera(cameraId, context.mainExecutor, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                if (!wantOpen) { camera.close(); return } // close() was called while opening
                device = camera
                startSession(camera)
            }

            override fun onDisconnected(camera: CameraDevice) {
                camera.close()
                device = null
            }

            override fun onError(camera: CameraDevice, error: Int) {
                Log.e(TAG, "Camera error $error")
                camera.close()
                device = null
            }
        })
    }

    // A session tells the camera which surfaces it will draw into.
    private fun startSession(camera: CameraDevice) {
        // The preview surface wraps the TextureView's SurfaceTexture at our chosen size.
        val texture = textureView.surfaceTexture ?: return
        texture.setDefaultBufferSize(previewSize.width, previewSize.height)
        val surface = Surface(texture)
        previewSurface = surface
        updatePreviewTransform()

        val outputs = listOf(OutputConfiguration(surface))
        val config = SessionConfiguration(
            SessionConfiguration.SESSION_REGULAR,
            outputs,
            context.mainExecutor,
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(newSession: CameraCaptureSession) {
                    if (!wantOpen) { newSession.close(); return }
                    session = newSession
                    startPreview(camera, newSession, surface)
                }

                override fun onConfigureFailed(newSession: CameraCaptureSession) {
                    Log.e(TAG, "Session configuration failed")
                }
            },
        )
        camera.createCaptureSession(config)
    }

    // A repeating request = "keep sending frames to the preview surface".
    private fun startPreview(camera: CameraDevice, session: CameraCaptureSession, surface: Surface) {
        val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
            addTarget(surface)
            set(CaptureRequest.CONTROL_AF_MODE, afMode)
        }.build()
        session.setRepeatingRequest(request, null, null)
    }

    // Largest 4:3 size no wider than maxWidth. Falls back to the first size.
    private fun pick4by3(sizes: Array<Size>, maxWidth: Int = Int.MAX_VALUE): Size =
        sizes.filter { it.width * 3 == it.height * 4 && it.width <= maxWidth }
            .maxByOrNull { it.width * it.height }
            ?: sizes.first()

    private companion object {
        const val TAG = "Camera2Controller"
    }
}
