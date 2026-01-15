package com.agribid.firebase.ui.vendor;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.util.Ui;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class VendorDashboardActivity extends AppCompatActivity {

    private final Repo repo = new Repo();

    private TextView titleName;

    private RecyclerView rvLiveAuctions, rvMyBids;
    private View emptyLive, emptyBids;

    private VendorAuctionAdapter auctionAdapter;
    private VendorBidAdapter bidAdapter;

    private final List<Auction> all = new ArrayList<>();
    private final List<Auction> filtered = new ArrayList<>();

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private FirebaseAuth auth = FirebaseAuth.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vendor_dashboard);

        TabLayout tabLayout = findViewById(R.id.tabLayout);
        ViewPager2 viewPager = findViewById(R.id.viewPager);

        VendorDashboardPagerAdapter pagerAdapter = new VendorDashboardPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        new com.google.android.material.tabs.TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(position == 0 ? "Live Auctions" : position == 1 ?"My Bids" : "Notifications")
        ).attach();


        titleName = findViewById(R.id.titleName);


        if (repo.auth().getCurrentUser() != null) {
            String email = repo.auth().getCurrentUser().getEmail();
            db.collection("users")
                    .whereEqualTo("email", email)
                    .get()
                    .addOnSuccessListener(qs -> {
                        if (!qs.isEmpty()) {
                            String name = qs.getDocuments().get(0).getString("fullName");
                            titleName.setText(name == null ? "Vendor" : name);

                        }
                    })
                    .addOnFailureListener(e -> Ui.toast(this, "Load failed: " + e.getMessage()));
        } else {
            titleName.setText("Vendor");
        }
    }


    private void showEmptyBids(boolean empty) {
        emptyBids.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvMyBids.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
