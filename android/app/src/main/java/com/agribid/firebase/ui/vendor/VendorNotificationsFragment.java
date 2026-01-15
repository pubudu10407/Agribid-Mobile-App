package com.agribid.firebase.ui.vendor;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.model.NotificationModel;
import com.agribid.firebase.util.Ui;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class VendorNotificationsFragment extends Fragment {

    private RecyclerView rv;
    private View empty;
    private VendorNotificationAdapter adapter;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private ListenerRegistration reg;

    public VendorNotificationsFragment() {
        super(R.layout.fragment_vendor_notifications);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        rv = view.findViewById(R.id.rvNotifications);
        empty = view.findViewById(R.id.emptyNotifications);

        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new VendorNotificationAdapter();
        rv.setAdapter(adapter);
    }

    @Override
    public void onStart() {
        super.onStart();
        attachListener();
    }

    @Override
    public void onStop() {
        super.onStop();
        detachListener();
    }

    private void detachListener() {
        if (reg != null) {
            reg.remove();
            reg = null;
        }
    }

    private void attachListener() {
        String uid = auth.getUid();
        if (uid == null) {
            showEmpty(true);
            return;
        }

        // Avoid double listeners
        detachListener();

        // ✅ Real-time listener (no orderBy -> no index needed)
        reg = db.collection("notifications")
                .whereEqualTo("userId", uid)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Ui.toast(getActivity(), "Load notifications failed: " + e.getMessage());
                        showEmpty(true);
                        return;
                    }

                    List<NotificationModel> list = new ArrayList<>();
                    if (snap != null) {
                        for (DocumentSnapshot d : snap.getDocuments()) {
                            NotificationModel n = d.toObject(NotificationModel.class);
                            if (n != null) {
                                n.notifiId = d.getId();   // add this
                                list.add(n);
                            }

                        }
                    }

                    // ✅ Sort locally by createdAt desc (so no Firestore index needed)
                    Collections.sort(list, (a, b) -> {
                        long t1 = a.createdAt == null ? 0L : a.createdAt;
                        long t2 = b.createdAt == null ? 0L : b.createdAt;
                        return Long.compare(t2, t1);
                    });

                    adapter.setItems(list);
                    showEmpty(list.isEmpty());
                });
    }

    private void showEmpty(boolean isEmpty) {
        if (empty != null) empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (rv != null) rv.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }
}
