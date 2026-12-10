package com.example.healthcare;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.Order;
import com.example.healthcare.model.OrderItem;

import java.util.List;
import java.util.Locale;

/**
 * Generates and displays a clean pharmacy invoice for an order,
 * with a Share button to export or send the invoice text.
 */
public class InvoiceActivity extends AppCompatActivity {

    private String invoiceText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_invoice);

        TextView tvBody = findViewById(R.id.tvInvoiceBody);
        Button btnShare = findViewById(R.id.btnShareInvoice);
        Button btnBack = findViewById(R.id.btnInvoiceBack);

        int orderId = getIntent().getIntExtra("order_id", 0);
        Database db = new Database(getApplicationContext());
        Order order = db.getOrderById(orderId);

        if (order == null) {
            Toast.makeText(this, "Order not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        List<OrderItem> items = db.getOrderItems(orderId);
        invoiceText = buildInvoiceText(order, items);
        tvBody.setText(invoiceText);

        btnShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "HealthBridge Invoice #" + order.getOrderId());
            shareIntent.putExtra(Intent.EXTRA_TEXT, invoiceText);
            startActivity(Intent.createChooser(shareIntent, "Share Invoice via"));
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private String buildInvoiceText(Order order, List<OrderItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================\n");
        sb.append("     HEALTHBRIDGE PHARMACY      \n");
        sb.append("================================\n");
        sb.append("Invoice #: INV-").append(order.getOrderId()).append("\n");
        sb.append("Status   : ").append(order.getStatus()).append("\n");
        sb.append("Date     : ").append(order.getDate()).append("\n");
        sb.append("--------------------------------\n");
        sb.append("Customer : ").append(order.getFullName()).append("\n");
        sb.append("Phone    : ").append(order.getContactNo()).append("\n");
        sb.append("Address  : ").append(order.getAddress()).append("\n");
        sb.append("Pin Code : ").append(order.getPincode()).append("\n");
        sb.append("--------------------------------\n");
        sb.append("ITEMS:\n\n");

        for (OrderItem item : items) {
            sb.append(item.getMedicineName()).append("\n");
            sb.append(String.format(Locale.getDefault(),
                    "  Batch: %s | %d x ₹%.2f = ₹%.2f\n",
                    item.getBatchNumber(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getLineTotal()));
        }

        sb.append("\n--------------------------------\n");
        sb.append(String.format(Locale.getDefault(), "GRAND TOTAL: ₹%.2f\n", order.getTotalAmount()));
        sb.append("================================\n");
        sb.append("  Thank you for choosing HealthBridge!\n");
        return sb.toString();
    }
}
