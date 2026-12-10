package com.example.healthcare;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.Order;
import com.example.healthcare.model.OrderItem;

import java.util.List;
import java.util.Locale;

/**
 * Displays full customer & itemized medicine details for an order
 * and lets the Admin Accept, Reject, or update its delivery status.
 */
public class AdminOrderDetailsActivity extends AppCompatActivity {

    private TextView tvHeader, tvInfo;
    private Spinner spinnerStatus;
    private Button btnViewPrescription, btnViewInvoice;
    private int orderId;
    private String prescriptionUri;

    private static final String[] ORDER_STATUSES = {
            "Pending", "Accepted", "Packed", "Out for Delivery", "Delivered", "Rejected"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_order_details);

        tvHeader = findViewById(R.id.tvAdminOrderDetHeader);
        tvInfo = findViewById(R.id.tvAdminOrderInfo);
        spinnerStatus = findViewById(R.id.spinnerAdminUpdateStatus);
        Button btnAccept = findViewById(R.id.btnAdminAcceptOrder);
        Button btnReject = findViewById(R.id.btnAdminRejectOrder);
        Button btnSaveStatus = findViewById(R.id.btnAdminSaveStatus);
        btnViewPrescription = findViewById(R.id.btnAdminViewPrescription);
        btnViewInvoice = findViewById(R.id.btnAdminViewInvoice);
        Button btnBack = findViewById(R.id.btnAdminOrderDetBack);

        orderId = getIntent().getIntExtra("order_id", 0);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, ORDER_STATUSES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);

        btnAccept.setOnClickListener(v -> updateStatus("Accepted"));
        btnReject.setOnClickListener(v -> updateStatus("Rejected"));
        btnSaveStatus.setOnClickListener(v -> updateStatus(ORDER_STATUSES[spinnerStatus.getSelectedItemPosition()]));
        btnViewPrescription.setOnClickListener(v -> showPrescriptionDialog());
        btnViewInvoice.setOnClickListener(v -> {
            Intent inv = new Intent(this, InvoiceActivity.class);
            inv.putExtra("order_id", orderId);
            startActivity(inv);
        });
        btnBack.setOnClickListener(v -> finish());

        loadOrderDetails();
    }

    private void loadOrderDetails() {
        Database db = new Database(getApplicationContext());
        Order order = db.getOrderById(orderId);
        if (order == null) {
            Toast.makeText(this, "Order not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvHeader.setText("Order #" + order.getOrderId());
        prescriptionUri = order.getPrescriptionUri();
        btnViewPrescription.setVisibility(
                (prescriptionUri != null && !prescriptionUri.isEmpty()) ? View.VISIBLE : View.GONE);

        List<OrderItem> items = db.getOrderItems(orderId);
        StringBuilder sb = new StringBuilder();
        sb.append("Status: ").append(order.getStatus()).append("\n");
        sb.append("Customer: ").append(order.getFullName()).append(" (@").append(order.getUsername()).append(")\n");
        sb.append("Phone: ").append(order.getContactNo()).append("\n");
        sb.append("Address: ").append(order.getAddress()).append(" - ").append(order.getPincode()).append("\n");
        sb.append("Delivery Date: ").append(order.getDate()).append("\n\n");
        sb.append("Ordered Medicines:\n");
        for (OrderItem item : items) {
            sb.append("• ").append(item.getMedicineName())
                    .append(" x").append(item.getQuantity())
                    .append(" (Batch: ").append(item.getBatchNumber()).append(")")
                    .append(String.format(Locale.getDefault(), " = ₹%.2f\n", item.getLineTotal()));
        }
        sb.append(String.format(Locale.getDefault(), "\nTotal Amount: ₹%.2f", order.getTotalAmount()));
        tvInfo.setText(sb.toString());

        for (int i = 0; i < ORDER_STATUSES.length; i++) {
            if (ORDER_STATUSES[i].equalsIgnoreCase(order.getStatus())) {
                spinnerStatus.setSelection(i);
                break;
            }
        }
    }

    private void showPrescriptionDialog() {
        ImageView imageView = new ImageView(this);
        imageView.setAdjustViewBounds(true);
        imageView.setPadding(24, 24, 24, 24);
        try {
            imageView.setImageURI(Uri.parse(prescriptionUri));
        } catch (Exception e) {
            Toast.makeText(this, "Could not load prescription image", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Attached Prescription")
                .setView(imageView)
                .setPositiveButton("Verify & Accept Order", (d, w) -> updateStatus("Accepted"))
                .setNegativeButton("Close", null)
                .show();
    }

    private void updateStatus(String newStatus) {
        Database db = new Database(getApplicationContext());
        db.updateOrderStatus(orderId, newStatus);
        NotificationHelper.showNotification(this, orderId,
                "Order #" + orderId + " Updated",
                "Order status is now: " + newStatus);
        Toast.makeText(this, "Order #" + orderId + " updated to " + newStatus, Toast.LENGTH_SHORT).show();
        loadOrderDetails();
    }
}
