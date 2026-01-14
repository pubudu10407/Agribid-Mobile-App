package com.agribid.firebase.ui.vendor;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.model.Bid;

import com.agribid.firebase.R;
import com.agribid.firebase.util.Ui;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VendorBidAdapter extends RecyclerView.Adapter<VendorBidAdapter.VH> {

    public interface OnBidClick {
        void onBidClick(Bid bid);
    }

    private final List<Bid> items = new ArrayList<>();
    private final OnBidClick listener;

    private FirebaseAuth auth = FirebaseAuth.getInstance();

    public VendorBidAdapter(OnBidClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Bid> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_vendor_bid_item, parent, false);
        return new VH(v);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Bid b = items.get(position);

        String pn = b.productName == null ? "Bid" : b.productName;
        String ttl = pn + " (" + b.auctionId + ")";

        h.tvTitle.setText(ttl);

        String price = "Rs " + b.bidAmount;

        h.tvSub1.setText(price);

        String vendor = b.vendorName == null ? "Vendor" : b.vendorName;
        String CreatedAt = b.createdAt == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(b.createdAt));

        h.tvMetaData.setText("Bid Placed By "+ vendor +" at "+CreatedAt);

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onBidClick(b);
        });

        String uid = auth.getUid();
        GradientDrawable bg = (GradientDrawable) h.itemView.getBackground().mutate();
        if (uid != null && uid.equals(b.vendorId)) {
//            h.itemView.setBackgroundResource(R.drawable.bg_card_soft_own);
            bg.setColor(Color.parseColor("#F3FAD9"));      // background
            bg.setStroke(1, Color.parseColor("#FF9500"));  // border
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub1, tvMetaData/*, tvStatus*/;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle  = itemView.findViewById(R.id.tvBidAuctionTitle);
            tvSub1   = itemView.findViewById(R.id.tvBidPrice);
//            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMetaData = itemView.findViewById(R.id.tvBidMeta);
        }
    }
}

