package com.example.newbcamerajava.camerax;

import android.os.Bundle;

import androidx.activity.ComponentActivity;

/** Entry screen. Camera code is wired in the next step. */
public class MainActivity extends ComponentActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
