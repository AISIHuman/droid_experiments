package com.example.newbcamera.camera2

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import android.view.TextureView

/**
 * Everything Camera2 lives here: pick a camera, open it, stream the preview
 * into a TextureView, and take photos.
 *
 * Threading: Camera2 callbacks run on the main thread (context.mainExecutor).
 * They are short, and one thread means open/close can never race. Only the
 * slow part, writing the JPEG to storage, runs on a background thread.
 */
class Camera2Controller(
    private val context: Context,
    private val textureView: TextureView,
    private val deviceOrientation: DeviceOrientation,
    private val onPhotoSaved: (Uri?) -> Unit, // called on the main thread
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
    private var imageReader: ImageReader? = null // receives the JPEG photos

    // Background thread for saving photos, and the main thread for replies.
    private var saveThread: HandlerThread? = null
    private val mainHandler = Handler(context.mainLooper)
    private val photoSaver = PhotoSaver(context)

    // Facts about the open camera, needed for rotation maths.
    private var sensorOrientation = 0
    private var previewSize = Size(0, 0)
    private var afMode = CaptureRequest.CONTROL_AF_MODE_OFF

    /** Start the camera. Call only after CAMERA permission is granted. */
    fun open() {
        wantOpen = true
        saveThread = HandlerThread("PhotoSaver").apply { start() }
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
        // Let a photo that is being saved finish, then close the reader.
        saveThread?.quitSafely()
        saveThread?.join()
        saveThread = null
        imageReader?.close()
        imageReader = null
    }

    /** Take one photo. The result arrives later through onPhotoSaved. */
    fun takePhoto() {
        val camera = device ?: return
        val session = session ?: return
        val reader = imageReader ?: return

        val isFront = lensFacing == CameraMetadata.LENS_FACING_FRONT
        val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
            addTarget(reader.surface)
            set(CaptureRequest.CONTROL_AF_MODE, afMode)
            // Tell the camera how to turn the JPEG so it looks upright.
            set(
                CaptureRequest.JPEG_ORIENTATION,
                Orientation.jpegOrientation(sensorOrientation, deviceOrientation.degrees, isFront),
            )
        }.build()

        // A full camera app would first lock focus and run auto-exposure
        // "precapture" here, and wait for both. We rely on continuous
        // auto-focus and auto-exposure to keep the example short.
        session.capture(request, null, null)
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
        val jpegSize = pick4by3(sizes.getOutputSizes(ImageFormat.JPEG))
        imageReader = createImageReader(jpegSize)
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

        // Two outputs: the preview, and the ImageReader for photos.
        val reader = imageReader ?: return
        val outputs = listOf(OutputConfiguration(surface), OutputConfiguration(reader.surface))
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

    // An ImageReader is a Surface the camera can write JPEGs into.
    private fun createImageReader(size: Size): ImageReader {
        val reader = ImageReader.newInstance(size.width, size.height, ImageFormat.JPEG, 2)
        reader.setOnImageAvailableListener({ r ->
            // Runs on the save thread. Copy the bytes out, then free the Image.
            val bytes = r.acquireNextImage().use { image ->
                val buffer = image.planes[0].buffer
                ByteArray(buffer.remaining()).also { buffer.get(it) }
            }
            val uri = photoSaver.save(bytes)
            mainHandler.post { onPhotoSaved(uri) }
        }, Handler(saveThread!!.looper))
        return reader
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
