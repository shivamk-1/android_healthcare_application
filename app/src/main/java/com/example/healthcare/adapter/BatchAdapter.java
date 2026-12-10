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
import com.example.healthcare.model.MedicineBatch;

import java.util.List;

/**
 * Adapter to display individual medicine batches with expiry status.
 */
public class BatchAdapter extends BaseAdapter {

    private final List<MedicineBatch> batches;
    private final LayoutInflater inflater;

    public BatchAdapter(Context context, List<MedicineBatch> batches) {
        this.batches = batches;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return batches.size();
    }

    @Override
    public Object getItem(int position) {
        return batches.get(position);
    }

    @Override
    public long getItemId(int position) {
        return batches.get(position).getBatchId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_batch, parent, false);
        }

        MedicineBatch b = batches.get(position);
        TextView tvNum = convertView.findViewById(R.id.tvBatchNumber);
        TextView tvStatus = convertView.findViewById(R.id.tvBatchStatus);
        TextView tvDates = convertView.findViewById(R.id.tvBatchDates);
        TextView tvQty = convertView.findViewById(R.id.tvBatchQty);

        tvNum.setText("Batch: " + b.getBatchNumber());
        tvDates.setText("Mfg: " + b.getMfgDate() + "  •  Exp: " + b.getExpiryDate());
        tvQty.setText("Quantity: " + b.getQuantity());

        String today = DateUtils.getTodayDateString();
        if (DateUtils.isExpired(b.getExpiryDate(), today)) {
            tvStatus.setText("EXPIRED");
            tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"));
            tvStatus.setTextColor(Color.parseColor("#C62828"));
        } else if (DateUtils.isNearExpiry(b.getExpiryDate(), today, DateUtils.DEFAULT_NEAR_EXPIRY_DAYS)) {
            tvStatus.setText("NEAR EXPIRY");
            tvStatus.setBackgroundColor(Color.parseColor("#FFF8E1"));
            tvStatus.setTextColor(Color.parseColor("#E65100"));
        } else {
            tvStatus.setText("VALID");
            tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"));
            tvStatus.setTextColor(Color.parseColor("#2E7D32"));
        }

        return convertView;
    }
}
