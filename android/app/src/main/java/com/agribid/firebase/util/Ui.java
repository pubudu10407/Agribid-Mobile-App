package com.agribid.firebase.util;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.Toast;

import com.agribid.firebase.ui.farmer.AuctionDetailActivity;
import com.agribid.firebase.ui.farmer.FarmerDashboardActivity;

public class Ui {
    public static void toast(Context a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
    }

    public static void confirm(Activity activity, String title, String message, Runnable onYes) {
        if (activity == null || activity.isFinishing()) return;

        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Yes", (d, w) -> {
                    if (onYes != null) onYes.run();
                })
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .show();
    }

//    public static void confirm(
//            Context context,
//            String title,
//            String message,
//            Runnable onYes
//    ) {
//        new AlertDialog.Builder(context)
//                .setTitle(title)
//                .setMessage(message)
//                .setCancelable(false)
//                .setPositiveButton("Yes", (dialog, which) -> {
//                    if (onYes != null) onYes.run();
//                })
//                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
//                .show();
//    }
}