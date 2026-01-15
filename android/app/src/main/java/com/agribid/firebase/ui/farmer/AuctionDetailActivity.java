package com.agribid.firebase.ui.farmer;

import android.annotation.SuppressLint;
import android.content.Intent;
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
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;


import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AuctionDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String auctionId, productNmae;

    private TextView tvAuctionId, tvProduct, tvQty, tvBasePrice, tvCategory, tvStatus, tvEndTime, tvNotes;

    private RecyclerView rvBids;
    private View emptyBids;
    private VendorBidAdapter bidAdapter;
    private ListenerRegistration auctionReg;
    private ListenerRegistration bidsReg;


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
        findViewById(R.id.btnDelete).setOnClickListener(v -> deleteAuction());
//        findViewById(R.id.btnFinalize).setOnClickListener(v -> finalizeAuction());
//        findViewById(R.id.btnEnd).setOnClickListener(v -> endAuctionNow());

        listenAuctionRealtime();
        listenBidsRealtime();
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
    private void listenAuctionRealtime() {

        if (auctionReg != null) auctionReg.remove();

        auctionReg = db.collection("auctions")
                .document(auctionId)
                .addSnapshotListener((doc, e) -> {
                    if (e != null) {
                        Ui.toast(this, "Auction realtime failed: " + e.getMessage());
                        return;
                    }

                    if (doc == null || !doc.exists()) {
                        Ui.toast(this, "Auction not available");
                        // auction deleted -> go dashboard
                        Intent i = new Intent(this, FarmerDashboardActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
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

                    productNmae = product;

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

                    String notes = doc.getString("notes");
                    tvNotes.setText(notes == null ? "-" : notes);
                });
    }


    private void listenBidsRealtime() {

        if (bidsReg != null) bidsReg.remove();

        bidsReg = db.collection("bids")
                .whereEqualTo("auctionId", auctionId)
                .orderBy("createdAt", Query.Direction.DESCENDING) // newest first
                .addSnapshotListener((qs, e) -> {
                    if (e != null) {
                        Ui.toast(this, "Bids realtime failed: " + e.getMessage());
                        return;
                    }

                    allBids.clear();

                    if (qs != null) {
                        for (DocumentSnapshot d : qs.getDocuments()) {
                            Bid b = d.toObject(Bid.class);
                            if (b == null) continue;

                            b.bidId = d.getString("bidId");
                            if (b.bidId == null) b.bidId = d.getId();

                            allBids.add(b);
                        }
                    }

                    bidAdapter.setItems(allBids);
                    showEmptyBids(allBids.isEmpty());
                });
    }


    private void showEmptyBids(boolean empty) {
        emptyBids.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvBids.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void deleteAuction() {
        Ui.confirm(
                this,
                "Delete Auction",
                "This will permanently remove the auction and all bids. Continue?",
                () -> {
                    FirebaseFirestore db = FirebaseFirestore.getInstance();

                    db.collection("bids")
                            .whereEqualTo("auctionId", auctionId)
                            .get()
                            .addOnSuccessListener(qs -> {

                                com.google.firebase.firestore.WriteBatch batch = db.batch();

                                long now = System.currentTimeMillis();

                                for (DocumentSnapshot d : qs.getDocuments()) {
                                    String vendorId = d.getString("vendorId");

                                    if (vendorId != null) {

                                        // ✅ create unique notificationId (Firestore auto ID)
                                        String notificationId = db.collection("notifications")
                                                .document()
                                                .getId();

                                        Map<String, Object> n = new HashMap<>();
                                        n.put("notificationId", notificationId);   // ✅ store it in document
                                        n.put("userId", vendorId);
                                        n.put("title", "Auction deleted");
                                        n.put("message", "An auction " + auctionId + " with Product name " + productNmae +
                                                " you bid on is no longer available.");
                                        n.put("auctionId", auctionId);
                                        n.put("createdAt", now);
                                        n.put("read", false);

                                        batch.set(db.collection("notifications").document(notificationId), n);
                                    }

                                    // delete bid
                                    batch.delete(d.getReference());
                                }

                                // delete auction doc
                                batch.delete(db.collection("auctions").document(auctionId));

                                batch.commit()
                                        .addOnSuccessListener(v -> {
                                            Ui.toast(this, "Auction deleted");

                                            Intent i = new Intent(this, FarmerDashboardActivity.class);
                                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                            startActivity(i);
                                            finish();
                                        })
                                        .addOnFailureListener(e ->
                                                Ui.toast(this, "Delete failed: " + e.getMessage())
                                        );

                            })
                            .addOnFailureListener(e ->
                                    Ui.toast(this, "Load bids failed: " + e.getMessage())
                            );
                }
        );
    }



}
