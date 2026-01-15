package com.agribid.firebase.ui.vendor;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.Bid;
import com.agribid.firebase.util.Ui;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.ListenerRegistration;


import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class AuctionDetailVendorActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private String auctionId, produnctName, farmerId;
    private String vendorName;
    private Double basePrice;

    private Long auctionEndTime;
//    private View emptyState;
    private RecyclerView rvCatalogue;

    private VendorBidAdapter adapter;

    private FirebaseAuth auth = FirebaseAuth.getInstance();
    private ListenerRegistration bidsReg;

    private final List<Bid> all = new ArrayList<>();
    private final List<Bid> filtered = new ArrayList<>();


    // Example UI ids (match these with your activity_auction_detail.xml)
    private TextView tvAuctionId, tvProduct, tvQty, tvBasePrice, tvCategory, tvStatus, tvEndTime, tvLocation, tvNotes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

//        Ui.toast(this, "Pubudu");
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auction_detail_vendor);

        db = FirebaseFirestore.getInstance();

        auctionId = getIntent().getStringExtra("auctionId");
        if (auctionId == null || auctionId.trim().isEmpty()) {
            Ui.toast(this, "Missing auctionId");
            finish();
            return;
        }


        loadVendorName();


        rvCatalogue = findViewById(R.id.rvBids);
        rvCatalogue.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VendorBidAdapter(item -> {
//            Ui.toast(this, "Bid adapter created");
        });
        rvCatalogue.setAdapter(adapter);
        rvCatalogue.setNestedScrollingEnabled(false);


        bindViews();
        loadAuction();
        //loadBids(auctionId);

        Button bidPlace = findViewById(R.id.btnEdit);
        bidPlace.setOnClickListener(v -> showPlaceBidDialog());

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
        tvLocation  = findViewById(R.id.tvLocation);
//        emptyState = findViewById(R.id.emptyState);


        if (tvAuctionId == null || tvProduct == null || tvQty == null ||
                tvBasePrice == null || tvCategory == null || tvStatus == null || tvEndTime == null) {
            Ui.toast(this, "UI binding error (missing TextView)");
            finish();
            return;
        }

        tvAuctionId.setText(auctionId);

        // optional back button
        View back = findViewById(R.id.btnBack);
        if (back != null) back.setOnClickListener(v -> onBackPressed());
    }

    @SuppressLint("SetTextI18n")
    private void loadAuction() {
        Ui.toast(this, "auctionId = "+auctionId);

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
                    if (endMs == null) {
                        Ui.toast(this, "Auction end time missing");
                    }

                    auctionEndTime = endMs;
                    produnctName = product;
                    basePrice = ((base == null) ? 0 :  base);


                    tvProduct.setText(product == null ? "-" : product);
                    tvQty.setText(((qty == null) ? 0 : qty) + " " + (unit == null ? "" : unit));
                    tvBasePrice.setText("Rs " + ((base == null) ? 0 : (long)Math.floor(base)));
                    tvCategory.setText(cat == null ? "-" : cat);
                    tvStatus.setText(status == null ? "-" : status);
                    tvNotes.setText(doc.getString("notes") == null ? "-" : doc.getString("notes"));
                    tvLocation.setText(doc.getString("farmerAddress") == null ? "-" : doc.getString("farmerAddress"));




                    if (status != null && status.equalsIgnoreCase("Active")) {
                        tvStatus.setBackgroundResource(R.drawable.bg_active_card);
                    }else if(status != null && status.equalsIgnoreCase("Finalizing")) {
                        tvStatus.setBackgroundResource(R.drawable.bd_finalizing_card);
                    }else {
                        tvStatus.setBackgroundResource(R.drawable.bg_end_car);
                    }


                    if (endMs != null && endMs > 0) {
                        java.text.SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
                        tvEndTime.setText(sdf.format(new java.util.Date(endMs)));
                    } else {
                        tvEndTime.setText("-");
                    }

                    // Next step: load bids for this auction
                    loadBidsRealtime(auctionId);

                })
                .addOnFailureListener(e -> Ui.toast(this, "Load failed: " + e.getMessage()));
    }

    public void showPlaceBidDialog() {

        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_place_bid);
        dialog.setCancelable(true);

        android.view.Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        Button btnCreate = dialog.findViewById(R.id.btnCreateBid);
        EditText etBidAmount = dialog.findViewById(R.id.etbidAmount);


        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnCreate.setOnClickListener(v -> {
            String s = etBidAmount.getText().toString().trim();
            if (s.isEmpty()) {
                Ui.toast(this, "Enter bid amount");
                return;
            }

            double bidAmount;
            try {
                bidAmount = Double.parseDouble(s);
            } catch (Exception e) {
                Ui.toast(this, "Invalid bid amount");
                return;
            }

            if (!validateTheAmount(bidAmount)){
                    Ui.toast(this, "Bid amount should be greater than base price");
                    return;
                }

                db.collection("bids")
                        .orderBy("bidId", Query.Direction.DESCENDING)
                        .limit(1)
                        .get()
                .addOnSuccessListener(qs -> {
                    int nextNumber = 1;
                    if (!qs.isEmpty()) {
                        String lastId = qs.getDocuments().get(0).getString("bidId");
                        if (lastId != null && lastId.startsWith("BID-")) {
                            String numPart = lastId.replace("BID-", "");
                            try {
                                nextNumber = Integer.parseInt(numPart) + 1;
                            } catch (Exception ignored) {
                                nextNumber = 1;
                            }
                        }
                    }

                    String newBidId = String.format("BID-%06d", nextNumber);
                    long now = System.currentTimeMillis();

                    Map<String, Object> data = new HashMap<>();
                    data.put("bidId", newBidId);
                    data.put("auctionId", auctionId);
                    data.put("productName", produnctName);
                    data.put("bidAmount", bidAmount);
                    data.put("vendorId", auth.getUid());
                    data.put("vendorName", vendorName);
                    data.put("createdAt", now);

                    if (validateTheEndTime()){
                        db.collection("bids")
                                .document(newBidId)
                                .set(data)
                                .addOnSuccessListener(vv -> {
                                    Toast.makeText(this, "Created: " + newBidId, Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                    loadBidsRealtime(auctionId);
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Create failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    }

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to get last Bid: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });

        });

        dialog.show();

    }

    public boolean validateTheAmount(Double bidAmount){
        return bidAmount >= basePrice;
    }

    public boolean validateTheEndTime(){
        if (auctionEndTime == null) {
            Ui.toast(this, "Auction end time not loaded");
            return false;
        }
        long now = System.currentTimeMillis();
        return now < auctionEndTime;
    }


    public void loadBidsRealtime(String auctionId) {

        if (bidsReg != null) bidsReg.remove(); // remove old listener if any

        bidsReg = db.collection("bids")
                .whereEqualTo("auctionId", auctionId)
                .orderBy("createdAt", Query.Direction.DESCENDING) // optional but nice
                .addSnapshotListener((qs, e) -> {
                    if (e != null) {
                        Ui.toast(this, "Realtime bids failed: " + e.getMessage());
                        return;
                    }
                    if (qs == null) return;

                    all.clear();

                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Bid b = d.toObject(Bid.class);
                        if (b == null) continue;

                        b.bidId = d.getString("bidId");
                        if (b.bidId == null) b.bidId = d.getId();

                        all.add(b);
                    }

                    setBidList(); // this calls adapter.setItems(...)
                });
    }



//    private void showEmpty(boolean isEmpty) {
//        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
//        rvCatalogue.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
//    }

    private void setBidList() {

        filtered.clear();
        for (Bid b : all) {
            filtered.add(b);
        }
//        filtered.addAll(all);
         adapter.setItems(filtered);
//        Ui.toast(this, "Bids loaded: " + filtered.size());


//        tvTotals.setText("Total Items: " + filtered.size());
//        tvActiveBids.setText("Active Bids: 0");

//        showEmpty(filtered.isEmpty());
//        updateStats(filtered);
    }

    private void loadVendorName() {
        String uid = auth.getUid();
        if (uid == null) {
            Ui.toast(this, "Not logged in");
            return;
        }

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Ui.toast(this, "User profile not found");
                        return;
                    }

                    vendorName = doc.getString("fullName");  // must match Firestore field name
                    if (vendorName == null) vendorName = doc.getString("name"); // fallback

                })
                .addOnFailureListener(e ->
                        Ui.toast(this, "Failed to load vendor name: " + e.getMessage())
                );
    }


    @Override
    protected void onStop() {
        super.onStop();
        if (bidsReg != null) bidsReg.remove();
        bidsReg = null;
    }




}



