package com.agribid.firebase.ui.vendor;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.util.Ui;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VendorLiveFragment extends Fragment {
    private final Repo repo = new Repo();

    private VendorAuctionAdapter auctionAdapter;
    private RecyclerView rvLiveAuctions;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private FirebaseAuth auth = FirebaseAuth.getInstance();
    private final List<Auction> all = new ArrayList<>();
    private final List<Auction> filtered = new ArrayList<>();
    private View emptyLive;

    public VendorLiveFragment() { super(R.layout.fragment_vendor_live); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        rvLiveAuctions = view.findViewById(R.id.rvLiveAuctions);
        rvLiveAuctions.setLayoutManager(new LinearLayoutManager(getContext()));
        emptyLive = view.findViewById(R.id.emptyLive);

        auctionAdapter = new VendorAuctionAdapter(item -> {
            Ui.toast(getActivity(), "Open Auction: " + item.auctionId);
            Intent i = new Intent(requireActivity(), AuctionDetailVendorActivity.class);
            i.putExtra("auctionId", item.auctionId); // doc id = AUC-000001
            startActivity(i);
        });

        rvLiveAuctions.setAdapter(auctionAdapter);

        // use your VendorAuctionAdapter here
        // VendorAuctionAdapter adapter = new VendorAuctionAdapter(...);
        // rv.setAdapter(adapter);

        EditText etSearch = view.findViewById(R.id.etSearch);
        // add TextWatcher -> filter Live auctions list
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                // TODO: filter both lists
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadAuctionsForVendor(view);
    }

    private void loadAuctionsForVendor(View view) {
        if (repo.auth().getCurrentUser() == null) {
            showEmptyLive(true);
            return;
        }

        String uid = repo.auth().getCurrentUser().getUid();

        // 1) Load current vendor location from users/{uid}
        db.collection("users")
                .document(uid) // ✅ best if your user doc id == uid
                .get()
                .addOnSuccessListener(userDoc -> {
                    if (!userDoc.exists()) {
                        Ui.toast(getActivity(), "User profile not found");
                        showEmptyLive(true);
                        return;
                    }

                    Double uLat = userDoc.getDouble("lat");
                    Double uLng = userDoc.getDouble("lng");

                    if (uLat == null || uLng == null) {
                        Ui.toast(getActivity(), "Please set your location in profile");
                        showEmptyLive(true);
                        return;
                    }

                    final double userLat = uLat;
                    final double userLng = uLng;

                    // 2) Now load ACTIVE auctions
                    long now = System.currentTimeMillis();

                    db.collection("auctions")
                            .whereEqualTo("status", "Active")
                            .get()
                            .addOnSuccessListener(qs -> {
                                all.clear();

                                for (DocumentSnapshot d : qs.getDocuments()) {
                                    Auction a = d.toObject(Auction.class);
                                    if (a == null) continue;

                                    a.auctionId = d.getId();

                                    Long end = d.getLong("endTime");
                                    long endMs = end == null ? 0L : end;

                                    // Expired -> mark Finalizing and skip showing it
                                    if (endMs > 0 && endMs <= now) {
                                        db.collection("auctions")
                                                .document(d.getId())
                                                .update("status", "Finalizing");
                                        continue;
                                    }

                                    // 3) Read auction coordinates (CHANGE field names if needed)
                                    Double aLat = d.getDouble("farmerLat"); // or "auctionLat"
                                    Double aLng = d.getDouble("farmerLng"); // or "auctionLng"
                                    if (aLat == null || aLng == null) {
                                        continue; // no coords -> can't distance-filter
                                    }

                                    // 4) Distance filter (15km radius)
                                    double km = distanceKm(userLat, userLng, aLat, aLng);
                                    if (km > 25.0) {
                                        continue;
                                    }

                                    a.endTime = endMs;
                                    all.add(a);
                                }

                                applyFilter(getCurrentSearchText(view));
                            })
                            .addOnFailureListener(e ->
                                    Ui.toast(getActivity(), "Load auctions failed: " + e.getMessage()));
                })
                .addOnFailureListener(e ->
                        Ui.toast(getActivity(), "Load user failed: " + e.getMessage()));
    }

    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0; // Earth radius in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }



    private String getCurrentSearchText(View view) {
        EditText et = view.findViewById(R.id.etSearch);
        return et == null ? "" : et.getText().toString();
    }

    private void applyFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.US);

        filtered.clear();
        for (Auction a : all) {
            String name = a.productName == null ? "" : a.productName.toLowerCase(Locale.US);
            String cat = a.category == null ? "" : a.category.toLowerCase(Locale.US);

            if (query.isEmpty() || name.contains(query) || cat.contains(query)) {
                filtered.add(a);
            }
        }

        auctionAdapter.setItems(filtered);

        showEmptyLive(filtered.isEmpty());
//        updateStats(filtered);
    }

    private void showEmptyLive(boolean empty) {
        emptyLive.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvLiveAuctions.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}

