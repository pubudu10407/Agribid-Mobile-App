package com.agribid.firebase.ui.farmer;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.agribid.firebase.R;
import com.agribid.firebase.util.Ui;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class AuctionDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private String auctionId;

    // Example UI ids (match these with your activity_auction_detail.xml)
    private TextView tvAuctionId, tvProduct, tvQty, tvBasePrice, tvCategory, tvStatus, tvEndTime;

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
        loadAuction();
    }

    private void bindViews() {
        tvAuctionId = findViewById(R.id.tvAuctionId);
        tvProduct   = findViewById(R.id.tvProductName);
        tvQty       = findViewById(R.id.tvQuantity);
        tvBasePrice = findViewById(R.id.tvBasePrice);
        tvCategory  = findViewById(R.id.tvCategory);
        tvStatus    = findViewById(R.id.tvStatusChip);
        tvEndTime   = findViewById(R.id.tvEndTime);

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

                    tvProduct.setText(product == null ? "-" : product);
                    tvQty.setText(((qty == null) ? 0 : qty) + " " + (unit == null ? "" : unit));
                    tvBasePrice.setText("Rs " + ((base == null) ? 0 : (long)Math.floor(base)));
                    tvCategory.setText(cat == null ? "-" : cat);
                    tvStatus.setText(status == null ? "-" : status);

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
                    // loadBids();

                })
                .addOnFailureListener(e -> Ui.toast(this, "Load failed: " + e.getMessage()));
    }
}

