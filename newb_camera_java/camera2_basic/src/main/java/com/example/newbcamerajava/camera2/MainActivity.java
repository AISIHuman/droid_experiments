package com.example.newbcamerajava.camera2;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * The screen. It only asks for permission, wires the buttons, and opens or
 * closes the camera with the activity lifecycle. All camera code is in
 * Camera2Controller.
 */
public class MainActivity extends ComponentActivity {

    private static final String KEY_LENS = "lens_facing";

    private Camera2Controller camera;
    private DeviceOrientation deviceOrientation;
    private DisplayManager displayManager;

    // Shows the system "allow camera?" dialog. If allowed, onResume() runs
    // next (the dialog paused us) and opens the camera.
    private final ActivityResultLauncher<String> permissionRequest =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
            });

    // Turning the phone straight from one landscape side to the other (90 -> 270)
    // does NOT recreate the activity, so the preview would end up upside down.
    // The display listener still hears about it; re-apply the preview matrix.
    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayChanged(int displayId) {
            camera.updatePreviewTransform();
        }

        @Override
        public void onDisplayAdded(int displayId) {
        }

        @Override
        public void onDisplayRemoved(int displayId) {
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        keepButtonsAboveNavigationBar();

        deviceOrientation = new DeviceOrientation(this);
        TextureView textureView = findViewById(R.id.textureView);
        camera = new Camera2Controller(this, textureView, deviceOrientation, uri -> {
            int text = (uri != null) ? R.string.photo_saved : R.string.photo_failed;
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        });
        // Rotating the phone recreates this activity; keep the chosen lens.
        if (savedInstanceState != null) {
            camera.setLensFacing(savedInstanceState.getInt(KEY_LENS, camera.getLensFacing()));
        }
        displayManager = getSystemService(DisplayManager.class);

        Button switchButton = findViewById(R.id.switchButton);
        Button captureButton = findViewById(R.id.captureButton);
        switchButton.setOnClickListener(v -> camera.switchCamera());
        captureButton.setOnClickListener(v -> camera.takePhoto());

        // Ask once, on first launch (not again after every rotation).
        if (savedInstanceState == null && !hasCameraPermission()) {
            permissionRequest.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        displayManager.registerDisplayListener(displayListener, null);
        deviceOrientation.enable();
        if (hasCameraPermission()) camera.open();
    }

    @Override
    protected void onPause() {
        camera.close(); // always give the camera back when we leave the screen
        displayManager.unregisterDisplayListener(displayListener);
        deviceOrientation.disable();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_LENS, camera.getLensFacing());
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    // Apps draw behind the system bars on new Android; pad the buttons up.
    private void keepButtonsAboveNavigationBar() {
        View bar = findViewById(R.id.buttonBar);
        int basePadding = bar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(bar, (view, insets) -> {
            Insets navBar = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(),
                    basePadding + navBar.bottom);
            return insets;
        });
    }
}
