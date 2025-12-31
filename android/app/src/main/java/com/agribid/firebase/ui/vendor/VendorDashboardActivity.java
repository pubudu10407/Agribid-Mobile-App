package com.agribid.firebase.ui.vendor;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.ui.CardAdapter;
import com.agribid.firebase.util.Ui;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class VendorDashboardActivity extends AppCompatActivity {

    private final Repo repo = new Repo();
    private final List<String> auctionIds = new ArrayList<>();
    private CardAdapter adapter;
    private TextView txtStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
//        setContentView(R.layout.activity_farmer_dashboard);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Vendor Dashboard");

        txtStatus = findViewById(R.id.txtStatus);
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new CardAdapter(pos -> Ui.toast(this, "Selected: " + auctionIds.get(pos)));
        recycler.setAdapter(adapter);

        Button btn = findViewById(R.id.btnPrimary);
        btn.setText("Place Sample Bid on First");
        btn.setOnClickListener(v -> {
            if (auctionIds.isEmpty()) {
                Ui.toast(this, "No active auctions");
                return;
            }
            repo.placeBid(auctionIds.get(0), 300)
                    .addOnSuccessListener(id -> Ui.toast(this, "Bid placed: " + id))
                    .addOnFailureListener(e -> Ui.toast(this, "Bid failed: " + e.getMessage()));
        });

        load();
    }

    private void load() {
        txtStatus.setText("Loading active auctions...");
        repo.activeAuctions().get()
                .addOnSuccessListener(qs -> {
                    auctionIds.clear();
                    List<String> titles = new ArrayList<>();
                    List<String> subs = new ArrayList<>();

                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Auction a = d.toObject(Auction.class);
                        if (a == null) continue;
                        auctionIds.add(d.getId());
                        titles.add(a.productName + " • Base Rs " + a.basePrice);
                        subs.add(a.quantity + " " + (a.unit == null ? "" : a.unit) + " • ACTIVE");
                    }

                    adapter.setItems(titles, subs);
                    txtStatus.setText(auctionIds.isEmpty() ? "No active auctions." : "Loaded " + auctionIds.size() + " auctions.");
                })
                .addOnFailureListener(e -> txtStatus.setText("Load failed: " + e.getMessage()));
    }
}
