package com.example.newbcamera.camera2

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.TextureView
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * The screen. It only asks for permission, wires the buttons, and opens or
 * closes the camera with the activity lifecycle. All camera code is in
 * Camera2Controller.
 */
class MainActivity : ComponentActivity() {

    private lateinit var camera: Camera2Controller
    private lateinit var deviceOrientation: DeviceOrientation
    private lateinit var displayManager: DisplayManager

    // Shows the system "allow camera?" dialog. If allowed, onResume() runs
    // next (the dialog paused us) and opens the camera.
    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        keepButtonsAboveNavigationBar()

        deviceOrientation = DeviceOrientation(this)
        camera = Camera2Controller(this, findViewById<TextureView>(R.id.textureView), deviceOrientation) { uri ->
            val text = if (uri != null) getString(R.string.photo_saved) else getString(R.string.photo_failed)
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
        }
        // Rotating the phone recreates this activity; keep the chosen lens.
        savedInstanceState?.let { camera.lensFacing = it.getInt(KEY_LENS, camera.lensFacing) }
        displayManager = getSystemService(DisplayManager::class.java)

        findViewById<Button>(R.id.switchButton).setOnClickListener { camera.switchCamera() }
        findViewById<Button>(R.id.captureButton).setOnClickListener { camera.takePhoto() }

        // Ask once, on first launch (not again after every rotation).
        if (savedInstanceState == null && !hasCameraPermission()) {
            permissionRequest.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        displayManager.registerDisplayListener(displayListener, null)
        deviceOrientation.enable()
        if (hasCameraPermission()) camera.open()
    }

    override fun onPause() {
        camera.close() // always give the camera back when we leave the screen
        displayManager.unregisterDisplayListener(displayListener)
        deviceOrientation.disable()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_LENS, camera.lensFacing)
    }

    // Turning the phone straight from one landscape side to the other (90 -> 270)
    // does NOT recreate the activity, so the preview would end up upside down.
    // The display listener still hears about it; re-apply the preview matrix.
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayChanged(displayId: Int) = camera.updatePreviewTransform()
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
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
