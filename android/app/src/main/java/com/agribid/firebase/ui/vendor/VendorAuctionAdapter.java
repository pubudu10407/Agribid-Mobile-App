package com.agribid.firebase.ui.vendor;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.Auction;

import java.util.ArrayList;
import java.util.List;

public class VendorAuctionAdapter extends RecyclerView.Adapter<VendorAuctionAdapter.VH> {

    public interface OnAuctionClick {
        void onAuctionClick(Auction auction);
    }

    private final List<Auction> items = new ArrayList<>();
    private final OnAuctionClick listener;

    public VendorAuctionAdapter(OnAuctionClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Auction> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_vendor_auction_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Auction a = items.get(position);

        String name = a.productName == null ? "Item" : a.productName;
        String qty = a.quantity + (a.unit == null ? "" : (" " + a.unit));
        String price = "Rs " + (long) a.basePrice;
        String category = a.category == null ? "-" : a.category;
        String status = a.status == null ? "" : a.status;

        h.tvTitle.setText(name);
        h.tvSub1.setText(qty + " • " + category);
        h.tvSub2.setText(price);
        h.tvStatus.setText(status);

        // Status badge background (reuse farmer drawables if you want)
        if ("Active".equalsIgnoreCase(status)) {
            h.tvStatus.setBackgroundResource(R.drawable.bg_active_card);
        } else if ("Finalizing".equalsIgnoreCase(status)) {
            h.tvStatus.setBackgroundResource(R.drawable.bd_finalizing_card);
        } else if ("End".equalsIgnoreCase(status) || "Ended".equalsIgnoreCase(status)) {
            h.tvStatus.setBackgroundResource(R.drawable.bg_end_car); // create this drawable if missing
        }
//        else {
//            h.tvStatus.setBackgroundResource(R.drawable.bg_status_neutral); // optional
//        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onAuctionClick(a);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub1, tvSub2, tvStatus;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSub1  = itemView.findViewById(R.id.tvSub1);
            tvSub2  = itemView.findViewById(R.id.tvSub2);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}

