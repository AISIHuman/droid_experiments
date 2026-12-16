package com.example.newbcamera.camera2

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Saves JPEG bytes into the phone's gallery under Pictures/NewbCamera.
 * On Android 10+ MediaStore needs no storage permission for our own photos.
 * Call it from a background thread: it writes a file.
 */
class PhotoSaver(private val context: Context) {

    /** Returns the new photo's Uri, or null if saving failed. */
    fun save(jpeg: ByteArray): Uri? {
        val resolver = context.contentResolver
        val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_$name.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NewbCamera")
            put(MediaStore.Images.Media.IS_PENDING, 1) // hide it until fully written
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { it.write(jpeg) } ?: throw IOException("No output stream")
            // Done writing: make it visible in the gallery.
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (e: IOException) {
            Log.e("PhotoSaver", "Could not save photo", e)
            resolver.delete(uri, null, null)
            null
        }
    }
}
