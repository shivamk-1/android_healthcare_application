package com.example.healthcare;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthcare.adapter.MedicineAdapter;
import com.example.healthcare.model.Medicine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays all active medicines from SQLite with search and category filtering.
 */
public class BuyMedicineActivity extends AppCompatActivity {

    private List<Medicine> allMedicines = new ArrayList<>();
    private final List<Medicine> filteredMedicines = new ArrayList<>();
    private MedicineAdapter adapter;

    private ListView lst;
    private EditText edSearch;
    private Spinner spinnerCategory;
    private TextView tvEmpty;
    private Button btnBack, btnGoToCart;

    private String selectedCategory = "All Categories";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buy_medicine);

        lst = findViewById(R.id.listViewDD);
        edSearch = findViewById(R.id.editTextBMSearch);
        spinnerCategory = findViewById(R.id.spinnerBMCategory);
        tvEmpty = findViewById(R.id.tvBMEmpty);
        btnBack = findViewById(R.id.buttonBMBack);
        btnGoToCart = findViewById(R.id.buttonLTDAddToCart);

        adapter = new MedicineAdapter(this, filteredMedicines);
        lst.setAdapter(adapter);

        btnBack.setOnClickListener(view -> {
            startActivity(new Intent(BuyMedicineActivity.this, HomeActivity.class));
            finish();
        });

        btnGoToCart.setOnClickListener(view ->
                startActivity(new Intent(BuyMedicineActivity.this, CartBuyMedicineActivity.class)));

        lst.setOnItemClickListener((adapterView, view, position, l) -> {
            Medicine selected = filteredMedicines.get(position);
            Intent it = new Intent(BuyMedicineActivity.this, BuyMedicineDetailsActivity.class);
            it.putExtra("medicine_id", selected.getId());
            it.putExtra("text1", selected.getName());
            it.putExtra("text2", selected.getDescription());
            it.putExtra("text3", String.valueOf(selected.getPrice()));
            startActivity(it);
        });

        edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        Database db = new Database(getApplicationContext());
        allMedicines = db.getAllMedicines(false);

        List<String> categories = new ArrayList<>();
        categories.add("All Categories");
        categories.addAll(db.getAllCategories());

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, categories);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        int restoreIndex = categories.indexOf(selectedCategory);
        if (restoreIndex >= 0) {
            spinnerCategory.setSelection(restoreIndex, false);
        } else {
            selectedCategory = "All Categories";
        }

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCategory = categories.get(position);
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        applyFilters();
    }

    private void applyFilters() {
        String query = edSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        filteredMedicines.clear();

        for (Medicine m : allMedicines) {
            boolean matchesCategory = "All Categories".equals(selectedCategory)
                    || (m.getCategory() != null && m.getCategory().equalsIgnoreCase(selectedCategory));

            boolean matchesQuery = query.isEmpty()
                    || (m.getName() != null && m.getName().toLowerCase(Locale.getDefault()).contains(query))
                    || (m.getManufacturer() != null && m.getManufacturer().toLowerCase(Locale.getDefault()).contains(query));

            if (matchesCategory && matchesQuery) {
                filteredMedicines.add(m);
            }
        }

        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(filteredMedicines.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
