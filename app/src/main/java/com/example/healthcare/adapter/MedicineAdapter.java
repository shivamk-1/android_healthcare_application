package com.example.healthcare.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.healthcare.DateUtils;
import com.example.healthcare.R;
import com.example.healthcare.model.Medicine;

import java.util.List;
import java.util.Locale;

/**
 * Adapter to display Medicine cards in BuyMedicineActivity's ListView.
 */
public class MedicineAdapter extends BaseAdapter {

    private final Context context;
    private final List<Medicine> medicines;
    private final LayoutInflater inflater;

    public MedicineAdapter(Context context, List<Medicine> medicines) {
        this.context = context;
        this.medicines = medicines;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return medicines.size();
    }

    @Override
    public Object getItem(int position) {
        return medicines.get(position);
    }

    @Override
    public long getItemId(int position) {
        return medicines.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_medicine, parent, false);
        }

        Medicine med = medicines.get(position);

        TextView tvName = convertView.findViewById(R.id.tvMedName);
        TextView tvPrice = convertView.findViewById(R.id.tvMedPrice);
        TextView tvMeta = convertView.findViewById(R.id.tvMedMeta);
        TextView tvStock = convertView.findViewById(R.id.tvMedStock);
        TextView tvExpiry = convertView.findViewById(R.id.tvMedExpiry);

        tvName.setText(med.getName());
        tvPrice.setText(String.format(Locale.getDefault(), "₹%.2f", med.getPrice()));

        String category = med.getCategory() != null ? med.getCategory() : "General";
        String manufacturer = med.getManufacturer() != null ? med.getManufacturer() : "";
        tvMeta.setText(manufacturer.isEmpty() ? category : category + " • " + manufacturer);

        int qty = med.getTotalAvailableQuantity();
        if (qty <= 0) {
            tvStock.setText("Out of Stock / Expired");
            tvStock.setTextColor(Color.parseColor("#C62828"));
            tvExpiry.setText("Unavailable");
        } else if (DateUtils.isLowStock(qty, DateUtils.DEFAULT_LOW_STOCK_THRESHOLD)) {
            tvStock.setText("Low Stock: " + qty + " left");
            tvStock.setTextColor(Color.parseColor("#EF6C00"));
            tvExpiry.setText(med.getNearestExpiryDate() != null ? "Exp: " + med.getNearestExpiryDate() : "");
        } else {
            tvStock.setText("In Stock: " + qty);
            tvStock.setTextColor(Color.parseColor("#2E7D32"));
            tvExpiry.setText(med.getNearestExpiryDate() != null ? "Exp: " + med.getNearestExpiryDate() : "");
        }

        return convertView;
    }
}
