package com.agribid.firebase.model;

import com.google.firebase.Timestamp;

public class Auction {

    public int bidCount = 0;
    public double topBid = 0;

    public String id;
    public String farmerId;
    public String productName;
    public String category;
    public double quantity;
    public String unit;
    public double basePrice;
    public Timestamp endTime;
    public String status;
    public String winningBidId;

    public Auction() {}
}
