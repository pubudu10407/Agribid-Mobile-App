package com.agribid.firebase.model;

import com.google.firebase.Timestamp;

public class Auction {
    public String auctionId;
    public String farmerId;
    public String productName;
    public String category;
    public double quantity;
    public String unit;
    public double basePrice;
    public Long endTime;   // ✅ match Firestore number
    public String status;
    public String winningBidId;
    public String notes;

    public Auction() {}
}

