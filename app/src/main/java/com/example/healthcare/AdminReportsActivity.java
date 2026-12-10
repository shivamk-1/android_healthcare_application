package com.example.healthcare;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.Medicine;
import com.example.healthcare.model.MedicineBatch;
import com.example.healthcare.model.Order;

import java.util.List;
import java.util.Locale;

/**
 * Displays a basic Sales Summary and Inventory Health Report for the Admin.
 */
public class AdminReportsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_reports);

        TextView tvSales = findViewById(R.id.tvSalesReportBody);
        TextView tvInventory = findViewById(R.id.tvInventoryReportBody);
        Button btnBack = findViewById(R.id.btnReportsBack);

        btnBack.setOnClickListener(v -> finish());

        Database db = new Database(getApplicationContext());
        List<Order> orders = db.getAllOrders();

        int validOrders = 0;
        int deliveredOrders = 0;
        double totalRevenue = 0;
        double deliveredRevenue = 0;

        for (Order o : orders) {
            String st = o.getStatus() != null ? o.getStatus() : "Pending";
            if (!"Rejected".equalsIgnoreCase(st) && !"Cancelled".equalsIgnoreCase(st)) {
                validOrders++;
                totalRevenue += o.getTotalAmount();
            }
            if ("Delivered".equalsIgnoreCase(st) || "Completed".equalsIgnoreCase(st)) {
                deliveredOrders++;
                deliveredRevenue += o.getTotalAmount();
            }
        }

        double avgOrder = validOrders > 0 ? totalRevenue / validOrders : 0;

        String salesReport = "SALES SUMMARY\n"
                + "-----------------------------\n"
                + "Total Orders (All): " + orders.size() + "\n"
                + "Active/Valid Orders: " + validOrders + "\n"
                + "Delivered Orders: " + deliveredOrders + "\n"
                + String.format(Locale.getDefault(), "Total Order Value: ₹%.2f\n", totalRevenue)
                + String.format(Locale.getDefault(), "Delivered Revenue: ₹%.2f\n", deliveredRevenue)
                + String.format(Locale.getDefault(), "Avg. Order Value: ₹%.2f", avgOrder);
        tvSales.setText(salesReport);

        List<Medicine> allMeds = db.getAllMedicines(true);
        List<Medicine> lowStock = db.getLowStockMedicines(DateUtils.DEFAULT_LOW_STOCK_THRESHOLD);
        List<MedicineBatch> nearExpiry = db.getNearExpiryBatches(DateUtils.DEFAULT_NEAR_EXPIRY_DAYS);
        List<MedicineBatch> expired = db.getExpiredBatches();

        int activeCount = 0;
        int totalUnits = 0;
        for (Medicine m : allMeds) {
            if (m.isActive()) activeCount++;
            totalUnits += m.getTotalAvailableQuantity();
        }

        StringBuilder inv = new StringBuilder();
        inv.append("INVENTORY REPORT\n")
                .append("-----------------------------\n")
                .append("Total Medicines: ").append(allMeds.size()).append(" (Active: ").append(activeCount).append(")\n")
                .append("Total Valid Units in Stock: ").append(totalUnits).append("\n")
                .append("Low-Stock Medicines (<=10): ").append(lowStock.size()).append("\n")
                .append("Near-Expiry Batches (<=30d): ").append(nearExpiry.size()).append("\n")
                .append("Expired Batches (w/ qty > 0): ").append(expired.size()).append("\n");

        if (!lowStock.isEmpty()) {
            inv.append("\nLow-Stock Items:\n");
            for (Medicine m : lowStock) {
                inv.append("• ").append(m.getName()).append(" (").append(m.getTotalAvailableQuantity()).append(" left)\n");
            }
        }

        tvInventory.setText(inv.toString());
    }
}
