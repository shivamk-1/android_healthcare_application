package com.example.healthcare;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.CartItem;
import com.example.healthcare.model.CustomerProfile;
import com.example.healthcare.model.Order;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * Collects/pre-fills delivery details, validates inputs,
 * and places a medicine order with FEFO batch stock deduction.
 */
public class BuyMedicineBookActivity extends AppCompatActivity {

    private EditText edname, edaddress, edcontact, edpincode;
    private Button btnBooking, btnAttachPrescription;
    private String selectedPrescriptionUri = null;

    private final ActivityResultLauncher<String> pickPrescriptionLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    String savedUri = copyPrescriptionToInternalStorage(uri);
                    selectedPrescriptionUri = savedUri != null ? savedUri : uri.toString();
                    btnAttachPrescription.setText("Prescription Attached ✓");
                }
            });

    private String copyPrescriptionToInternalStorage(Uri sourceUri) {
        File dir = new File(getFilesDir(), "prescriptions");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File outFile = new File(dir, "rx_" + System.currentTimeMillis() + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(sourceUri);
             FileOutputStream out = new FileOutputStream(outFile)) {
            if (in == null) {
                return null;
            }
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            return Uri.fromFile(outFile).toString();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buy_medicine_book);

        edname = findViewById(R.id.editTextBMBFullname);
        edaddress = findViewById(R.id.editTextBMBAddress);
        edcontact = findViewById(R.id.editTextBMBContact);
        edpincode = findViewById(R.id.editTextBMBPincode);
        btnBooking = findViewById(R.id.buttonBMBBooking);
        btnAttachPrescription = findViewById(R.id.buttonBMBAttachPrescription);

        btnAttachPrescription.setOnClickListener(v -> pickPrescriptionLauncher.launch("image/*"));

        SharedPreferences sharedPreferences = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        String username = sharedPreferences.getString("username", "");

        // Pre-fill saved profile & delivery address if available
        Database db = new Database(getApplicationContext());
        CustomerProfile profile = db.getCustomerProfile(username);
        if (profile != null) {
            if (profile.getFullName() != null) edname.setText(profile.getFullName());
            if (profile.getAddress() != null) edaddress.setText(profile.getAddress());
            if (profile.getPhone() != null) edcontact.setText(profile.getPhone());
            if (profile.getPincode() != null) edpincode.setText(profile.getPincode());
        }

        Intent intent = getIntent();
        double totalAmount = intent.getDoubleExtra("total_amount", -1);
        if (totalAmount < 0 && intent.getStringExtra("price") != null) {
            String[] priceParts = intent.getStringExtra("price").split(java.util.regex.Pattern.quote(":"));
            if (priceParts.length > 1) {
                try {
                    totalAmount = Double.parseDouble(priceParts[1].replace("₹", "").trim());
                } catch (NumberFormatException ignored) {
                    totalAmount = 0;
                }
            }
        }
        final double finalTotalAmount = Math.max(0, totalAmount);
        final String date = intent.getStringExtra("date") != null ? intent.getStringExtra("date") : DateUtils.getTodayDateString();

        btnBooking.setOnClickListener(view -> {
            String fullName = edname.getText().toString().trim();
            String address = edaddress.getText().toString().trim();
            String contact = edcontact.getText().toString().trim();
            String pincodeStr = edpincode.getText().toString().trim();

            if (fullName.isEmpty() || address.isEmpty() || contact.isEmpty() || pincodeStr.isEmpty()) {
                Toast.makeText(getApplicationContext(), "Please fill all delivery details", Toast.LENGTH_SHORT).show();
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

            List<CartItem> cartItems = db.getCartItems(username, "medicine");
            if (cartItems.isEmpty()) {
                Toast.makeText(getApplicationContext(), "Your cart is empty", Toast.LENGTH_SHORT).show();
                return;
            }

            Order order = new Order();
            order.setUsername(username);
            order.setFullName(fullName);
            order.setAddress(address);
            order.setContactNo(contact);
            order.setPincode(pincode);
            order.setDate(date);
            order.setTime("");
            order.setTotalAmount(finalTotalAmount);
            order.setOrderType("medicine");
            order.setStatus("Pending");
            order.setPrescriptionUri(selectedPrescriptionUri);

            long orderId = db.placeMedicineOrder(order, cartItems);
            if (orderId > 0) {
                NotificationHelper.showNotification(this, (int) orderId,
                        "Order #" + orderId + " Placed",
                        "Your medicine order has been placed and is Pending review.");
                Toast.makeText(getApplicationContext(), "Order #" + orderId + " placed successfully!", Toast.LENGTH_LONG).show();
                Intent odIntent = new Intent(BuyMedicineBookActivity.this, OrderDetailsActivity.class);
                odIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(odIntent);
                finish();
            } else {
                Toast.makeText(getApplicationContext(), "Order failed: Some items are out of stock or expired.", Toast.LENGTH_LONG).show();
            }
        });
    }
}
