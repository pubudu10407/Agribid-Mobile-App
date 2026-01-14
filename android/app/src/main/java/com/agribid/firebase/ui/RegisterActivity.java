package com.agribid.firebase.ui;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.UserProfile;
import com.agribid.firebase.ui.common.MapPickerOsmActivity;
import com.agribid.firebase.util.Nominatim;
import com.agribid.firebase.util.Ui;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {

    private final Repo repo = new Repo();

    // Location data
    private double selectedLat = Double.NaN;
    private double selectedLng = Double.NaN;
    private String selectedAddress = "";

    private TextView tvLocation;

    private ActivityResultLauncher<Intent> osmPickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        TextInputEditText fullName = findViewById(R.id.fullName);
        TextInputEditText phone = findViewById(R.id.phone);
        TextInputEditText email = findViewById(R.id.email);
        TextInputEditText password = findViewById(R.id.password);
        RadioButton rFarmer = findViewById(R.id.rFarmer);

        Button btnRegister = findViewById(R.id.btnRegister);
        Button goLogin = findViewById(R.id.goLogin);

        // Location UI
        tvLocation = findViewById(R.id.tvLocation);

        // 1) Register launcher in onCreate (IMPORTANT)
        osmPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                        selectedLat = result.getData().getDoubleExtra(
                                MapPickerOsmActivity.EXTRA_LAT, Double.NaN);

                        selectedLng = result.getData().getDoubleExtra(
                                MapPickerOsmActivity.EXTRA_LNG, Double.NaN);

                        if (!Double.isNaN(selectedLat) && !Double.isNaN(selectedLng)) {
                            tvLocation.setText(String.format(Locale.US,
                                    "Selected: %.6f, %.6f (loading...)", selectedLat, selectedLng));
                        }

                        // Reverse geocode (optional)
                        Nominatim.reverse(selectedLat, selectedLng, new Nominatim.Callback() {
                            @Override
                            public void onResult(String address) {
                                selectedAddress = address;
                                runOnUiThread(() -> tvLocation.setText(address));
                            }

                            @Override
                            public void onError(String msg) {
                                selectedAddress = "";
                                runOnUiThread(() -> tvLocation.setText(String.format(Locale.US,
                                        "Selected: %.6f, %.6f", selectedLat, selectedLng)));
                            }
                        });
                    }
                }
        );

        // 2) Open map picker when clicking the location row
        findViewById(R.id.locationRow).setOnClickListener(v -> {
            Intent i = new Intent(RegisterActivity.this, MapPickerOsmActivity.class);
            osmPickerLauncher.launch(i);
        });

        goLogin.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> {
            String fn = fullName.getText() == null ? "" : fullName.getText().toString().trim();
            String ph = phone.getText() == null ? "" : phone.getText().toString().trim();
            String em = email.getText() == null ? "" : email.getText().toString().trim();
            String pw = password.getText() == null ? "" : password.getText().toString();

            if (fn.isEmpty() || ph.isEmpty() || em.isEmpty() || pw.isEmpty()) {
                Ui.toast(this, "All fields required");
                return;
            }

            // 3) Validate location
            if (Double.isNaN(selectedLat) || Double.isNaN(selectedLng)) {
                Ui.toast(this, "Please select your location");
                return;
            }

            String role = rFarmer.isChecked() ? "farmer" : "vendor";

            repo.auth().createUserWithEmailAndPassword(em, pw)
                    .addOnSuccessListener(r -> {
                        String uid = repo.auth().getCurrentUser().getUid();

                        // Update UserProfile to store lat/lng/address (Step 3 below)
                        UserProfile p = new UserProfile(
                                uid,
                                role,
                                fn,
                                ph,
                                em,
                                selectedAddress.isEmpty() ? "Sri Lanka" : selectedAddress,
                                selectedLat,
                                selectedLng
                        );

                        repo.createProfile(p)
                                .addOnSuccessListener(x -> {
                                    Ui.toast(this, "Account created");
                                    startActivity(new Intent(this, LoginActivity.class));
                                    finish();
                                })
                                .addOnFailureListener(e -> Ui.toast(this, "Profile save failed: " + e.getMessage()));
                    })
                    .addOnFailureListener(e -> Ui.toast(this, "Signup failed: " + e.getMessage()));
        });
    }
}
