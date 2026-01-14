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
import com.agribid.firebase.model.Bid;
import com.agribid.firebase.util.Ui;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VendorBidsFragment extends Fragment {

    private final Repo repo = new Repo();

    private VendorBidAdapter bidAdapter;
    private RecyclerView rvMyBids; // you can rename later
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    private final List<Bid> all = new ArrayList<>();
    private final List<Bid> filtered = new ArrayList<>();
    private View emptyBids;

    public VendorBidsFragment() { super(R.layout.fragment_vendor_bids); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        rvMyBids = view.findViewById(R.id.rvMyBids);
        rvMyBids.setLayoutManager(new LinearLayoutManager(getContext()));
        emptyBids = view.findViewById(R.id.emptyBids);

        bidAdapter = new VendorBidAdapter(bid -> {
            // optional: open auction detail for this bid
            // Intent i = new Intent(requireActivity(), AuctionDetailVendorActivity.class);
            // i.putExtra("auctionId", bid.auctionId);
            // startActivity(i);
        });

        rvMyBids.setAdapter(bidAdapter);

        EditText etSearch = view.findViewById(R.id.etSearchBids);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadMyBids(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMyBids(getView());
    }

    private void loadMyBids(View view) {
        if (repo.auth().getCurrentUser() == null) {
            showEmpty(true);
            return;
        }

        String uid = repo.auth().getCurrentUser().getUid();

        db.collection("bids")
                .whereEqualTo("vendorId", uid)
                .get()
                .addOnSuccessListener(bidSnap -> {
                    all.clear();

                    if (bidSnap.isEmpty()) {
                        applyFilter(getCurrentSearchText(view));
                        return;
                    }

                    // 2) For each bid, check its auction status
                    final int total = bidSnap.size();
                    final int[] done = {0};

                    for (DocumentSnapshot bDoc : bidSnap.getDocuments()) {
                        Bid b = bDoc.toObject(Bid.class);
                        if (b == null) {
                            done[0]++;
                            if (done[0] == total) applyFilter(getCurrentSearchText(view));
                            continue;
                        }

                        // Ensure ids exist
                        if (b.bidId == null) b.bidId = bDoc.getString("bidId");
                        if (b.bidId == null) b.bidId = bDoc.getId();

                        String aucId = b.auctionId;
                        if (aucId == null || aucId.trim().isEmpty()) {
                            done[0]++;
                            if (done[0] == total) applyFilter(getCurrentSearchText(view));
                            continue;
                        }

                        db.collection("auctions")
                                .document(aucId)
                                .get()
                                .addOnSuccessListener(aDoc -> {
                                    // include bid only if auction exists and is Active/Finalizing
                                    String status = aDoc.getString("status");
                                    if ("Active".equalsIgnoreCase(status) || "Finalizing".equalsIgnoreCase(status)) {
                                        all.add(b);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    // ignore this bid if auction can't be loaded
                                })
                                .addOnCompleteListener(t -> {
                                    done[0]++;
                                    if (done[0] == total) {
                                        applyFilter(getCurrentSearchText(view));
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Ui.toast(getActivity(), "Load bids failed: " + e.getMessage());
                    showEmpty(true);
                });
    }

    private String getCurrentSearchText(View view) {
        EditText et = view.findViewById(R.id.etSearch);
        return et == null ? "" : et.getText().toString();
    }

    private void applyFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.US);

        filtered.clear();
        for (Bid b : all) {
            String name = b.productName == null ? "" : b.productName.toLowerCase(Locale.US);
            String auc  = b.auctionId == null ? "" : b.auctionId.toLowerCase(Locale.US);

            if (query.isEmpty() || name.contains(query) || auc.contains(query)) {
                filtered.add(b);
            }
        }

        bidAdapter.setItems(filtered);
        showEmpty(filtered.isEmpty());
    }

    private void showEmpty(boolean empty) {
        emptyBids.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvMyBids.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}

