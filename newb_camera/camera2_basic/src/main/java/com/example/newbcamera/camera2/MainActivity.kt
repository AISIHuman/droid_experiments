package com.example.newbcamera.camera2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.TextureView
import android.view.View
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

        camera = Camera2Controller(this, findViewById<TextureView>(R.id.textureView))

        // Ask once, on first launch (not again after every rotation).
        if (savedInstanceState == null && !hasCameraPermission()) {
            permissionRequest.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasCameraPermission()) camera.open()
    }

    override fun onPause() {
        camera.close() // always give the camera back when we leave the screen
        super.onPause()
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
}
