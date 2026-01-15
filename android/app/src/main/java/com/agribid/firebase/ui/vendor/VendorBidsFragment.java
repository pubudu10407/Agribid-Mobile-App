package com.agribid.firebase.ui.vendor;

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
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class VendorBidsFragment extends Fragment {

    private final Repo repo = new Repo();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private VendorBidAdapter bidAdapter;
    private RecyclerView rvMyBids;
    private View emptyBids;
    private EditText etSearch;

    private final List<Bid> all = new ArrayList<>();
    private final List<Bid> filtered = new ArrayList<>();

    private ListenerRegistration bidsReg; // ✅ realtime listener

    public VendorBidsFragment() { super(R.layout.fragment_vendor_bids); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        rvMyBids = view.findViewById(R.id.rvMyBids);
        emptyBids = view.findViewById(R.id.emptyBids);
        etSearch = view.findViewById(R.id.etSearchBids);

        rvMyBids.setLayoutManager(new LinearLayoutManager(getContext()));
        bidAdapter = new VendorBidAdapter(bid -> {
            // optional: open auction detail for this bid
        });
        rvMyBids.setAdapter(bidAdapter);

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
        attachRealtimeListener();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (bidsReg != null) bidsReg.remove();
        bidsReg = null;
    }

    private void attachRealtimeListener() {
        if (repo.auth().getCurrentUser() == null) {
            showEmpty(true);
            return;
        }

        String uid = repo.auth().getCurrentUser().getUid();

        // Remove old listener if any
        if (bidsReg != null) bidsReg.remove();

        bidsReg = db.collection("bids")
                .whereEqualTo("vendorId", uid)
                .addSnapshotListener((bidSnap, e) -> {
                    if (e != null) {
                        Ui.toast(getActivity(), "Realtime bids failed: " + e.getMessage());
                        showEmpty(true);
                        return;
                    }
                    if (bidSnap == null) {
                        showEmpty(true);
                        return;
                    }

                    // 1) Convert bids
                    List<Bid> rawBids = new ArrayList<>();
                    Set<String> auctionIds = new HashSet<>();

                    for (DocumentSnapshot bDoc : bidSnap.getDocuments()) {
                        Bid b = bDoc.toObject(Bid.class);
                        if (b == null) continue;

                        if (b.bidId == null) b.bidId = bDoc.getString("bidId");
                        if (b.bidId == null) b.bidId = bDoc.getId();

                        if (b.auctionId != null && !b.auctionId.trim().isEmpty()) {
                            rawBids.add(b);
                            auctionIds.add(b.auctionId);
                        }
                    }

                    if (rawBids.isEmpty()) {
                        all.clear();
                        applyFilter(getCurrentSearchText());
                        return;
                    }

                    // 2) Load auction statuses in chunks (whereIn max 10)
                    filterByAuctionStatus(rawBids, new ArrayList<>(auctionIds));
                });
    }

    private void filterByAuctionStatus(List<Bid> rawBids, List<String> auctionIds) {

        // We will build a set of "allowed" auction ids
        Set<String> allowedAuctionIds = new HashSet<>();

        // Chunk auctionIds into 10s
        List<List<String>> chunks = chunkList(auctionIds, 10);

        final int totalChunks = chunks.size();
        final int[] done = {0};

        for (List<String> chunk : chunks) {
            db.collection("auctions")
                    .whereIn("__name__", chunk)
                    .get()
                    .addOnSuccessListener(qs -> {
                        for (DocumentSnapshot aDoc : qs.getDocuments()) {
                            String status = aDoc.getString("status");
                            if ("Active".equalsIgnoreCase(status) || "Finalizing".equalsIgnoreCase(status)) {
                                allowedAuctionIds.add(aDoc.getId());
                            }
                        }
                    })
                    .addOnCompleteListener(t -> {
                        done[0]++;

                        // when all chunks done -> filter bids
                        if (done[0] == totalChunks) {
                            all.clear();
                            for (Bid b : rawBids) {
                                if (b.auctionId != null && allowedAuctionIds.contains(b.auctionId)) {
                                    all.add(b);
                                }
                            }
                            applyFilter(getCurrentSearchText());
                        }
                    });
        }
    }

    private List<List<String>> chunkList(List<String> list, int chunkSize) {
        List<List<String>> chunks = new ArrayList<>();
        if (list == null) return chunks;

        for (int i = 0; i < list.size(); i += chunkSize) {
            int end = Math.min(i + chunkSize, list.size());
            chunks.add(list.subList(i, end));
        }
        return chunks;
    }

    private String getCurrentSearchText() {
        return etSearch == null ? "" : etSearch.getText().toString();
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
        if (emptyBids != null) emptyBids.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (rvMyBids != null) rvMyBids.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
