package com.example.healthcare.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.healthcare.R;
import com.example.healthcare.model.Order;

import java.util.List;
import java.util.Locale;

/**
 * Adapter to display customer orders and legacy bookings with status badges.
 */
public class OrderAdapter extends BaseAdapter {

    private final List<Order> orders;
    private final LayoutInflater inflater;

    public OrderAdapter(Context context, List<Order> orders) {
        this.orders = orders;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return orders.size();
    }

    @Override
    public Object getItem(int position) {
        return orders.get(position);
    }

    @Override
    public long getItemId(int position) {
        return orders.get(position).getOrderId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_order, parent, false);
        }

        Order order = orders.get(position);

        TextView tvTitle = convertView.findViewById(R.id.tvOrderTitle);
        TextView tvStatus = convertView.findViewById(R.id.tvOrderStatus);
        TextView tvSubtitle = convertView.findViewById(R.id.tvOrderSubtitle);
        TextView tvAmount = convertView.findViewById(R.id.tvOrderAmount);

        if (order.getOrderId() > 0) {
            tvTitle.setText("Order #" + order.getOrderId() + " • " + order.getFullName());
        } else {
            tvTitle.setText(order.getFullName() + " (" + order.getOrderType() + ")");
        }

        String status = order.getStatus() != null ? order.getStatus() : "Pending";
        tvStatus.setText(status);
        applyStatusStyle(tvStatus, status);

        String datePart = order.getDate() != null ? order.getDate() : "";
        String timePart = (order.getTime() != null && !order.getTime().isEmpty()) ? " " + order.getTime() : "";
        tvSubtitle.setText(order.getAddress() + "\nDelivery/Date: " + datePart + timePart);

        tvAmount.setText(String.format(Locale.getDefault(), "Total: ₹%.2f", order.getTotalAmount()));

        return convertView;
    }

    private void applyStatusStyle(TextView tv, String status) {
        switch (status) {
            case "Delivered":
            case "Completed":
                tv.setBackgroundColor(Color.parseColor("#E8F5E9"));
                tv.setTextColor(Color.parseColor("#2E7D32"));
                break;
            case "Accepted":
            case "Packed":
            case "Out for Delivery":
                tv.setBackgroundColor(Color.parseColor("#FFF3E0"));
                tv.setTextColor(Color.parseColor("#EF6C00"));
                break;
            case "Rejected":
            case "Cancelled":
                tv.setBackgroundColor(Color.parseColor("#FFEBEE"));
                tv.setTextColor(Color.parseColor("#C62828"));
                break;
            default:
                tv.setBackgroundColor(Color.parseColor("#E3F2FD"));
                tv.setTextColor(Color.parseColor("#1565C0"));
                break;
        }
    }
}
