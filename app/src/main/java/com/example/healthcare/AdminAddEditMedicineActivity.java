package com.example.healthcare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.model.Medicine;

/**
 * Allows the Admin to add a new medicine or edit/deactivate an existing medicine,
 * and navigate to manage its batches & expiry dates.
 */
public class AdminAddEditMedicineActivity extends AppCompatActivity {

    private EditText etName, etCategory, etManufacturer, etPrice, etDescription;
    private CheckBox cbActive;
    private Button btnSave, btnManageBatches, btnBack;
    private TextView tvHeader;

    private int medicineId = 0;
    private Medicine currentMedicine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_add_edit_medicine);

        tvHeader = findViewById(R.id.tvAddEditMedHeader);
        etName = findViewById(R.id.etMedName);
        etCategory = findViewById(R.id.etMedCategory);
        etManufacturer = findViewById(R.id.etMedManufacturer);
        etPrice = findViewById(R.id.etMedPrice);
        etDescription = findViewById(R.id.etMedDescription);
        cbActive = findViewById(R.id.cbMedActive);
        btnSave = findViewById(R.id.btnSaveMedicine);
        btnManageBatches = findViewById(R.id.btnManageBatches);
        btnBack = findViewById(R.id.btnAddEditMedBack);

        medicineId = getIntent().getIntExtra("medicine_id", 0);
        Database db = new Database(getApplicationContext());

        if (medicineId > 0) {
            currentMedicine = db.getMedicineById(medicineId);
            if (currentMedicine != null) {
                tvHeader.setText("Edit Medicine");
                etName.setText(currentMedicine.getName());
                etCategory.setText(currentMedicine.getCategory());
                etManufacturer.setText(currentMedicine.getManufacturer());
                etPrice.setText(String.valueOf(currentMedicine.getPrice()));
                etDescription.setText(currentMedicine.getDescription());
                cbActive.setChecked(currentMedicine.isActive());
                btnManageBatches.setVisibility(View.VISIBLE);
            }
        }

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String category = etCategory.getText().toString().trim();
            String manufacturer = etManufacturer.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            if (name.isEmpty() || category.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "Name, Category, and Price are required", Toast.LENGTH_SHORT).show();
                return;
            }

            double price;
            try {
                price = Double.parseDouble(priceStr);
                if (price < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Enter a valid price", Toast.LENGTH_SHORT).show();
                return;
            }

            if (medicineId > 0 && currentMedicine != null) {
                currentMedicine.setName(name);
                currentMedicine.setCategory(category);
                currentMedicine.setManufacturer(manufacturer);
                currentMedicine.setPrice(price);
                currentMedicine.setDescription(description);
                currentMedicine.setActive(cbActive.isChecked());
                db.updateMedicine(currentMedicine);
                Toast.makeText(this, "Medicine updated", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Medicine med = new Medicine();
                med.setName(name);
                med.setCategory(category);
                med.setManufacturer(manufacturer);
                med.setPrice(price);
                med.setDescription(description);
                med.setActive(cbActive.isChecked());
                long newId = db.addMedicine(med);
                Toast.makeText(this, "Medicine added! Now add a batch.", Toast.LENGTH_SHORT).show();
                Intent it = new Intent(this, AdminBatchListActivity.class);
                it.putExtra("medicine_id", (int) newId);
                it.putExtra("medicine_name", name);
                startActivity(it);
                finish();
            }
        });

        btnManageBatches.setOnClickListener(v -> {
            Intent it = new Intent(this, AdminBatchListActivity.class);
            it.putExtra("medicine_id", medicineId);
            it.putExtra("medicine_name", etName.getText().toString().trim());
            startActivity(it);
        });

        btnBack.setOnClickListener(v -> finish());
    }
}
