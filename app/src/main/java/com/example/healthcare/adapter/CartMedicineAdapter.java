package com.example.healthcare.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.healthcare.Database;
import com.example.healthcare.R;
import com.example.healthcare.model.CartItem;
import com.example.healthcare.model.Medicine;

import java.util.List;
import java.util.Locale;

/**
 * Adapter for CartBuyMedicineActivity that supports quantity +/- and item removal.
 */
public class CartMedicineAdapter extends BaseAdapter {

    public interface OnCartChangedListener {
        void onCartChanged();
    }

    private final Context context;
    private final List<CartItem> items;
    private final LayoutInflater inflater;
    private final OnCartChangedListener listener;

    public CartMedicineAdapter(Context context, List<CartItem> items, OnCartChangedListener listener) {
        this.context = context;
        this.items = items;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Object getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getCartId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_cart_medicine, parent, false);
        }

        CartItem item = items.get(position);

        TextView tvName = convertView.findViewById(R.id.tvCartMedName);
        TextView tvUnitPrice = convertView.findViewById(R.id.tvCartUnitPrice);
        TextView tvQty = convertView.findViewById(R.id.tvCartQty);
        TextView tvSubtotal = convertView.findViewById(R.id.tvCartSubtotal);
        Button btnMinus = convertView.findViewById(R.id.btnCartMinus);
        Button btnPlus = convertView.findViewById(R.id.btnCartPlus);
        Button btnRemove = convertView.findViewById(R.id.btnCartRemove);

        tvName.setText(item.getProductName());
        tvUnitPrice.setText(String.format(Locale.getDefault(), "₹%.2f each", item.getUnitPrice()));
        tvQty.setText(String.valueOf(item.getQuantity()));
        tvSubtotal.setText(String.format(Locale.getDefault(), "₹%.2f", item.getSubtotal()));

        btnMinus.setOnClickListener(v -> {
            Database db = new Database(context);
            int newQty = item.getQuantity() - 1;
            db.updateCartQuantity(item.getCartId(), newQty);
            if (listener != null) {
                listener.onCartChanged();
            }
        });

        btnPlus.setOnClickListener(v -> {
            Database db = new Database(context);
            if (item.getMedicineId() > 0) {
                Medicine med = db.getMedicineById(item.getMedicineId());
                if (med != null && item.getQuantity() + 1 > med.getTotalAvailableQuantity()) {
                    Toast.makeText(context, "Only " + med.getTotalAvailableQuantity() + " available in stock", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            db.updateCartQuantity(item.getCartId(), item.getQuantity() + 1);
            if (listener != null) {
                listener.onCartChanged();
            }
        });

        btnRemove.setOnClickListener(v -> {
            Database db = new Database(context);
            db.removeCartItem(item.getCartId());
            if (listener != null) {
                listener.onCartChanged();
            }
        });

        return convertView;
    }
}
