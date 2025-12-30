package com.agribid.firebase.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;

import java.util.ArrayList;
import java.util.List;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.VH> {

    public interface OnClick {
        void onClick(int position);
    }

    private final List<String> titles = new ArrayList<>();
    private final List<String> subs = new ArrayList<>();
    private final OnClick onClick;

    public CardAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void setItems(List<String> t, List<String> s) {
        titles.clear();
        subs.clear();
        if (t != null) titles.addAll(t);
        if (s != null) subs.addAll(s);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        h.txtTitle.setText(titles.get(position));
        h.txtSub.setText(subs.get(position));
        h.itemView.setOnClickListener(v -> onClick.onClick(position));
    }

    @Override
    public int getItemCount() {
        return titles.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView txtTitle, txtSub;
        VH(@NonNull View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtSub = itemView.findViewById(R.id.txtSub);
        }
    }
}
