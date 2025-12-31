package com.agribid.firebase.util;

import android.app.Activity;
import android.widget.Toast;

public class Ui {
    public static void toast(Activity a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
    }
}
