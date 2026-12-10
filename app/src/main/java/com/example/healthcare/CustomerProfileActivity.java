package com.example.healthcare;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.CustomerProfile;

/**
 * Lets the logged-in customer view and update their profile and saved delivery address.
 */
public class CustomerProfileActivity extends AppCompatActivity {

    private TextView tvUsername;
    private EditText etFullName, etEmail, etPhone, etAddress, etPincode;
    private Button btnSave, btnBack;
    private String username = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_profile);

        tvUsername = findViewById(R.id.tvProfileUsername);
        etFullName = findViewById(R.id.etProfileFullName);
        etEmail = findViewById(R.id.etProfileEmail);
        etPhone = findViewById(R.id.etProfilePhone);
        etAddress = findViewById(R.id.etProfileAddress);
        etPincode = findViewById(R.id.etProfilePincode);
        btnSave = findViewById(R.id.btnProfileSave);
        btnBack = findViewById(R.id.btnProfileBack);

        SharedPreferences prefs = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        username = prefs.getString("username", "");
        tvUsername.setText("Username: " + username);

        Database db = new Database(getApplicationContext());
        CustomerProfile profile = db.getCustomerProfile(username);
        if (profile != null) {
            if (profile.getFullName() != null) etFullName.setText(profile.getFullName());
            if (profile.getEmail() != null) etEmail.setText(profile.getEmail());
            if (profile.getPhone() != null) etPhone.setText(profile.getPhone());
            if (profile.getAddress() != null) etAddress.setText(profile.getAddress());
            if (profile.getPincode() != null) etPincode.setText(profile.getPincode());
        }

        btnSave.setOnClickListener(v -> {
            CustomerProfile updated = new CustomerProfile();
            updated.setUsername(username);
            updated.setFullName(etFullName.getText().toString().trim());
            updated.setEmail(etEmail.getText().toString().trim());
            updated.setPhone(etPhone.getText().toString().trim());
            updated.setAddress(etAddress.getText().toString().trim());
            updated.setPincode(etPincode.getText().toString().trim());

            db.updateCustomerProfile(updated);
            Toast.makeText(this, "Profile & delivery address saved", Toast.LENGTH_SHORT).show();
            finish();
        });

        btnBack.setOnClickListener(v -> finish());
    }
}
