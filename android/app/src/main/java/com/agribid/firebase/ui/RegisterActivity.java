package com.agribid.firebase.ui;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.UserProfile;
import com.agribid.firebase.util.Ui;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private final Repo repo = new Repo();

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
        TextView goLogin = findViewById(R.id.goLogin);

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

            String role = rFarmer.isChecked() ? "farmer" : "vendor";

            repo.auth().createUserWithEmailAndPassword(em, pw)
                    .addOnSuccessListener(r -> {
                        String uid = repo.auth().getCurrentUser().getUid();
                        UserProfile p = new UserProfile(uid, role, fn, ph, em, "Sri Lanka");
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
