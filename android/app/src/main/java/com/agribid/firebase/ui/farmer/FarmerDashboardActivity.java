package com.agribid.firebase.ui.farmer;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.util.Ui;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class FarmerDashboardActivity extends AppCompatActivity {

    private final Repo repo = new Repo();
    private CatalogueAdapter adapter;

    private TextView tvName;
    private TextView statHighestTitle;
    private TextView statHighestValue;
    private TextView statLowestTitle;
    private TextView statLowestValue;
    private TextView statAvgTitle;
    private TextView statAvgValue;
    private TextView statPerItemTitle;
    private TextView statPerItemValue;

    private TextView tvTotals;
    private TextView tvActiveBids;
    private View emptyState;
    private RecyclerView rv;

    private List<Auction> allAuctions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_farmer_dashboard);

        tvName = findViewById(R.id.tvName);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        tvSubtitle.setText("Agri Auction Place");

        bindStatViews();

        tvTotals = findViewById(R.id.tvTotals);
        tvActiveBids = findViewById(R.id.tvActiveBids);
        emptyState = findViewById(R.id.emptyState);

        rv = findViewById(R.id.rvCatalogue);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CatalogueAdapter(a -> Ui.toast(this, "Open: " + (a.id == null ? "" : a.id)));
        rv.setAdapter(adapter);

        ImageButton addBtn = findViewById(R.id.addBtn);
        addBtn.setOnClickListener(v -> {
            Timestamp end = new Timestamp(System.currentTimeMillis() / 1000 + 3600, 0);
            repo.createAuction("Carrot", 10, "kg", 50, end, "Vegetables")
                    .addOnSuccessListener(id -> {
                        Ui.toast(this, "Created: " + id);
                        load();
                    })
                    .addOnFailureListener(e -> Ui.toast(this, "Create failed: " + e.getMessage()));
        });

        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(Ui.simpleWatcher(s -> applyFilter(s)));

        load();
    }

    private void bindStatViews() {
        View statHighest = findViewById(R.id.statHighest);
        statHighestTitle = statHighest.findViewById(R.id.statTitle);
        statHighestValue = statHighest.findViewById(R.id.statValue);
        statHighestTitle.setText("Highest Bid");

        View statLowest = findViewById(R.id.statLowest);
        statLowestTitle = statLowest.findViewById(R.id.statTitle);
        statLowestValue = statLowest.findViewById(R.id.statValue);
        statLowestTitle.setText("Lowest Bid");

        View statAvg = findViewById(R.id.statAvg);
        statAvgTitle = statAvg.findViewById(R.id.statTitle);
        statAvgValue = statAvg.findViewById(R.id.statValue);
        statAvgTitle.setText("Avg Bids");

        View statPerItem = findViewById(R.id.statPerItem);
        statPerItemTitle = statPerItem.findViewById(R.id.statTitle);
        statPerItemValue = statPerItem.findViewById(R.id.statValue);
        statPerItemTitle.setText("Per Item");
    }

    private void load() {
        String uid = repo.auth().getCurrentUser().getUid();
        repo.farmerAuctions(uid).get()
                .addOnSuccessListener(qs -> {
                    allAuctions.clear();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Auction a = d.toObject(Auction.class);
                        if (a == null) continue;
                        a.id = d.getId();
                        allAuctions.add(a);
                    }
                    applyFilter(null);
                    updateHeader(uid);
                    updateStats(allAuctions);
                })
                .addOnFailureListener(e -> {
                    allAuctions.clear();
                    applyFilter(null);
                    Ui.toast(this, "Load failed: " + e.getMessage());
                    updateStats(allAuctions);
                });
    }

    private void updateHeader(String uid) {
        String name = "Farmer";
        if (repo.auth().getCurrentUser() != null && repo.auth().getCurrentUser().getEmail() != null) {
            name = repo.auth().getCurrentUser().getEmail();
        }
        tvName.setText(name);
    }

    private void updateStats(List<Auction> list) {
        int totalItems = list == null ? 0 : list.size();
        int totalBids = 0;
        double highest = 0;
        double lowest = 0;

        if (totalItems > 0) {
            lowest = Double.MAX_VALUE;
            for (Auction a : list) {
                totalBids += a.bidCount;
                if (a.topBid > highest) highest = a.topBid;
                if (a.topBid > 0 && a.topBid < lowest) lowest = a.topBid;
            }
            if (lowest == Double.MAX_VALUE) lowest = 0;
        }

        double avgBids = totalItems == 0 ? 0 : ((double) totalBids / (double) totalItems);

        statHighestValue.setText(String.format("%.0f LKR", highest));
        statLowestValue.setText(String.format("%.0f LKR", lowest));
        statAvgValue.setText(String.format("%.1f", avgBids));
        statPerItemValue.setText(String.valueOf(totalItems));

        tvTotals.setText(String.format("Total Items: %d", totalItems));
        tvActiveBids.setText(String.format("Active Bids: %d", totalBids));
    }

    private void applyFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        List<Auction> filtered = new ArrayList<>();
        for (Auction a : allAuctions) {
            String name = a.productName == null ? "" : a.productName.toLowerCase();
            if (query.isEmpty() || name.contains(query)) {
                filtered.add(a);
            }
        }
        adapter.setItems(filtered);

        boolean isEmpty = filtered.isEmpty();
        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rv.setVisibility(isEmpty ? View.GONE : View.VISIBLE);

        updateStats(filtered);
    }
}
