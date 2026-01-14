package com.agribid.firebase.model;

import com.google.firebase.Timestamp;

public class Bid {
    public String bidId;
    public String auctionId;
    public String vendorId;

    public String vendorName;
    public double bidAmount;
    public Long createdAt;
    public String productName;

    public Bid() {}
}
