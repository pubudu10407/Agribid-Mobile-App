package com.agribid.firebase.util;

import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class Nominatim {

    private static final OkHttpClient client = new OkHttpClient();

    public interface Callback {
        void onResult(String address);
        void onError(String msg);
    }

    public static void reverse(double lat, double lng, Callback cb) {
        // Nominatim requires a valid User-Agent (or they may block)
        String url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=" +
                lat + "&lon=" + lng;

        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", "AgriBid/1.0 (contact: your-email-or-site)")
                .build();

        new Thread(() -> {
            try (Response res = client.newCall(req).execute()) {
                if (!res.isSuccessful() || res.body() == null) {
                    cb.onError("Reverse geocode failed: " + res.code());
                    return;
                }
                String body = res.body().string();
                JSONObject json = new JSONObject(body);

                String displayName = json.optString("display_name", "");
                if (displayName.isEmpty()) displayName = "Unknown place";

                cb.onResult(displayName);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        }).start();
    }
}

