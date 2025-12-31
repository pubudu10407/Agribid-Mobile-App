package com.agribid.firebase.ui.farmer;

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

public class CatalogueAdapter extends RecyclerView.Adapter<CatalogueAdapter.VH> {

    public interface OnItemClick {
        void onClick(Auction item);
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
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_catalogue_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Auction a = items.get(position);

        String name = a.productName == null ? "Item" : a.productName;
        String qty = (a.quantity) + (a.unit == null ? "" : (" " + a.unit));
        String price = "Rs " + a.basePrice;
        String status = a.status == null ? "" : a.status;
        String Note = a.notes == null ? "" : a.notes;


        h.tvTitle.setText(name);
        h.tvSub1.setText(qty);
        h.tvSub2.setText(price);
        h.tvStatus.setText(status);
        h.tvNote.setText(Note);


        // Status chip background
        if ("Active".equalsIgnoreCase(status)) {
            h.tvStatus.setBackgroundResource(R.drawable.bg_active_card);
        } else if ("Finalizing".equalsIgnoreCase(status)) {
            h.tvStatus.setBackgroundResource(R.drawable.bd_finalizing_card);
        } else {
            h.tvStatus.setBackgroundResource(R.drawable.bg_end_car);
        }

        h.itemView.setOnClickListener(v -> {
            if (onItemClick != null) onItemClick.onClick(a);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub1, tvSub2, tvStatus, tvNote;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSub1  = itemView.findViewById(R.id.tvSub1);
            tvSub2  = itemView.findViewById(R.id.tvSub2);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvNote = itemView.findViewById(R.id.tvNote);
        }
    }
}
