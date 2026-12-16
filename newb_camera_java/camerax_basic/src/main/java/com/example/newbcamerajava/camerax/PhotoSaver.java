package com.example.newbcamerajava.camerax;

import android.content.ContentValues;
import android.content.Context;
import android.provider.MediaStore;

import androidx.camera.core.ImageCapture;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Tells CameraX where to save a photo: the gallery, under Pictures/NewbCamera.
 * CameraX writes the file itself. On Android 10+ no storage permission is needed.
 */
public class PhotoSaver {

    private final Context context;

    public PhotoSaver(Context context) {
        this.context = context;
    }

    public ImageCapture.OutputFileOptions outputOptions() {
        String name = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_" + name + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NewbCamera");
        return new ImageCapture.OutputFileOptions.Builder(
                context.getContentResolver(),
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values).build();
    }
}
