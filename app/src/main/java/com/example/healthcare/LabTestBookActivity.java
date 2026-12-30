package com.example.healthcare;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.CustomerProfile;

public class LabTestBookActivity extends AppCompatActivity {
    EditText edname, edaddress, edcontact, edpincode;
    Button btnBooking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lab_test_book);
        edname = findViewById(R.id.editTextLTBFullname);
        edaddress = findViewById(R.id.editTextLTBAddress);
        edcontact = findViewById(R.id.editTextLTBContact);
        edpincode = findViewById(R.id.editTextLTBPincode);
        btnBooking = findViewById(R.id.buttonLTBBooking);

        SharedPreferences sharedpreferences = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        String username = sharedpreferences.getString("username", "");

        Database db = new Database(getApplicationContext());
        CustomerProfile profile = db.getCustomerProfile(username);
        if (profile != null) {
            if (profile.getFullName() != null) edname.setText(profile.getFullName());
            if (profile.getAddress() != null) edaddress.setText(profile.getAddress());
            if (profile.getPhone() != null) edcontact.setText(profile.getPhone());
            if (profile.getPincode() != null) edpincode.setText(profile.getPincode());
        }

        Intent intent = getIntent();
        String priceRaw = intent.getStringExtra("price");
        float parsedPrice = 0f;
        if (priceRaw != null) {
            String[] priceParts = priceRaw.split(java.util.regex.Pattern.quote(":"));
            if (priceParts.length > 1) {
                try {
                    parsedPrice = Float.parseFloat(priceParts[1].replace("₹", "").trim());
                } catch (NumberFormatException ignored) {
                    parsedPrice = 0f;
                }
            }
        }
        final float finalPrice = parsedPrice;
        final String date = intent.getStringExtra("date") != null ? intent.getStringExtra("date") : DateUtils.getTodayDateString();
        final String time = intent.getStringExtra("time") != null ? intent.getStringExtra("time") : "10:00";

        btnBooking.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String fullName = edname.getText().toString().trim();
                String address = edaddress.getText().toString().trim();
                String contact = edcontact.getText().toString().trim();
                String pincodeStr = edpincode.getText().toString().trim();

                if (fullName.isEmpty() || address.isEmpty() || contact.isEmpty() || pincodeStr.isEmpty()) {
                    Toast.makeText(getApplicationContext(), "Please fill all booking details", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (pincodeStr.length() != 6) {
                    Toast.makeText(getApplicationContext(), "Please enter a valid 6-digit pin code", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (contact.length() < 10) {
                    Toast.makeText(getApplicationContext(), "Please enter a valid 10-digit contact number", Toast.LENGTH_SHORT).show();
                    return;
                }

                int pincode;
                try {
                    pincode = Integer.parseInt(pincodeStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(getApplicationContext(), "Invalid pin code", Toast.LENGTH_SHORT).show();
                    return;
                }

                db.addOrder(username, fullName, address, contact, pincode, date, time, finalPrice, "lab");
                db.removeCart(username, "Lab");
                Toast.makeText(getApplicationContext(), "Your booking is done successfully", Toast.LENGTH_LONG).show();
                Intent homeIntent = new Intent(LabTestBookActivity.this, HomeActivity.class);
                homeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(homeIntent);
                finish();
            }
        });

    }
}