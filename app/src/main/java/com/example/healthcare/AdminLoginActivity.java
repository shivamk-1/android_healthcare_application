package com.example.healthcare;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Dedicated Admin Login screen.
 * If no admin account exists yet in SQLite, allows first-time admin setup
 * without hardcoding any credentials in source code.
 */
public class AdminLoginActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etPassword;
    private Button btnSubmit;
    private TextView tvTitle, tvSetupHint, tvBackToCustomer;
    private boolean isFirstTimeSetup = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        etUsername = findViewById(R.id.etAdminUsername);
        etEmail = findViewById(R.id.etAdminEmail);
        etPassword = findViewById(R.id.etAdminPassword);
        btnSubmit = findViewById(R.id.btnAdminSubmit);
        tvTitle = findViewById(R.id.tvAdminLoginTitle);
        tvSetupHint = findViewById(R.id.tvAdminSetupHint);
        tvBackToCustomer = findViewById(R.id.tvBackToCustomerLogin);

        Database db = new Database(getApplicationContext());
        isFirstTimeSetup = !db.hasAnyAdmin();

        if (isFirstTimeSetup) {
            tvTitle.setText("First-Time Admin Setup");
            tvSetupHint.setVisibility(View.VISIBLE);
            etEmail.setVisibility(View.VISIBLE);
            btnSubmit.setText("CREATE ADMIN ACCOUNT");
        }

        btnSubmit.setOnClickListener(v -> {
            String username = etUsername.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isFirstTimeSetup) {
                String email = etEmail.getText().toString().trim();
                if (email.isEmpty()) {
                    Toast.makeText(this, "Please enter admin email", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!RegisterActivity.isValid(password)) {
                    Toast.makeText(this, "Password must be 8+ chars with letter, digit & special char", Toast.LENGTH_LONG).show();
                    return;
                }
                if (db.registerAdmin(username, email, password)) {
                    Toast.makeText(this, "Admin account created! Logging in...", Toast.LENGTH_SHORT).show();
                    openAdminDashboard(username);
                } else {
                    Toast.makeText(this, "Username already exists. Choose another.", Toast.LENGTH_SHORT).show();
                }
            } else {
                if (db.loginAdmin(username, password)) {
                    Toast.makeText(this, "Admin Login Success", Toast.LENGTH_SHORT).show();
                    openAdminDashboard(username);
                } else {
                    Toast.makeText(this, "Invalid Admin Credentials", Toast.LENGTH_SHORT).show();
                }
            }
        });

        tvBackToCustomer.setOnClickListener(v -> finish());
    }

    private void openAdminDashboard(String adminUsername) {
        SharedPreferences prefs = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("admin_username", adminUsername);
        editor.putString("user_role", "admin");
        editor.apply();

        startActivity(new Intent(AdminLoginActivity.this, AdminDashboardActivity.class));
        finish();
    }
}
