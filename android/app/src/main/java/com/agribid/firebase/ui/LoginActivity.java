package com.agribid.firebase.ui;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.UserProfile;
import com.agribid.firebase.ui.farmer.FarmerDashboardActivity;
import com.agribid.firebase.ui.vendor.VendorDashboardActivity;
import com.agribid.firebase.util.Ui;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private final Repo repo = new Repo();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        TextInputEditText email = findViewById(R.id.email);
        TextInputEditText password = findViewById(R.id.password);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button goRegister = findViewById(R.id.goRegister);

        goRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));

        btnLogin.setOnClickListener(v -> {
            String em = email.getText() == null ? "" : email.getText().toString().trim();
            String pw = password.getText() == null ? "" : password.getText().toString();

            if (em.isEmpty() || pw.isEmpty()) {
                Ui.toast(this, "Email and password required");
                return;
            }

            repo.auth().signInWithEmailAndPassword(em, pw)
                    .addOnSuccessListener(r -> repo.getMyProfile()
                            .addOnSuccessListener(p -> routeByRole(p))
                            .addOnFailureListener(e -> Ui.toast(this, "Profile load failed: " + e.getMessage())))
                    .addOnFailureListener(e -> Ui.toast(this, "Login failed: " + e.getMessage()));
        });
    }

    private void routeByRole(UserProfile p) {
        if (p == null || p.role == null) {
            Ui.toast(this, "Profile missing role");
            return;
        }
        if ("farmer".equals(p.role)) {
            startActivity(new Intent(this, FarmerDashboardActivity.class));
        } else {
            startActivity(new Intent(this, VendorDashboardActivity.class));
        }
        finish();
    }

    public void showPassword(View view) {

        TextInputEditText password = findViewById(R.id.password);

        if (password.getInputType() ==
                (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)) {

            // Show password
            password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);

        } else {

            // Hide password
            password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }

        // Move cursor to end
        password.setSelection(password.getText().length());
    }


}
