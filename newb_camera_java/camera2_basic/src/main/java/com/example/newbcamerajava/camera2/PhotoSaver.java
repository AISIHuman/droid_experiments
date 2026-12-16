package com.example.newbcamerajava.camera2;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Saves JPEG bytes into the phone's gallery under Pictures/NewbCamera.
 * On Android 10+ MediaStore needs no storage permission for our own photos.
 * Call it from a background thread: it writes a file.
 */
public class PhotoSaver {

    private final Context context;

    public PhotoSaver(Context context) {
        this.context = context;
    }

    /** Returns the new photo's Uri, or null if saving failed. */
    @Nullable
    public Uri save(byte[] jpeg) {
        ContentResolver resolver = context.getContentResolver();
        String name = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_" + name + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NewbCamera");
        values.put(MediaStore.Images.Media.IS_PENDING, 1); // hide it until fully written

        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) return null;

        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out == null) throw new IOException("No output stream");
            out.write(jpeg);
        } catch (IOException e) {
            Log.e("PhotoSaver", "Could not save photo", e);
            resolver.delete(uri, null, null);
            return null;
        }

        // Done writing: make it visible in the gallery.
        values.clear();
        values.put(MediaStore.Images.Media.IS_PENDING, 0);
        resolver.update(uri, values, null, null);
        return uri;
    }
}
