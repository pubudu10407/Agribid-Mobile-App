package com.agribid.firebase.model;

public class NotificationModel {
    public String userId;
    public String title;
    public String message;
    public String auctionId;
    public Long createdAt;
    public Boolean read;

    public String notifiId;


    public NotificationModel() {} // required for Firestore
}

