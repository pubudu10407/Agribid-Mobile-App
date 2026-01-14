package com.agribid.firebase.ui.vendor;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class VendorDashboardPagerAdapter extends FragmentStateAdapter {

    public VendorDashboardPagerAdapter(@NonNull FragmentActivity fa) {
        super(fa);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 0) return new VendorLiveFragment();
        return new VendorBidsFragment();
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}
