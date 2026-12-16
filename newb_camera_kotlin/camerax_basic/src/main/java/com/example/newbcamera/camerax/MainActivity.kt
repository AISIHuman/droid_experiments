package com.example.newbcamera.camerax

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * The screen. It asks for permission, wires the buttons, and starts
 * CameraXController. CameraX follows this activity's lifecycle by itself,
 * so there is no open/close in onResume/onPause.
 */
class MainActivity : ComponentActivity() {

    private lateinit var camera: CameraXController
    private lateinit var deviceOrientation: DeviceOrientation

    // Shows the system "allow camera?" dialog.
    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                camera.start()
            } else {
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        keepButtonsAboveNavigationBar()

        camera = CameraXController(this, this, findViewById<PreviewView>(R.id.previewView)) { uri ->
            val text = if (uri != null) getString(R.string.photo_saved) else getString(R.string.photo_failed)
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
        }
        deviceOrientation = DeviceOrientation(this) { rotation -> camera.setTargetRotation(rotation) }
        // Rotating the phone recreates this activity; keep the chosen lens.
        savedInstanceState?.let { camera.lensFacing = it.getInt(KEY_LENS, camera.lensFacing) }

        findViewById<Button>(R.id.switchButton).setOnClickListener { camera.switchCamera() }
        findViewById<Button>(R.id.captureButton).setOnClickListener { camera.takePhoto() }

        if (hasCameraPermission()) {
            camera.start()
        } else if (savedInstanceState == null) {
            permissionRequest.launch(Manifest.permission.CAMERA) // ask once, not after every rotation
        }
    }

    // Listen to the motion sensor only while the screen is visible.
    override fun onStart() {
        super.onStart()
        deviceOrientation.enable()
    }

    override fun onStop() {
        deviceOrientation.disable()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_LENS, camera.lensFacing)
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    // Apps draw behind the system bars on new Android; pad the buttons up.
    private fun keepButtonsAboveNavigationBar() {
        val bar = findViewById<View>(R.id.buttonBar)
        val basePadding = bar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(bar) { view, insets ->
            val navBar = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(bottom = basePadding + navBar.bottom)
            insets
        }
    }

    private companion object {
        const val KEY_LENS = "lens_facing"
    }
}
