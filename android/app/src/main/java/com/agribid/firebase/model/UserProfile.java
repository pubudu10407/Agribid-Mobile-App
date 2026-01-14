package com.agribid.firebase.model;

public class UserProfile {
    public String uid;
    public String role;
    public String fullName;
    public String phone;
    public String email;
    public String address;

    public double lat;
    public double lng;


    public UserProfile() {}

//    public UserProfile(String uid, String role, String fullName, String phone, String email, String location) {
//        this.uid = uid;
//        this.role = role;
//        this.fullName = fullName;
//        this.phone = phone;
//        this.email = email;
//        this.location = location;
//    }

    public UserProfile(String uid, String role, String fullName, String phone, String email,
                       String address, double lat, double lng) {
        this.uid = uid;
        this.role = role;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.lat = lat;
        this.lng = lng;
    }

}
