package com.agribid.firebase.ui.vendor;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.NotificationModel;
import com.agribid.firebase.util.Ui;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VendorNotificationAdapter extends RecyclerView.Adapter<VendorNotificationAdapter.VH> {

    private final List<NotificationModel> items = new ArrayList<>();

    public void setItems(List<NotificationModel> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_notification_item, parent, false);
        return new VH(v);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        NotificationModel n = items.get(position);

        h.tvTitle.setText(n.title == null ? "Notification" : n.title);
        h.tvMsg.setText(n.message == null ? "" : n.message);

        h.itemView.setOnLongClickListener(v -> {
            Ui.confirm(
                    (Activity) v.getContext(),
                    "Delete notification",
                    "Remove this notification?",
                    () -> FirebaseFirestore.getInstance()
                            .collection("notifications")
                            .document(n.notifiId)
                            .delete()
            );
            return true;
        });


        if (n.createdAt != null) {
            String t = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(new Date(n.createdAt));
            h.tvTime.setText(t);
        } else {
            h.tvTime.setText("");
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMsg, tvTime;
        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvMsg   = itemView.findViewById(R.id.tvNotifMessage);
            tvTime  = itemView.findViewById(R.id.tvNotifTime);
        }
    }
}
