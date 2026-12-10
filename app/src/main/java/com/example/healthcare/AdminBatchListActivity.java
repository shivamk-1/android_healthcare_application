package com.example.healthcare;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.adapter.BatchAdapter;
import com.example.healthcare.model.MedicineBatch;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Lets the Admin view, add, edit, or delete individual batches (with Mfg/Expiry dates & quantity)
 * for a specific medicine.
 */
public class AdminBatchListActivity extends AppCompatActivity {

    private int medicineId;
    private final List<MedicineBatch> batches = new ArrayList<>();
    private BatchAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_batch_list);

        medicineId = getIntent().getIntExtra("medicine_id", 0);
        String medName = getIntent().getStringExtra("medicine_name");

        TextView tvHeader = findViewById(R.id.tvBatchHeader);
        tvHeader.setText(medName != null ? "Batches: " + medName : "Manage Batches");

        tvEmpty = findViewById(R.id.tvBatchesEmpty);
        ListView lvBatches = findViewById(R.id.lvBatches);
        Button btnAddBatch = findViewById(R.id.btnAddBatch);
        Button btnBack = findViewById(R.id.btnBatchBack);

        adapter = new BatchAdapter(this, batches);
        lvBatches.setAdapter(adapter);

        btnAddBatch.setOnClickListener(v -> showAddOrEditBatchDialog(null));
        btnBack.setOnClickListener(v -> finish());

        lvBatches.setOnItemClickListener((parent, view, position, id) ->
                showAddOrEditBatchDialog(batches.get(position)));

        loadBatches();
    }

    private void loadBatches() {
        Database db = new Database(getApplicationContext());
        batches.clear();
        batches.addAll(db.getBatchesForMedicine(medicineId));
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(batches.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAddOrEditBatchDialog(MedicineBatch existing) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 16);

        EditText etBatchNo = new EditText(this);
        etBatchNo.setHint("Batch Number (e.g. B301)");
        layout.addView(etBatchNo);

        EditText etQty = new EditText(this);
        etQty.setHint("Quantity");
        etQty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        layout.addView(etQty);

        Button btnMfgDate = new Button(this);
        final String[] mfgDateHolder = {existing != null ? existing.getMfgDate() : DateUtils.getTodayDateString()};
        btnMfgDate.setText("Mfg Date: " + mfgDateHolder[0]);
        btnMfgDate.setOnClickListener(v -> pickDate(mfgDateHolder, btnMfgDate, "Mfg Date: "));
        layout.addView(btnMfgDate);

        Button btnExpDate = new Button(this);
        final String[] expDateHolder = {existing != null ? existing.getExpiryDate() : DateUtils.getDateAfterDays(365)};
        btnExpDate.setText("Expiry Date: " + expDateHolder[0]);
        btnExpDate.setOnClickListener(v -> pickDate(expDateHolder, btnExpDate, "Expiry Date: "));
        layout.addView(btnExpDate);

        if (existing != null) {
            etBatchNo.setText(existing.getBatchNumber());
            etQty.setText(String.valueOf(existing.getQuantity()));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Add Batch" : "Edit Batch")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String batchNo = etBatchNo.getText().toString().trim();
                    String qtyStr = etQty.getText().toString().trim();
                    if (batchNo.isEmpty() || qtyStr.isEmpty()) {
                        Toast.makeText(this, "Batch number and quantity are required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int qty;
                    try {
                        qty = Integer.parseInt(qtyStr);
                        if (qty < 0) throw new NumberFormatException();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid quantity", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Database db = new Database(getApplicationContext());
                    if (existing == null) {
                        MedicineBatch b = new MedicineBatch();
                        b.setMedicineId(medicineId);
                        b.setBatchNumber(batchNo);
                        b.setMfgDate(mfgDateHolder[0]);
                        b.setExpiryDate(expDateHolder[0]);
                        b.setQuantity(qty);
                        db.addBatch(b);
                        Toast.makeText(this, "Batch added", Toast.LENGTH_SHORT).show();
                    } else {
                        existing.setBatchNumber(batchNo);
                        existing.setMfgDate(mfgDateHolder[0]);
                        existing.setExpiryDate(expDateHolder[0]);
                        existing.setQuantity(qty);
                        db.updateBatch(existing);
                        Toast.makeText(this, "Batch updated", Toast.LENGTH_SHORT).show();
                    }
                    loadBatches();
                })
                .setNegativeButton("Cancel", null);

        if (existing != null) {
            builder.setNeutralButton("Delete", (dialog, which) -> {
                Database db = new Database(getApplicationContext());
                db.deleteBatch(existing.getBatchId());
                Toast.makeText(this, "Batch deleted", Toast.LENGTH_SHORT).show();
                loadBatches();
            });
        }

        builder.show();
    }

    private void pickDate(String[] targetHolder, Button targetBtn, String prefix) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            targetHolder[0] = formatted;
            targetBtn.setText(prefix + formatted);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
