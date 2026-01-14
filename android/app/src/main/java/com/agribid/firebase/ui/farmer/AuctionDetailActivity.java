package com.agribid.firebase.ui.farmer;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.Bid;
import com.agribid.firebase.ui.vendor.VendorBidAdapter;
import com.agribid.firebase.util.Ui;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AuctionDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String auctionId;

    private TextView tvAuctionId, tvProduct, tvQty, tvBasePrice, tvCategory, tvStatus, tvEndTime, tvNotes;

    private RecyclerView rvBids;
    private View emptyBids;
    private VendorBidAdapter bidAdapter;

    private final List<Bid> allBids = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auction_detail);

        db = FirebaseFirestore.getInstance();

        auctionId = getIntent().getStringExtra("auctionId");
        if (auctionId == null || auctionId.trim().isEmpty()) {
            Ui.toast(this, "Missing auctionId");
            finish();
            return;
        }

        bindViews();
        setupBidsList();

        loadAuction();
        loadBids(auctionId);
    }

    private void bindViews() {
        tvAuctionId = findViewById(R.id.tvAuctionId);
        tvProduct   = findViewById(R.id.tvProductName);
        tvQty       = findViewById(R.id.tvQuantity);
        tvBasePrice = findViewById(R.id.tvBasePrice);
        tvCategory  = findViewById(R.id.tvCategory);
        tvStatus    = findViewById(R.id.tvStatusChip);
        tvEndTime   = findViewById(R.id.tvEndTime);
        tvNotes     = findViewById(R.id.tvNotes);

        rvBids = findViewById(R.id.rvBids);
        emptyBids = findViewById(R.id.emptyBids);

        if (tvAuctionId == null || tvProduct == null || tvQty == null ||
                tvBasePrice == null || tvCategory == null || tvStatus == null ||
                tvEndTime == null || rvBids == null || emptyBids == null) {
            Ui.toast(this, "UI binding error (missing view)");
            finish();
            return;
        }

        tvAuctionId.setText(auctionId);

        View back = findViewById(R.id.btnBack);
        if (back != null) back.setOnClickListener(v -> onBackPressed());
    }

    private void setupBidsList() {
        rvBids.setLayoutManager(new LinearLayoutManager(this));
        bidAdapter = new VendorBidAdapter(bid -> {
            // Farmer click optional: show bidder details / highlight etc.
        });
        rvBids.setAdapter(bidAdapter);
        rvBids.setNestedScrollingEnabled(false); // important when inside NestedScrollView
    }

    @SuppressLint("SetTextI18n")
    private void loadAuction() {
        db.collection("auctions")
                .document(auctionId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Ui.toast(this, "Auction not found");
                        finish();
                        return;
                    }

                    String product = doc.getString("productName");
                    Double qty = doc.getDouble("quantity");
                    String unit = doc.getString("unit");
                    Double base = doc.getDouble("basePrice");
                    String cat = doc.getString("category");
                    String status = doc.getString("status");
                    Long endMs = doc.getLong("endTime");

                    tvProduct.setText(product == null ? "-" : product);
                    tvQty.setText(((qty == null) ? 0 : qty) + " " + (unit == null ? "" : unit));
                    tvBasePrice.setText("Rs " + ((base == null) ? 0 : (long) Math.floor(base)));
                    tvCategory.setText(cat == null ? "-" : cat);
                    tvStatus.setText(status == null ? "-" : status);

                    if (status != null && status.equalsIgnoreCase("Active")) {
                        tvStatus.setBackgroundResource(R.drawable.bg_active_card);
                    } else if (status != null && status.equalsIgnoreCase("Finalizing")) {
                        tvStatus.setBackgroundResource(R.drawable.bd_finalizing_card);
                    } else {
                        tvStatus.setBackgroundResource(R.drawable.bg_end_car);
                    }

                    if (endMs != null && endMs > 0) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
                        tvEndTime.setText(sdf.format(new java.util.Date(endMs)));
                    } else {
                        tvEndTime.setText("-");
                    }

                    if (tvNotes != null) {
                        String notes = doc.getString("notes");
                        tvNotes.setText(notes == null ? "-" : notes);
                    }
                })
                .addOnFailureListener(e -> Ui.toast(this, "Load failed: " + e.getMessage()));
    }

    private void loadBids(String auctionId) {
        db.collection("bids")
                .whereEqualTo("auctionId", auctionId)
                .get()
                .addOnSuccessListener(qs -> {
                    allBids.clear();

                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Bid b = d.toObject(Bid.class);
                        if (b == null) continue;

                        b.bidId = d.getString("bidId");
                        if (b.bidId == null) b.bidId = d.getId();

                        allBids.add(b);
                    }

                    bidAdapter.setItems(allBids);
                    showEmptyBids(allBids.isEmpty());
                })
                .addOnFailureListener(e -> Ui.toast(this, "Load bids failed: " + e.getMessage()));
    }

    private void showEmptyBids(boolean empty) {
        emptyBids.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvBids.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
