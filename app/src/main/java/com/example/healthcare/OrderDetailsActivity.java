package com.example.healthcare;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.adapter.OrderAdapter;
import com.example.healthcare.model.Order;
import com.example.healthcare.model.OrderItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays the customer's medicine orders (with live status tracking & item details)
 * as well as legacy lab test / doctor appointment bookings.
 */
public class OrderDetailsActivity extends AppCompatActivity {

    private final List<Order> ordersList = new ArrayList<>();
    private OrderAdapter adapter;
    private ListView lst;
    private Button btnBack;
    private String username = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_details);

        btnBack = findViewById(R.id.buttonBMBack);
        lst = findViewById(R.id.listViewOD);

        SharedPreferences sharedPreferences = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        username = sharedPreferences.getString("username", "");

        adapter = new OrderAdapter(this, ordersList);
        lst.setAdapter(adapter);

        btnBack.setOnClickListener(view -> {
            startActivity(new Intent(OrderDetailsActivity.this, HomeActivity.class));
            finish();
        });

        lst.setOnItemClickListener((parent, view, position, id) -> {
            Order selected = ordersList.get(position);
            if (selected.getOrderId() > 0) {
                showOrderDetailsDialog(selected);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Booking Details")
                        .setMessage("Name: " + selected.getFullName()
                                + "\nType: " + selected.getOrderType()
                                + "\nAddress: " + selected.getAddress()
                                + "\nDate: " + selected.getDate() + " " + selected.getTime()
                                + String.format(Locale.getDefault(), "\nAmount: ₹%.2f", selected.getTotalAmount()))
                        .setPositiveButton("OK", null)
                        .show();
            }
        });

        loadOrders();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        Database db = new Database(getApplicationContext());
        ordersList.clear();

        // 1. Load upgraded medicine orders
        ordersList.addAll(db.getOrdersByUsername(username));

        // 2. Also include legacy lab/appointment bookings from orderplace
        ArrayList<String> legacyData = db.getOrderData(username);
        for (String row : legacyData) {
            String[] parts = row.split(java.util.regex.Pattern.quote("$"));
            if (parts.length >= 8) {
                Order legacy = new Order();
                legacy.setOrderId(0);
                legacy.setFullName(parts[0]);
                legacy.setAddress(parts[1]);
                legacy.setContactNo(parts[2]);
                legacy.setDate(parts[4]);
                legacy.setTime(parts[5]);
                try {
                    legacy.setTotalAmount(Double.parseDouble(parts[6]));
                } catch (NumberFormatException e) {
                    legacy.setTotalAmount(0);
                }
                legacy.setOrderType(parts[7]);
                legacy.setStatus("Booked");
                ordersList.add(legacy);
            }
        }

        adapter.notifyDataSetChanged();
    }

    private void showOrderDetailsDialog(Order order) {
        Database db = new Database(getApplicationContext());
        List<OrderItem> items = db.getOrderItems(order.getOrderId());

        StringBuilder sb = new StringBuilder();
        sb.append("Status: ").append(order.getStatus()).append("\n");
        sb.append("Delivery Date: ").append(order.getDate()).append("\n");
        sb.append("Address: ").append(order.getAddress()).append(" (").append(order.getPincode()).append(")\n");
        sb.append("Phone: ").append(order.getContactNo()).append("\n\n");
        sb.append("Items:\n");

        for (OrderItem item : items) {
            sb.append("• ").append(item.getMedicineName())
                    .append(" x").append(item.getQuantity())
                    .append(" (Batch: ").append(item.getBatchNumber()).append(")")
                    .append(String.format(Locale.getDefault(), " = ₹%.2f\n", item.getLineTotal()));
        }
        sb.append(String.format(Locale.getDefault(), "\nTotal Amount: ₹%.2f", order.getTotalAmount()));

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Order #" + order.getOrderId())
                .setMessage(sb.toString())
                .setPositiveButton("View Invoice", (dialog, which) -> {
                    Intent invIntent = new Intent(OrderDetailsActivity.this, InvoiceActivity.class);
                    invIntent.putExtra("order_id", order.getOrderId());
                    startActivity(invIntent);
                })
                .setNeutralButton("Close", null);

        if ("Pending".equalsIgnoreCase(order.getStatus())) {
            builder.setNegativeButton("Cancel Order", (dialog, which) -> {
                db.updateOrderStatus(order.getOrderId(), "Cancelled");
                Toast.makeText(this, "Order #" + order.getOrderId() + " cancelled", Toast.LENGTH_SHORT).show();
                loadOrders();
            });
        }

        builder.show();
    }
}
