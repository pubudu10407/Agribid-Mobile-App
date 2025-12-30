package com.agribid.firebase.util;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

public class Ui {
    public interface OnTextChanged {
        void onChanged(String s);
    }

    public static void toast(Activity a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
    }

    public static TextWatcher simpleWatcher(OnTextChanged cb) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (cb != null) cb.onChanged(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };
    }
}
