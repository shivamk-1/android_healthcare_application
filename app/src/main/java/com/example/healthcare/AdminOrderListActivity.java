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

import com.example.healthcare.adapter.OrderAdapter;
import com.example.healthcare.model.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Allows the Admin to view, search, and filter all customer orders by status.
 */
public class AdminOrderListActivity extends AppCompatActivity {

    private List<Order> allOrders = new ArrayList<>();
    private final List<Order> filteredOrders = new ArrayList<>();
    private OrderAdapter adapter;

    private EditText etSearch;
    private Spinner spinnerStatus;
    private ListView lvOrders;
    private TextView tvEmpty;
    private String selectedStatus = "All";

    private static final String[] STATUS_OPTIONS = {
            "All", "Pending", "Accepted", "Packed", "Out for Delivery", "Delivered", "Rejected", "Cancelled"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_order_list);

        etSearch = findViewById(R.id.etAdminOrderSearch);
        spinnerStatus = findViewById(R.id.spinnerAdminOrderStatus);
        lvOrders = findViewById(R.id.lvAdminOrders);
        tvEmpty = findViewById(R.id.tvAdminOrdersEmpty);
        Button btnBack = findViewById(R.id.btnAdminOrdersBack);

        adapter = new OrderAdapter(this, filteredOrders);
        lvOrders.setAdapter(adapter);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, STATUS_OPTIONS);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(statusAdapter);

        spinnerStatus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedStatus = STATUS_OPTIONS[position];
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        lvOrders.setOnItemClickListener((parent, view, position, id) -> {
            Order selected = filteredOrders.get(position);
            Intent it = new Intent(AdminOrderListActivity.this, AdminOrderDetailsActivity.class);
            it.putExtra("order_id", selected.getOrderId());
            startActivity(it);
        });

        btnBack.setOnClickListener(v -> finish());
        loadOrders();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        Database db = new Database(getApplicationContext());
        allOrders = db.getAllOrders();
        applyFilters();
    }

    private void applyFilters() {
        String query = etSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        filteredOrders.clear();

        for (Order o : allOrders) {
            boolean matchesStatus = "All".equals(selectedStatus)
                    || (o.getStatus() != null && o.getStatus().equalsIgnoreCase(selectedStatus));

            boolean matchesQuery = query.isEmpty()
                    || String.valueOf(o.getOrderId()).contains(query)
                    || (o.getFullName() != null && o.getFullName().toLowerCase(Locale.getDefault()).contains(query))
                    || (o.getUsername() != null && o.getUsername().toLowerCase(Locale.getDefault()).contains(query));

            if (matchesStatus && matchesQuery) {
                filteredOrders.add(o);
            }
        }

        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(filteredOrders.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
