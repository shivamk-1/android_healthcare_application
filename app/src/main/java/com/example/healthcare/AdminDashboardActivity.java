package com.example.healthcare;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.healthcare.model.Medicine;
import com.example.healthcare.model.MedicineBatch;
import com.example.healthcare.model.Order;

import java.util.List;

/**
 * Admin Dashboard showing summary cards, low-stock & near-expiry alerts,
 * a simple order status breakdown chart, and navigation to Order/Medicine management.
 */
public class AdminDashboardActivity extends AppCompatActivity {

    private TextView tvMedicines, tvCustomers, tvTotalOrders, tvPendingOrders, tvCompletedOrders;
    private TextView tvLowStock, tvNearExpiry;
    private TextView tvChartPending, tvChartActive, tvChartDelivered, tvChartRejected;
    private ProgressBar pbPending, pbActive, pbDelivered, pbRejected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 102);
        }

        // Verify admin session
        SharedPreferences prefs = getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);
        if (!"admin".equals(prefs.getString("user_role", ""))) {
            startActivity(new Intent(this, AdminLoginActivity.class));
            finish();
            return;
        }

        tvMedicines = findViewById(R.id.tvStatMedicines);
        tvCustomers = findViewById(R.id.tvStatCustomers);
        tvTotalOrders = findViewById(R.id.tvStatTotalOrders);
        tvPendingOrders = findViewById(R.id.tvStatPendingOrders);
        tvCompletedOrders = findViewById(R.id.tvStatCompletedOrders);
        tvLowStock = findViewById(R.id.tvStatLowStock);
        tvNearExpiry = findViewById(R.id.tvStatNearExpiry);

        tvChartPending = findViewById(R.id.tvChartPendingLabel);
        tvChartActive = findViewById(R.id.tvChartActiveLabel);
        tvChartDelivered = findViewById(R.id.tvChartDeliveredLabel);
        tvChartRejected = findViewById(R.id.tvChartRejectedLabel);

        pbPending = findViewById(R.id.pbChartPending);
        pbActive = findViewById(R.id.pbChartActive);
        pbDelivered = findViewById(R.id.pbChartDelivered);
        pbRejected = findViewById(R.id.pbChartRejected);

        CardView cardLowStock = findViewById(R.id.cardLowStockAlert);
        CardView cardNearExpiry = findViewById(R.id.cardNearExpiryAlert);
        Button btnOrders = findViewById(R.id.btnAdminManageOrders);
        Button btnMedicines = findViewById(R.id.btnAdminManageMedicines);
        Button btnReports = findViewById(R.id.btnAdminReports);
        Button btnLogout = findViewById(R.id.btnAdminLogout);

        btnOrders.setOnClickListener(v ->
                startActivity(new Intent(this, AdminOrderListActivity.class)));

        btnMedicines.setOnClickListener(v ->
                startActivity(new Intent(this, AdminMedicineListActivity.class)));

        btnReports.setOnClickListener(v ->
                startActivity(new Intent(this, AdminReportsActivity.class)));

        cardLowStock.setOnClickListener(v -> showLowStockDialog());
        cardNearExpiry.setOnClickListener(v -> showNearExpiryDialog());

        btnLogout.setOnClickListener(v -> {
            SharedPreferences.Editor editor = prefs.edit();
            editor.remove("admin_username");
            editor.remove("user_role");
            editor.apply();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        loadStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        Database db = new Database(getApplicationContext());
        List<Medicine> medicines = db.getAllMedicines(true);
        int customersCount = db.getTotalCustomersCount();
        List<Order> orders = db.getAllOrders();
        List<Medicine> lowStockList = db.getLowStockMedicines(DateUtils.DEFAULT_LOW_STOCK_THRESHOLD);
        List<MedicineBatch> nearExpiryList = db.getNearExpiryBatches(DateUtils.DEFAULT_NEAR_EXPIRY_DAYS);

        int pending = 0, active = 0, delivered = 0, rejected = 0;
        for (Order o : orders) {
            String st = o.getStatus() != null ? o.getStatus() : "Pending";
            switch (st) {
                case "Pending":
                    pending++;
                    break;
                case "Accepted":
                case "Packed":
                case "Out for Delivery":
                    active++;
                    break;
                case "Delivered":
                case "Completed":
                    delivered++;
                    break;
                case "Rejected":
                case "Cancelled":
                    rejected++;
                    break;
            }
        }

        tvMedicines.setText(String.valueOf(medicines.size()));
        tvCustomers.setText(String.valueOf(customersCount));
        tvTotalOrders.setText(String.valueOf(orders.size()));
        tvPendingOrders.setText(String.valueOf(pending));
        tvCompletedOrders.setText(String.valueOf(delivered));
        tvLowStock.setText(String.valueOf(lowStockList.size()));
        tvNearExpiry.setText(String.valueOf(nearExpiryList.size()));

        // Trigger local admin notifications if any low-stock or near-expiry items exist
        if (!lowStockList.isEmpty()) {
            NotificationHelper.showNotification(this, 1001,
                    "Low Stock Alert",
                    lowStockList.size() + " medicine(s) are low on stock (<= 10 units).");
        }
        if (!nearExpiryList.isEmpty()) {
            NotificationHelper.showNotification(this, 1002,
                    "Medicine Expiry Alert",
                    nearExpiryList.size() + " batch(es) are expiring within 30 days.");
        }

        // Update simple bar chart
        int total = Math.max(orders.size(), 1);
        tvChartPending.setText("Pending: " + pending);
        pbPending.setProgress((pending * 100) / total);

        tvChartActive.setText("Accepted / In Progress: " + active);
        pbActive.setProgress((active * 100) / total);

        tvChartDelivered.setText("Delivered: " + delivered);
        pbDelivered.setProgress((delivered * 100) / total);

        tvChartRejected.setText("Rejected / Cancelled: " + rejected);
        pbRejected.setProgress((rejected * 100) / total);
    }

    private void showLowStockDialog() {
        Database db = new Database(getApplicationContext());
        List<Medicine> lowStock = db.getLowStockMedicines(DateUtils.DEFAULT_LOW_STOCK_THRESHOLD);
        StringBuilder sb = new StringBuilder();
        if (lowStock.isEmpty()) {
            sb.append("All active medicines have healthy stock (> 10 units).");
        } else {
            for (Medicine m : lowStock) {
                sb.append("• ").append(m.getName())
                        .append(" — ").append(m.getTotalAvailableQuantity()).append(" left\n");
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Low-Stock Medicines (<= 10)")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showNearExpiryDialog() {
        Database db = new Database(getApplicationContext());
        List<MedicineBatch> nearExpiry = db.getNearExpiryBatches(DateUtils.DEFAULT_NEAR_EXPIRY_DAYS);
        List<MedicineBatch> expired = db.getExpiredBatches();

        StringBuilder sb = new StringBuilder();
        if (nearExpiry.isEmpty() && expired.isEmpty()) {
            sb.append("No batches are expired or expiring within 30 days.");
        } else {
            if (!nearExpiry.isEmpty()) {
                sb.append("Expiring within 30 days:\n");
                for (MedicineBatch b : nearExpiry) {
                    Medicine m = db.getMedicineById(b.getMedicineId());
                    String name = m != null ? m.getName() : "Med #" + b.getMedicineId();
                    sb.append("• ").append(name)
                            .append(" (Batch ").append(b.getBatchNumber()).append(")")
                            .append(" Exp: ").append(b.getExpiryDate())
                            .append(" Qty: ").append(b.getQuantity()).append("\n");
                }
            }
            if (!expired.isEmpty()) {
                sb.append("\nAlready Expired:\n");
                for (MedicineBatch b : expired) {
                    Medicine m = db.getMedicineById(b.getMedicineId());
                    String name = m != null ? m.getName() : "Med #" + b.getMedicineId();
                    sb.append("• ").append(name)
                            .append(" (Batch ").append(b.getBatchNumber()).append(")")
                            .append(" Exp: ").append(b.getExpiryDate())
                            .append(" Qty: ").append(b.getQuantity()).append("\n");
                }
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Expiry Alerts")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }
}
