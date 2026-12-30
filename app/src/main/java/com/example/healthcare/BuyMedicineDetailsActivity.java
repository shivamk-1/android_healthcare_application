package com.example.healthcare;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.CartItem;
import com.example.healthcare.model.Medicine;

import java.util.List;
import java.util.Locale;

/**
 * Displays medicine details, available non-expired stock, expiry date,
 * and allows the customer to choose quantity and add to cart.
 */
public class BuyMedicineDetailsActivity extends AppCompatActivity {

    private TextView tvPackageName, tvMeta, tvStockInfo, tvTotalCost, tvQty;
    private EditText edDetails;
    private Button btnAddToCart, btnBack, btnMinus, btnPlus;

    private int medicineId = 0;
    private String medicineName = "";
    private double unitPrice = 0;
    private int availableStock = 0;
    private int selectedQty = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buy_medicine_details);

        tvPackageName = findViewById(R.id.textViewBMDTitle);
        tvMeta = findViewById(R.id.textViewBMDMeta);
        tvStockInfo = findViewById(R.id.textViewBMDStockInfo);
        tvTotalCost = findViewById(R.id.textViewBMDTotalCost);
        tvQty = findViewById(R.id.textViewBMDQty);
        edDetails = findViewById(R.id.editTextBMDTextMultiLine);
        edDetails.setKeyListener(null);
        btnBack = findViewById(R.id.buttonBMDBack);
        btnAddToCart = findViewById(R.id.buttonBMDAddToCart);
        btnMinus = findViewById(R.id.buttonBMDQtyMinus);
        btnPlus = findViewById(R.id.buttonBMDQtyPlus);

        Intent intent = getIntent();
        medicineId = intent.getIntExtra("medicine_id", 0);

        Database db = new Database(getApplicationContext());
        Medicine med = medicineId > 0 ? db.getMedicineById(medicineId) : null;

        if (med != null) {
            medicineName = med.getName();
            unitPrice = med.getPrice();
            availableStock = med.getTotalAvailableQuantity();

            tvPackageName.setText(med.getName());
            edDetails.setText(med.getDescription() != null ? med.getDescription() : "No description available.");
            tvMeta.setText(med.getCategory() + " • " + med.getManufacturer());

            if (availableStock <= 0) {
                tvStockInfo.setText("Out of Stock / Expired — Not available for purchase");
                tvStockInfo.setTextColor(Color.parseColor("#FF8A80"));
                btnAddToCart.setEnabled(false);
                btnAddToCart.setText("Unavailable");
                btnMinus.setEnabled(false);
                btnPlus.setEnabled(false);
            } else {
                String expText = med.getNearestExpiryDate() != null ? " • Exp: " + med.getNearestExpiryDate() : "";
                tvStockInfo.setText("Available Stock: " + availableStock + expText);
                tvStockInfo.setTextColor(Color.parseColor("#A5D6A7"));
            }
        } else {
            // Fallback for legacy intent extras
            medicineName = intent.getStringExtra("text1");
            String desc = intent.getStringExtra("text2");
            String priceStr = intent.getStringExtra("text3");
            try {
                unitPrice = priceStr != null ? Double.parseDouble(priceStr.trim()) : 0;
            } catch (NumberFormatException ignored) {
                unitPrice = 0;
            }
            availableStock = 50;
            tvPackageName.setText(medicineName);
            edDetails.setText(desc);
            tvMeta.setText("");
            tvStockInfo.setText("");
        }

        updatePriceAndQtyText();

        btnMinus.setOnClickListener(v -> {
            if (selectedQty > 1) {
                selectedQty--;
                updatePriceAndQtyText();
            }
        });

        btnPlus.setOnClickListener(v -> {
            if (selectedQty < availableStock) {
                selectedQty++;
                updatePriceAndQtyText();
            } else {
                Toast.makeText(this, "Only " + availableStock + " units available in stock", Toast.LENGTH_SHORT).show();
            }
        });

        btnBack.setOnClickListener(view -> finish());

        btnAddToCart.setOnClickListener(view -> {
            if (availableStock <= 0) {
                Toast.makeText(getApplicationContext(), "This medicine is out of stock or expired.", Toast.LENGTH_SHORT).show();
                return;
            }

            SharedPreferences sharedPreferences = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
            String username = sharedPreferences.getString("username", "");

            // Check how many are already in the cart for this medicine
            int alreadyInCart = 0;
            List<CartItem> cartItems = db.getCartItems(username, "medicine");
            for (CartItem ci : cartItems) {
                if (ci.getMedicineId() == medicineId && medicineId > 0) {
                    alreadyInCart += ci.getQuantity();
                }
            }

            if (alreadyInCart + selectedQty > availableStock) {
                Toast.makeText(getApplicationContext(),
                        "Cannot add " + selectedQty + " more. Available stock: " + availableStock + " (In cart: " + alreadyInCart + ")",
                        Toast.LENGTH_LONG).show();
                return;
            }

            db.addOrIncrementMedicineCart(username, medicineId, medicineName, unitPrice, selectedQty);
            Toast.makeText(getApplicationContext(), "Added " + selectedQty + " x " + medicineName + " to Cart", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void updatePriceAndQtyText() {
        tvQty.setText(String.valueOf(selectedQty));
        double total = unitPrice * selectedQty;
        tvTotalCost.setText(String.format(Locale.getDefault(), "Total Cost : ₹%.2f", total));
    }
}
