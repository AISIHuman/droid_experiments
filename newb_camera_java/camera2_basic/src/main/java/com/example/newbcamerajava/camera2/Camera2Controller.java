package com.example.newbcamerajava.camera2;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.util.Size;
import android.view.Display;
import android.view.Surface;
import android.view.TextureView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Everything Camera2 lives here: pick a camera, open it, stream the preview
 * into a TextureView, and take photos.
 *
 * Threading: Camera2 callbacks run on the main thread (context.getMainExecutor()).
 * They are short, and one thread means open/close can never race. Only the
 * slow part, writing the JPEG to storage, runs on a background thread.
 *
 * Most Camera2 calls throw CameraAccessException if the camera was taken
 * away (for example by another app); we log it and give up.
 */
public class Camera2Controller {

    private static final String TAG = "Camera2Controller";

    private final Context context;
    private final TextureView textureView;
    private final DeviceOrientation deviceOrientation;
    private final Consumer<Uri> onPhotoSaved; // gets the Uri, or null on failure; main thread
    private final CameraManager cameraManager;
    private final Handler mainHandler;
    private final PhotoSaver photoSaver;

    /** Which camera to use: LENS_FACING_BACK or LENS_FACING_FRONT. */
    private int lensFacing = CameraMetadata.LENS_FACING_BACK;

    // True between open() and close(). Lets late callbacks know we gave up.
    private boolean wantOpen = false;

    // Things we create while open, and must release in close().
    @Nullable private CameraDevice device;
    @Nullable private CameraCaptureSession session;
    @Nullable private Surface previewSurface;
    @Nullable private ImageReader imageReader; // receives the JPEG photos
    @Nullable private HandlerThread saveThread; // background thread for saving photos

    // Facts about the open camera, needed for rotation maths.
    private int sensorOrientation = 0;
    private Size previewSize = new Size(0, 0);
    private int afMode = CaptureRequest.CONTROL_AF_MODE_OFF;

    public Camera2Controller(Context context, TextureView textureView,
                             DeviceOrientation deviceOrientation, Consumer<Uri> onPhotoSaved) {
        this.context = context;
        this.textureView = textureView;
        this.deviceOrientation = deviceOrientation;
        this.onPhotoSaved = onPhotoSaved;
        this.cameraManager = context.getSystemService(CameraManager.class);
        this.mainHandler = new Handler(context.getMainLooper());
        this.photoSaver = new PhotoSaver(context);
    }

    public int getLensFacing() {
        return lensFacing;
    }

    public void setLensFacing(int lensFacing) {
        this.lensFacing = lensFacing;
    }

    /** Start the camera. Call only after CAMERA permission is granted. */
    public void open() {
        wantOpen = true;
        saveThread = new HandlerThread("PhotoSaver");
        saveThread.start();
        // The TextureView's surface may not exist yet; if not, wait for it.
        if (textureView.isAvailable()) {
            openCamera();
        } else {
            textureView.setSurfaceTextureListener(surfaceListener);
        }
    }

    /** Stop the camera and free everything. Safe to call twice. */
    public void close() {
        wantOpen = false;
        if (session != null) {
            session.close();
            session = null;
        }
        if (device != null) {
            device.close();
            device = null;
        }
        if (previewSurface != null) {
            previewSurface.release();
            previewSurface = null;
        }
        // Let a photo that is being saved finish, then close the reader.
        if (saveThread != null) {
            saveThread.quitSafely();
            try {
                saveThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            saveThread = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
    }

    /** Take one photo. The result arrives later through onPhotoSaved. */
    public void takePhoto() {
        if (device == null || session == null || imageReader == null) return;

        boolean isFront = lensFacing == CameraMetadata.LENS_FACING_FRONT;
        try {
            CaptureRequest.Builder request = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            request.addTarget(imageReader.getSurface());
            request.set(CaptureRequest.CONTROL_AF_MODE, afMode);
            // Tell the camera how to turn the JPEG so it looks upright.
            request.set(CaptureRequest.JPEG_ORIENTATION,
                    Orientation.jpegOrientation(sensorOrientation, deviceOrientation.getDegrees(), isFront));

            // A full camera app would first lock focus and run auto-exposure
            // "precapture" here, and wait for both. We rely on continuous
            // auto-focus and auto-exposure to keep the example short.
            session.capture(request.build(), null, null);
        } catch (CameraAccessException e) {
            Log.e(TAG, "Could not take photo", e);
        }
    }

    /** Flip between back and front camera: close, change lens, open again. */
    public void switchCamera() {
        if (!wantOpen) return;
        close();
        lensFacing = (lensFacing == CameraMetadata.LENS_FACING_BACK)
                ? CameraMetadata.LENS_FACING_FRONT
                : CameraMetadata.LENS_FACING_BACK;
        open();
    }

    /** Re-apply the preview matrix, e.g. after the display rotated. */
    public void updatePreviewTransform() {
        Display display = textureView.getDisplay();
        int rotation = (display != null) ? display.getRotation() : Surface.ROTATION_0;
        int displayDegrees = Orientation.surfaceRotationToDegrees(rotation);
        textureView.setTransform(PreviewTransform.build(
                textureView.getWidth(), textureView.getHeight(), previewSize, sensorOrientation, displayDegrees));
    }

    // Called when the TextureView's surface is ready or changes size.
    private final TextureView.SurfaceTextureListener surfaceListener = new TextureView.SurfaceTextureListener() {
        @Override
        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture texture, int width, int height) {
            if (wantOpen) openCamera();
        }

        @Override
        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture texture, int width, int height) {
            updatePreviewTransform();
        }

        @Override
        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture texture) {
            return true;
        }

        @Override
        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture texture) {
        }
    };

    // MainActivity checks the permission before calling open().
    @SuppressLint("MissingPermission")
    private void openCamera() {
        try {
            // 1. Find the camera id that faces the way we want.
            String cameraId = findCameraId(lensFacing);
            if (cameraId == null) {
                Log.w(TAG, "No camera with lens facing " + lensFacing);
                return;
            }

            // 2. Read what we need from this camera's characteristics.
            CameraCharacteristics chars = cameraManager.getCameraCharacteristics(cameraId);
            Integer sensor = chars.get(CameraCharacteristics.SENSOR_ORIENTATION);
            sensorOrientation = (sensor != null) ? sensor : 0;
            StreamConfigurationMap sizes = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (sizes == null) return;
            previewSize = pick4by3(sizes.getOutputSizes(SurfaceTexture.class), 1920);
            Size jpegSize = pick4by3(sizes.getOutputSizes(ImageFormat.JPEG), Integer.MAX_VALUE);
            imageReader = createImageReader(jpegSize);
            // Continuous auto-focus if the camera has it (fixed-focus front cameras do not).
            afMode = supportsContinuousFocus(chars)
                    ? CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                    : CaptureRequest.CONTROL_AF_MODE_OFF;

            // 3. Open the camera. The result comes back in the callback.
            cameraManager.openCamera(cameraId, context.getMainExecutor(), new CameraDevice.StateCallback() {
                @Override
                public void onOpened(@NonNull CameraDevice camera) {
                    if (!wantOpen) { // close() was called while opening
                        camera.close();
                        return;
                    }
                    device = camera;
                    startSession(camera);
                }

                @Override
                public void onDisconnected(@NonNull CameraDevice camera) {
                    camera.close();
                    device = null;
                }

                @Override
                public void onError(@NonNull CameraDevice camera, int error) {
                    Log.e(TAG, "Camera error " + error);
                    camera.close();
                    device = null;
                }
            });
        } catch (CameraAccessException e) {
            Log.e(TAG, "Could not open camera", e);
        }
    }

    // A session tells the camera which surfaces it will draw into.
    private void startSession(CameraDevice camera) {
        // The preview surface wraps the TextureView's SurfaceTexture at our chosen size.
        SurfaceTexture texture = textureView.getSurfaceTexture();
        ImageReader reader = imageReader;
        if (texture == null || reader == null) return;
        texture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
        Surface surface = new Surface(texture);
        previewSurface = surface;
        updatePreviewTransform();

        // Two outputs: the preview, and the ImageReader for photos.
        List<OutputConfiguration> outputs = Arrays.asList(
                new OutputConfiguration(surface), new OutputConfiguration(reader.getSurface()));
        SessionConfiguration config = new SessionConfiguration(
                SessionConfiguration.SESSION_REGULAR,
                outputs,
                context.getMainExecutor(),
                new CameraCaptureSession.StateCallback() {
                    @Override
                    public void onConfigured(@NonNull CameraCaptureSession newSession) {
                        if (!wantOpen) {
                            newSession.close();
                            return;
                        }
                        session = newSession;
                        startPreview(camera, newSession, surface);
                    }

                    @Override
                    public void onConfigureFailed(@NonNull CameraCaptureSession newSession) {
                        Log.e(TAG, "Session configuration failed");
                    }
                });
        try {
            camera.createCaptureSession(config);
        } catch (CameraAccessException e) {
            Log.e(TAG, "Could not create session", e);
        }
    }

    // A repeating request = "keep sending frames to the preview surface".
    private void startPreview(CameraDevice camera, CameraCaptureSession session, Surface surface) {
        try {
            CaptureRequest.Builder request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(surface);
            request.set(CaptureRequest.CONTROL_AF_MODE, afMode);
            session.setRepeatingRequest(request.build(), null, null);
        } catch (CameraAccessException e) {
            Log.e(TAG, "Could not start preview", e);
        }
    }

    // An ImageReader is a Surface the camera can write JPEGs into.
    private ImageReader createImageReader(Size size) {
        ImageReader reader = ImageReader.newInstance(size.getWidth(), size.getHeight(), ImageFormat.JPEG, 2);
        reader.setOnImageAvailableListener(r -> {
            // Runs on the save thread. Copy the bytes out, then free the Image.
            byte[] bytes;
            try (Image image = r.acquireNextImage()) {
                if (image == null) return;
                ByteBuffer buffer = image.getPlanes()[0].getBuffer();
                bytes = new byte[buffer.remaining()];
                buffer.get(bytes);
            }
            Uri uri = photoSaver.save(bytes);
            mainHandler.post(() -> onPhotoSaved.accept(uri));
        }, new Handler(saveThread.getLooper()));
        return reader;
    }

    @Nullable
    private String findCameraId(int facing) throws CameraAccessException {
        for (String id : cameraManager.getCameraIdList()) {
            Integer lens = cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
            if (lens != null && lens == facing) return id;
        }
        return null;
    }

    private static boolean supportsContinuousFocus(CameraCharacteristics chars) {
        int[] modes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        if (modes == null) return false;
        for (int mode : modes) {
            if (mode == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) return true;
        }
        return false;
    }

    // Largest 4:3 size no wider than maxWidth. Falls back to the first size.
    private static Size pick4by3(Size[] sizes, int maxWidth) {
        Size best = null;
        for (Size s : sizes) {
            boolean is4by3 = s.getWidth() * 3 == s.getHeight() * 4;
            if (!is4by3 || s.getWidth() > maxWidth) continue;
            if (best == null || area(s) > area(best)) best = s;
        }
        return (best != null) ? best : sizes[0];
    }

    private static long area(Size s) {
        return (long) s.getWidth() * s.getHeight();
    }
}
