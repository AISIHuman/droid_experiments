package com.example.newbcamerajava.camerax;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Everything CameraX lives here.
 *
 * CameraX works with "use cases": Preview shows frames, ImageCapture takes
 * photos. We bind them to a lifecycle (the activity), and CameraX opens and
 * closes the camera by itself when the activity starts and stops.
 */
public class CameraXController {

    private static final String TAG = "CameraXController";

    private final Context context;
    private final LifecycleOwner lifecycleOwner;
    private final PreviewView previewView;
    private final Consumer<Uri> onPhotoSaved; // gets the Uri, or null on failure; main thread
    private final PhotoSaver photoSaver;

    /** CameraSelector.LENS_FACING_BACK or LENS_FACING_FRONT. */
    private int lensFacing = CameraSelector.LENS_FACING_BACK;

    @Nullable private ProcessCameraProvider cameraProvider;

    // Use case 1: the live preview. PreviewView handles rotation, scaling and
    // front-camera mirroring for us, so there is no matrix code here.
    private final Preview preview = new Preview.Builder().build();

    // Use case 2: taking photos.
    private final ImageCapture imageCapture = new ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build();

    public CameraXController(Context context, LifecycleOwner lifecycleOwner,
                             PreviewView previewView, Consumer<Uri> onPhotoSaved) {
        this.context = context;
        this.lifecycleOwner = lifecycleOwner;
        this.previewView = previewView;
        this.onPhotoSaved = onPhotoSaved;
        this.photoSaver = new PhotoSaver(context);
    }

    public int getLensFacing() {
        return lensFacing;
    }

    public void setLensFacing(int lensFacing) {
        this.lensFacing = lensFacing;
    }

    /** Get the camera provider (async), then bind the use cases. */
    public void start() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindUseCases();
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Could not get camera provider", e);
            }
        }, ContextCompat.getMainExecutor(context));
    }

    /** Flip between back and front camera by binding again with the other lens. */
    public void switchCamera() {
        lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK)
                ? CameraSelector.LENS_FACING_FRONT
                : CameraSelector.LENS_FACING_BACK;
        bindUseCases();
    }

    /**
     * How the phone is held (Surface.ROTATION_*). CameraX uses it to write the
     * photo upright. Preview does not need it: PreviewView follows the display.
     */
    public void setTargetRotation(int rotation) {
        imageCapture.setTargetRotation(rotation);
    }

    /** Take one photo. CameraX saves it and then calls onPhotoSaved. */
    public void takePhoto() {
        imageCapture.takePicture(
                photoSaver.outputOptions(),
                ContextCompat.getMainExecutor(context),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                        onPhotoSaved.accept(output.getSavedUri());
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e(TAG, "Photo failed", exception);
                        onPhotoSaved.accept(null);
                    }
                });
    }

    // Unbind whatever was bound, then bind the use cases to the chosen camera.
    private void bindUseCases() {
        if (cameraProvider == null) return;
        CameraSelector selector = new CameraSelector.Builder().requireLensFacing(lensFacing).build();

        cameraProvider.unbindAll();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        try {
            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "No camera with lens facing " + lensFacing, e);
        }
    }
}
