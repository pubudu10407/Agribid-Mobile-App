package com.agribid.firebase.ui.farmer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.Auction;

import java.util.ArrayList;
import java.util.List;

public class CatalogueAdapter extends RecyclerView.Adapter<CatalogueAdapter.VH> {

    public interface OnItemClick {
        void onClick(Auction a);
    }

    private final List<Auction> items = new ArrayList<>();
    private final OnItemClick onItemClick;

    public CatalogueAdapter(OnItemClick onItemClick) {
        this.onItemClick = onItemClick;
    }

    public void setItems(List<Auction> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_catalogue, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Auction a = items.get(position);
        h.tvName.setText(a.productName == null ? "Item" : a.productName);
        String unit = a.unit == null ? "" : a.unit;
        h.tvQty.setText(String.format("%.0f %s", a.quantity, unit).trim());
        h.tvPrice.setText(String.format("Expected Price (min): %.0f LKR/%s", a.basePrice, unit.isEmpty() ? "unit" : unit));
        h.tvDesc.setText(a.category == null ? "" : a.category);
        h.chipNoBids.setText(String.format("No of Bids: %d", a.bidCount));
        h.chipTopBid.setText(String.format("Top Bid: %.0f LKR/%s", a.topBid, unit.isEmpty() ? "unit" : unit));

        h.itemView.setOnClickListener(v -> {
            if (onItemClick != null) onItemClick.onClick(a);
        });

        h.imgItem.setImageResource(R.drawable.img_placeholder);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imgItem;
        TextView tvName;
        TextView tvQty;
        TextView tvPrice;
        TextView tvDesc;
        TextView chipNoBids;
        TextView chipTopBid;

        VH(@NonNull View itemView) {
            super(itemView);
            imgItem = itemView.findViewById(R.id.imgItem);
            tvName = itemView.findViewById(R.id.tvName);
            tvQty = itemView.findViewById(R.id.tvQty);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvDesc = itemView.findViewById(R.id.tvDesc);
            chipNoBids = itemView.findViewById(R.id.chipNoBids);
            chipTopBid = itemView.findViewById(R.id.chipTopBid);
        }
    }
}
