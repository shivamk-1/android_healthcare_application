package com.example.healthcare;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.adapter.CartMedicineAdapter;
import com.example.healthcare.model.CartItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Displays the customer's medicine cart with quantity controls,
 * delivery date picker, and checkout button.
 */
public class CartBuyMedicineActivity extends AppCompatActivity {

    private final List<CartItem> cartItems = new ArrayList<>();
    private CartMedicineAdapter adapter;
    private ListView lst;
    private TextView tvTotal;
    private Button dateButton, btnCheckout, btnBack;

    private double totalAmount = 0;
    private String username = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart_buy_medicine);

        dateButton = findViewById(R.id.buttonBMCartDate);
        btnCheckout = findViewById(R.id.buttonBMCartCheckout);
        btnBack = findViewById(R.id.buttonBMCartBack);
        tvTotal = findViewById(R.id.textViewBMCartTotalPrice);
        lst = findViewById(R.id.listViewBMCart);

        SharedPreferences sharedPreferences = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        username = sharedPreferences.getString("username", "");

        adapter = new CartMedicineAdapter(this, cartItems, this::loadCart);
        lst.setAdapter(adapter);

        btnBack.setOnClickListener(view -> finish());

        btnCheckout.setOnClickListener(view -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(getApplicationContext(), "Your cart is empty!", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent it = new Intent(CartBuyMedicineActivity.this, BuyMedicineBookActivity.class);
            it.putExtra("price", String.format(Locale.US, "Total Cost : %.2f", totalAmount));
            it.putExtra("total_amount", totalAmount);
            it.putExtra("date", dateButton.getText().toString());
            startActivity(it);
        });

        initDatePicker();
        setCurrentDate();
        loadCart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCart();
    }

    private void loadCart() {
        Database db = new Database(getApplicationContext());
        cartItems.clear();
        cartItems.addAll(db.getCartItems(username, "medicine"));

        totalAmount = 0;
        for (CartItem item : cartItems) {
            totalAmount += item.getSubtotal();
        }
        tvTotal.setText(String.format(Locale.getDefault(), "Total Cost : ₹%.2f", totalAmount));
        adapter.notifyDataSetChanged();
    }

    private void setCurrentDate() {
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        dateButton.setText(sdf.format(cal.getTime()));
    }

    private void initDatePicker() {
        dateButton.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            int year = cal.get(Calendar.YEAR);
            int month = cal.get(Calendar.MONTH);
            int day = cal.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(CartBuyMedicineActivity.this,
                    (datePicker, y, m, d) -> dateButton.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y)),
                    year, month, day);
            datePickerDialog.getDatePicker().setMinDate(cal.getTimeInMillis());
            datePickerDialog.show();
        });
    }
}
