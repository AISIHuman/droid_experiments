package com.example.newbcamerajava.camerax;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * The screen. It asks for permission, wires the buttons, and starts
 * CameraXController. CameraX follows this activity's lifecycle by itself,
 * so there is no open/close in onResume/onPause.
 */
public class MainActivity extends ComponentActivity {

    private static final String KEY_LENS = "lens_facing";

    private CameraXController camera;
    private DeviceOrientation deviceOrientation;

    // Shows the system "allow camera?" dialog.
    private final ActivityResultLauncher<String> permissionRequest =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    camera.start();
                } else {
                    Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        keepButtonsAboveNavigationBar();

        PreviewView previewView = findViewById(R.id.previewView);
        camera = new CameraXController(this, this, previewView, uri -> {
            int text = (uri != null) ? R.string.photo_saved : R.string.photo_failed;
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        });
        deviceOrientation = new DeviceOrientation(this, rotation -> camera.setTargetRotation(rotation));
        // Rotating the phone recreates this activity; keep the chosen lens.
        if (savedInstanceState != null) {
            camera.setLensFacing(savedInstanceState.getInt(KEY_LENS, camera.getLensFacing()));
        }

        Button switchButton = findViewById(R.id.switchButton);
        Button captureButton = findViewById(R.id.captureButton);
        switchButton.setOnClickListener(v -> camera.switchCamera());
        captureButton.setOnClickListener(v -> camera.takePhoto());

        if (hasCameraPermission()) {
            camera.start();
        } else if (savedInstanceState == null) {
            permissionRequest.launch(Manifest.permission.CAMERA); // ask once, not after every rotation
        }
    }

    // Listen to the motion sensor only while the screen is visible.
    @Override
    protected void onStart() {
        super.onStart();
        deviceOrientation.enable();
    }

    @Override
    protected void onStop() {
        deviceOrientation.disable();
        super.onStop();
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
