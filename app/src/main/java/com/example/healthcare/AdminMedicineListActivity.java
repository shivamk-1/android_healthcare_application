package com.example.healthcare;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.adapter.MedicineAdapter;
import com.example.healthcare.model.Medicine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays all medicines (active and inactive) for the Admin to add, edit, or manage batches.
 */
public class AdminMedicineListActivity extends AppCompatActivity {

    private List<Medicine> allMedicines = new ArrayList<>();
    private final List<Medicine> filteredMedicines = new ArrayList<>();
    private MedicineAdapter adapter;
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_medicine_list);

        etSearch = findViewById(R.id.etAdminMedSearch);
        ListView lvMedicines = findViewById(R.id.lvAdminMedicines);
        Button btnAdd = findViewById(R.id.btnAdminAddMedicine);
        Button btnBack = findViewById(R.id.btnAdminMedBack);

        adapter = new MedicineAdapter(this, filteredMedicines);
        lvMedicines.setAdapter(adapter);

        btnAdd.setOnClickListener(v ->
                startActivity(new Intent(this, AdminAddEditMedicineActivity.class)));

        btnBack.setOnClickListener(v -> finish());

        lvMedicines.setOnItemClickListener((parent, view, position, id) -> {
            Medicine selected = filteredMedicines.get(position);
            Intent it = new Intent(this, AdminAddEditMedicineActivity.class);
            it.putExtra("medicine_id", selected.getId());
            startActivity(it);
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        loadMedicines();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedicines();
    }

    private void loadMedicines() {
        Database db = new Database(getApplicationContext());
        allMedicines = db.getAllMedicines(true);
        applyFilter();
    }

    private void applyFilter() {
        String q = etSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        filteredMedicines.clear();
        for (Medicine m : allMedicines) {
            if (q.isEmpty() || (m.getName() != null && m.getName().toLowerCase(Locale.getDefault()).contains(q))) {
                filteredMedicines.add(m);
            }
        }
        adapter.notifyDataSetChanged();
    }
}
