package com.agribid.firebase.data;

import androidx.annotation.Nullable;

import com.agribid.firebase.model.UserProfile;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

public class Repo {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public FirebaseAuth auth() { return auth; }

    public DocumentReference meProfileRef() {
        return db.collection("users").document(auth.getCurrentUser().getUid());
    }

    public Task<UserProfile> getMyProfile() {
        return meProfileRef().get().continueWith(t -> t.getResult().toObject(UserProfile.class));
    }

    public Task<Void> createProfile(UserProfile p) {
        return db.collection("users").document(p.uid).set(p);
    }

    public CollectionReference auctions() { return db.collection("auctions"); }
    public CollectionReference bids() { return db.collection("bids"); }

    public Query farmerAuctions(String farmerUid) {
        return auctions().whereEqualTo("farmerId", farmerUid).orderBy("endTime", Query.Direction.ASCENDING);
    }

    public Query activeAuctions() {
        return auctions().whereEqualTo("status", "ACTIVE").orderBy("endTime", Query.Direction.ASCENDING);
    }

    public Task<String> createAuction(String productName, double qty, String unit, double basePrice, Timestamp endTime, @Nullable String category) {
        Map<String, Object> a = new HashMap<>();
        a.put("farmerId", auth.getCurrentUser().getUid());
        a.put("productName", productName);
        a.put("category", category);
        a.put("quantity", qty);
        a.put("unit", unit);
        a.put("basePrice", basePrice);
        a.put("endTime", endTime);
        a.put("status", "ACTIVE");
        a.put("winningBidId", null);

        DocumentReference ref = auctions().document();
        return ref.set(a).continueWith(t -> ref.getId());
    }

    public Task<String> placeBid(String auctionId, double price) {
        Map<String, Object> b = new HashMap<>();
        b.put("auctionId", auctionId);
        b.put("vendorId", auth.getCurrentUser().getUid());
        b.put("bidPrice", price);
        b.put("createdAt", Timestamp.now());
        b.put("status", "ACTIVE");

        DocumentReference ref = bids().document();
        return ref.set(b).continueWith(t -> ref.getId());
    }

    public Task<Void> finishAuction(String auctionId, String winningBidId) {
        DocumentReference aRef = auctions().document(auctionId);
        DocumentReference winBidRef = bids().document(winningBidId);

        Map<String, Object> aUpd = new HashMap<>();
        aUpd.put("status", "FINISHED");
        aUpd.put("winningBidId", winningBidId);

        Map<String, Object> bUpd = new HashMap<>();
        bUpd.put("status", "WON");

        return Tasks.whenAll(
                aRef.update(aUpd),
                winBidRef.update(bUpd)
        );
    }
}
