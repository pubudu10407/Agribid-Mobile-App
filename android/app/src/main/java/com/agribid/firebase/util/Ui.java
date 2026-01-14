package com.agribid.firebase.util;

import android.content.Context;
import android.widget.Toast;

import com.agribid.firebase.ui.farmer.FarmerDashboardActivity;

public class Ui {
    public static void toast(Context a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
    }

}