package com.agribid.firebase.model;

import com.google.firebase.Timestamp;

public class Bid {
    public String id;
    public String auctionId;
    public String vendorId;
    public double bidPrice;
    public Timestamp createdAt;
    public String status;

    public Bid() {}
}
