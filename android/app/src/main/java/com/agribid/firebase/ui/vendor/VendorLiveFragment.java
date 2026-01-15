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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VendorLiveFragment extends Fragment {

    private final Repo repo = new Repo();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private VendorAuctionAdapter auctionAdapter;
    private RecyclerView rvLiveAuctions;
    private View emptyLive;

    private final List<Auction> all = new ArrayList<>();
    private final List<Auction> filtered = new ArrayList<>();

    private EditText etSearch;

    private ListenerRegistration auctionsReg;

    private Double userLat = null;
    private Double userLng = null;

    public VendorLiveFragment() { super(R.layout.fragment_vendor_live); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        rvLiveAuctions = view.findViewById(R.id.rvLiveAuctions);
        rvLiveAuctions.setLayoutManager(new LinearLayoutManager(getContext()));
        emptyLive = view.findViewById(R.id.emptyLive);

        auctionAdapter = new VendorAuctionAdapter(item -> {
            Intent i = new Intent(requireActivity(), AuctionDetailVendorActivity.class);
            i.putExtra("auctionId", item.auctionId);
            startActivity(i);
        });
        rvLiveAuctions.setAdapter(auctionAdapter);

        etSearch = view.findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        loadVendorLocationThenListen();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (auctionsReg != null) {
            auctionsReg.remove();
            auctionsReg = null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // refresh filter when you come back
        if (etSearch != null) applyFilter(etSearch.getText().toString());
    }

    private void loadVendorLocationThenListen() {
        if (repo.auth().getCurrentUser() == null) {
            showEmptyLive(true);
            return;
        }

        String uid = repo.auth().getCurrentUser().getUid();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(userDoc -> {
                    if (!userDoc.exists()) {
                        Ui.toast(getActivity(), "User profile not found");
                        showEmptyLive(true);
                        return;
                    }

                    userLat = userDoc.getDouble("lat");
                    userLng = userDoc.getDouble("lng");

                    if (userLat == null || userLng == null) {
                        Ui.toast(getActivity(), "Please set your location in profile");
                        showEmptyLive(true);
                        return;
                    }

                    attachAuctionsRealtimeListener();
                })
                .addOnFailureListener(e -> Ui.toast(getActivity(), "Load user failed: " + e.getMessage()));
    }

    private void attachAuctionsRealtimeListener() {
        if (userLat == null || userLng == null) return;

        // remove old listener if exists
        if (auctionsReg != null) {
            auctionsReg.remove();
            auctionsReg = null;
        }

        long now = System.currentTimeMillis();

        auctionsReg = db.collection("auctions")
                .whereEqualTo("status", "Active")
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Ui.toast(getActivity(), "Load auctions failed: " + e.getMessage());
                        showEmptyLive(true);
                        return;
                    }

                    all.clear();

                    if (snap != null) {
                        for (DocumentSnapshot d : snap.getDocuments()) {
                            Auction a = d.toObject(Auction.class);
                            if (a == null) continue;

                            a.auctionId = d.getId();

                            Long end = d.getLong("endTime");
                            long endMs = end == null ? 0L : end;

                            // expired -> mark finalizing and skip
                            if (endMs > 0 && endMs <= now) {
                                db.collection("auctions")
                                        .document(d.getId())
                                        .update("status", "Finalizing");
                                continue;
                            }

                            Double aLat = d.getDouble("farmerLat");
                            Double aLng = d.getDouble("farmerLng");
                            if (aLat == null || aLng == null) continue;

                            double km = distanceKm(userLat, userLng, aLat, aLng);
                            if (km > 25.0) continue;

                            a.endTime = endMs;
                            all.add(a);
                        }
                    }

                    applyFilter(getCurrentSearchText());
                });
    }

    private String getCurrentSearchText() {
        return etSearch == null ? "" : etSearch.getText().toString();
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
    }

    private void showEmptyLive(boolean empty) {
        if (emptyLive != null) emptyLive.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (rvLiveAuctions != null) rvLiveAuctions.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
