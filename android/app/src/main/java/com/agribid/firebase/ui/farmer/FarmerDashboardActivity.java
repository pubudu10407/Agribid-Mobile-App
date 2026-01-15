package com.agribid.firebase.ui.farmer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agribid.firebase.R;
import com.agribid.firebase.data.Repo;
import com.agribid.firebase.model.Auction;
import com.agribid.firebase.util.Ui;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;


//_____________________________add for map______________________________________
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.agribid.firebase.ui.common.MapPickerOsmActivity;
import com.agribid.firebase.util.Nominatim;
//_____________________________add for map______________________________________


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FarmerDashboardActivity extends AppCompatActivity {

    private final Repo repo = new Repo();

    private TextView titleName;
    private TextView tvTotals;
    private TextView tvActiveBids;

    private View emptyState;
    private RecyclerView rvCatalogue;

    private CatalogueAdapter adapter;
    private ListenerRegistration auctionsReg;


    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private FirebaseAuth auth = FirebaseAuth.getInstance();
    private Handler expireHandler = new Handler(Looper.getMainLooper());
    private Runnable expireRunnable;
    private boolean expireRunning = false;


    //---------------------------added for map---------------------------------
    private double selectedLat = Double.NaN;
    private double selectedLng = Double.NaN;
    private String selectedAddress = "";

    private ActivityResultLauncher<Intent> osmPickerLauncher;
    private TextView dialogTvLocation;

    //---------------------------added for map---------------------------------

    private final List<Auction> all = new ArrayList<>();
    private final List<Auction> filtered = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_farmer_dashboard);

        titleName = findViewById(R.id.titleName);
        tvTotals = findViewById(R.id.tvTotals);
        tvActiveBids = findViewById(R.id.tvActiveBids);

        emptyState = findViewById(R.id.emptyState);
        rvCatalogue = findViewById(R.id.rvCatalogue);

        //---------------------------added for map---------------------------------
        osmPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                        selectedLat = result.getData().getDoubleExtra(MapPickerOsmActivity.EXTRA_LAT, Double.NaN);
                        selectedLng = result.getData().getDoubleExtra(MapPickerOsmActivity.EXTRA_LNG, Double.NaN);

                        if (dialogTvLocation != null && !Double.isNaN(selectedLat) && !Double.isNaN(selectedLng)) {
                            dialogTvLocation.setText(String.format(Locale.US,
                                    "Selected: %.6f, %.6f (loading place...)", selectedLat, selectedLng));
                        }

                        // Reverse geocode (optional, but useful)
                        Nominatim.reverse(selectedLat, selectedLng, new Nominatim.Callback() {
                            @Override
                            public void onResult(String address) {
                                selectedAddress = address;
                                runOnUiThread(() -> {
                                    if (dialogTvLocation != null) {
                                        dialogTvLocation.setText(address);
                                    }
                                });
                            }

                            @Override
                            public void onError(String msg) {
                                selectedAddress = "";
                                runOnUiThread(() -> {
                                    if (dialogTvLocation != null) {
                                        dialogTvLocation.setText(String.format(Locale.US,
                                                "Selected: %.6f, %.6f", selectedLat, selectedLng));
                                    }
                                });
                            }
                        });
                    }
                }
        );
        //---------------------------added for map---------------------------------


        rvCatalogue.setLayoutManager(new LinearLayoutManager(this));
//        adapter = new CatalogueAdapter(item -> Ui.toast(this, "Open: " + (item.auctionId == null ? "" : item.auctionId)));
        adapter = new CatalogueAdapter(item -> {
            Intent i = new Intent(FarmerDashboardActivity.this, AuctionDetailActivity.class);
            i.putExtra("auctionId", item.auctionId); // doc id = AUC-000001
            startActivity(i);
        });
        rvCatalogue.setAdapter(adapter);

        ImageButton addBtn = findViewById(R.id.addBtn);
//        addBtn.setOnClickListener(v -> createSampleAuction());

        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        if (auth.getCurrentUser() != null) {
            String uid = auth.getCurrentUser().getUid();

            db.collection("users")
                    .document(uid) // ✅ user doc id is uid
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("fullName");
                            if (name == null || name.trim().isEmpty()) name = doc.getString("name");
                            titleName.setText(name == null ? "Farmer" : name);
                        } else {
                            titleName.setText("Farmer");
                        }
                    })
                    .addOnFailureListener(e -> {
                        titleName.setText("Farmer");
                        Ui.toast(this, "User load failed: " + e.getMessage());
                    });

        } else {
            titleName.setText("Farmer");
        }


        attachAuctionsListener();
    }

    private void createSampleAuction() {
        if (repo.auth().getCurrentUser() == null) {
            Ui.toast(this, "Please login first");
            return;
        }

        Timestamp end = new Timestamp(System.currentTimeMillis() / 1000 + 3600, 0);
        repo.createAuction("Tomatoes", 100, "kg", 250, end, "Vegetables")
                .addOnSuccessListener(id -> {
                    Ui.toast(this, "Created: " + id);
                    attachAuctionsListener();
                })
                .addOnFailureListener(e -> Ui.toast(this, "Create failed: " + e.getMessage()));
    }

    private void attachAuctionsListener() {
        if (repo.auth().getCurrentUser() == null) {
            showEmpty(true);
            tvTotals.setText("Total Items: 0");
            tvActiveBids.setText("Active Bids: 0");
            adapter.setItems(new ArrayList<>());
            return;
        }

        String uid = repo.auth().getCurrentUser().getUid();
        long now = System.currentTimeMillis();

        // remove old listener if exists (avoid duplicates)
        if (auctionsReg != null) {
            auctionsReg.remove();
            auctionsReg = null;
        }

        auctionsReg = db.collection("auctions")
                .whereEqualTo("farmerId", uid)
                .whereIn("status", java.util.Arrays.asList("Active", "Finalizing"))
                .addSnapshotListener(( qs,  e) -> {
                    if (e != null) {
                        Ui.toast(this, "Live load failed: " + e.getMessage());
                        return;
                    }

                    all.clear();

                    if (qs != null) {
                        for (DocumentSnapshot d : qs.getDocuments()) {
                            Auction a = d.toObject(Auction.class);
                            if (a == null) continue;

                            a.auctionId = d.getId();

                            Long end = d.getLong("endTime");
                            long endMs = end == null ? 0L : end;

                            // OPTIONAL: if expired, update status to Finalizing (careful: this causes write)
                            if (endMs > 0 && endMs <= now) {
                                db.collection("auctions")
                                        .document(d.getId())
                                        .update("status", "Finalizing");
                            }

                            a.endTime = endMs;
                            all.add(a);
                        }
                    }

                    applyFilter(getCurrentSearchText());
                });
    }



    private String getCurrentSearchText() {
        EditText et = findViewById(R.id.etSearch);
        return et == null ? "" : et.getText().toString();
    }

    private void applyFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.US);

        filtered.clear();
        for (Auction a : all) {
            String name = a.productName == null ? "" : a.productName.toLowerCase(Locale.US);
            String cat = a.category == null ? "" : a.category.toLowerCase(Locale.US);

            if (query.isEmpty() || name.contains(query) || cat.contains(query)) {
                filtered.add(a);
            }
        }

        adapter.setItems(filtered);

        tvTotals.setText("Total Items: " + filtered.size());
        tvActiveBids.setText("Active Bids: 0");

        showEmpty(filtered.isEmpty());
        updateStats(filtered);
    }

    private void showEmpty(boolean isEmpty) {
        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvCatalogue.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void updateStats(List<Auction> list) {
        View statHighest = findViewById(R.id.statHighest);
        View statLowest = findViewById(R.id.statLowest);
        View statAvg = findViewById(R.id.statAvg);
        View statPerItem = findViewById(R.id.statPerItem);

        if (statHighest == null || statLowest == null || statAvg == null || statPerItem == null) return;

        TextView hTitle = statHighest.findViewById(R.id.statTitle);
        TextView hValue = statHighest.findViewById(R.id.statValue);
        TextView lTitle = statLowest.findViewById(R.id.statTitle);
        TextView lValue = statLowest.findViewById(R.id.statValue);
        TextView aTitle = statAvg.findViewById(R.id.statTitle);
        TextView aValue = statAvg.findViewById(R.id.statValue);
        TextView pTitle = statPerItem.findViewById(R.id.statTitle);
        TextView pValue = statPerItem.findViewById(R.id.statValue);

        hTitle.setText("Highest");
        lTitle.setText("Lowest");
        aTitle.setText("Average");
        pTitle.setText("Items");

        if (list.isEmpty()) {
            hValue.setText("-");
            lValue.setText("-");
            aValue.setText("-");
            pValue.setText("0");
            return;
        }

        double max = list.get(0).basePrice;
        double min = list.get(0).basePrice;
        double sum = 0;

        for (Auction x : list) {
            max = Math.max(max, x.basePrice);
            min = Math.min(min, x.basePrice);
            sum += x.basePrice;
        }

        double avg = sum / list.size();

        hValue.setText("Rs " + (long) max);
        lValue.setText("Rs " + (long) min);
        aValue.setText("Rs " + (long) avg);
        pValue.setText(String.valueOf(list.size()));
    }

    public void addAuction(View view) {
        showCreateAuctionDialog();
    }

    private void showCreateAuctionDialog() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_create_auction);
        dialog.setCancelable(true);

        android.view.Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        EditText etProductName = dialog.findViewById(R.id.etProductName);
        EditText etQuantity = dialog.findViewById(R.id.etQuantity);
//        EditText etUnit = dialog.findViewById(R.id.etUnit);
        AutoCompleteTextView ddUnit = dialog.findViewById(R.id.ddUnit);
        AutoCompleteTextView ddCategory = dialog.findViewById(R.id.ddCategory);

        // Unit dropdown
        String[] units = {"Kg", "Ton", "Boxes"};
        ArrayAdapter<String> unitAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, units);
        ddUnit.setAdapter(unitAdapter);
        ddUnit.setText("Kg", false); // default

// Category dropdown
        String[] categories = {
                "Vegetables",
                "Fruits",
                "Spices",
                "Grains",
                "Pulses",
                "Herbs",
                "Seeds",
                "Other"
        };

        ArrayAdapter<String> catAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, categories);
        ddCategory.setAdapter(catAdapter);


        EditText etMinPrice = dialog.findViewById(R.id.etMinPrice);
//        EditText etCategory = dialog.findViewById(R.id.etCategory);
        EditText etNotes = dialog.findViewById(R.id.etNotes);
        TextView tvEndTime = dialog.findViewById(R.id.tvEndTime);

        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        Button btnCreate = dialog.findViewById(R.id.btnCreate);

        //---------------------------added for map---------------------------------
        TextView tvLocation = dialog.findViewById(R.id.tvLocation);
        dialogTvLocation = tvLocation;

        // reset per dialog open
        selectedLat = Double.NaN;
        selectedLng = Double.NaN;
        selectedAddress = "";

        tvLocation.setOnClickListener(v -> {
            Intent i = new Intent(FarmerDashboardActivity.this, MapPickerOsmActivity.class);
            osmPickerLauncher.launch(i);
        });

        //---------------------------added for map---------------------------------


        final long[] endMillis = {0};

        tvEndTime.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();

            new android.app.DatePickerDialog(this, (view, year, month, day) -> {
                new android.app.TimePickerDialog(this, (tp, hour, minute) -> {
                    java.util.Calendar picked = java.util.Calendar.getInstance();
                    picked.set(year, month, day, hour, minute, 0);
                    endMillis[0] = picked.getTimeInMillis();
                    tvEndTime.setText("End time: " + android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", picked));
                }, c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE), true).show();
            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnCreate.setOnClickListener(v -> {
            String name = etProductName.getText().toString().trim();
            String qtyStr = etQuantity.getText().toString().trim();
//            String unit = etUnit.getText().toString().trim();
            String unit = ddUnit.getText().toString().trim();
            String minPriceStr = etMinPrice.getText().toString().trim();
//            String cat = etCategory.getText().toString().trim();
            String cat = ddCategory.getText().toString().trim();
            String notes = etNotes.getText().toString().trim();

            if (name.isEmpty()) { toast("Enter product name"); return; }
            if (qtyStr.isEmpty()) { toast("Enter quantity"); return; }
            if (unit.isEmpty()) unit = "kg";
            if (minPriceStr.isEmpty()) { toast("Enter expected min price"); return; }
            if (endMillis[0] == 0) { toast("Select end time"); return; }

            double qty;
            double minPrice;
            try {
                qty = Double.parseDouble(qtyStr);
                minPrice = Double.parseDouble(minPriceStr);
            } catch (Exception e) {
                toast("Invalid number");
                return;
            }

            String finalUnit = unit;
            db.collection("auctions")
                    .orderBy("auctionId", Query.Direction.DESCENDING)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(qs -> {

                        int nextNumber = 1;

                        if (!qs.isEmpty()) {
                            String lastId = qs.getDocuments().get(0).getString("auctionId");
                            if (lastId != null && lastId.startsWith("AUC-")) {
                                String numPart = lastId.replace("AUC-", "");
                                try {
                                    nextNumber = Integer.parseInt(numPart) + 1;
                                } catch (Exception ignored) {
                                    nextNumber = 1;
                                }
                            }
                        }

                        String newAuctionId = String.format("AUC-%06d", nextNumber);

                        Map<String, Object> data = new HashMap<>();
                        data.put("auctionId", newAuctionId);
                        data.put("productName", name);
                        data.put("quantity", qty);
                        data.put("unit", finalUnit);
                        data.put("basePrice", minPrice);
                        data.put("category", cat);
                        data.put("notes", notes);
                        data.put("status", "Active");
                        data.put("endTime", endMillis[0]);
                        data.put("farmerId", auth.getUid());
                        data.put("createdAt", FieldValue.serverTimestamp());
                        data.put("farmerLat", selectedLat);
                        data.put("farmerLng", selectedLng);
                        data.put("farmerAddress", selectedAddress); // optional but nice


                        if (Double.isNaN(selectedLat) || Double.isNaN(selectedLng)) {
                            toast("Select location");
                            return;
                        }


                        db.collection("auctions")
                                .document(newAuctionId)
                                .set(data)
                                .addOnSuccessListener(vv -> {
                                    Toast.makeText(this, "Created: " + newAuctionId, Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                    attachAuctionsListener();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Create failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });

                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to get last auction: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });


        dialog.show();
    }

    private void toast(String m) {
        android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        attachAuctionsListener(); // ✅ realtime updates start here
        startExpiryWatcher();    // ✅ time-based checking
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (auctionsReg != null) {
            auctionsReg.remove(); // ✅ stop listening when page not visible
            auctionsReg = null;
        }

        stopExpiryWatcher();       // ✅ stop timer
        if (auctionsReg != null) {
            auctionsReg.remove();
            auctionsReg = null;
        }
    }

    private void startExpiryWatcher() {
        if (expireRunning) return;
        expireRunning = true;

        expireRunnable = new Runnable() {
            @Override
            public void run() {
                checkAndFinalizeExpiredAuctions();
                // run again every 30 seconds (you can change to 60_000 for 1 minute)
                expireHandler.postDelayed(this, 5_000);
            }
        };

        expireHandler.post(expireRunnable);
    }

    private void stopExpiryWatcher() {
        expireRunning = false;
        if (expireRunnable != null) expireHandler.removeCallbacks(expireRunnable);
        expireRunnable = null;
    }

    private void checkAndFinalizeExpiredAuctions() {
        if (auth.getCurrentUser() == null) return;

        long now = System.currentTimeMillis();

        // batch updates reduce writes & speed up
        com.google.firebase.firestore.WriteBatch batch = db.batch();
        boolean hasUpdates = false;

        for (Auction a : all) {
            if (a == null) continue;

            String status = a.status;
            long endMs = a.endTime;

            if ("Active".equalsIgnoreCase(status) && endMs > 0 && endMs <= now) {
                batch.update(db.collection("auctions").document(a.auctionId), "status", "Finalizing");
                hasUpdates = true;
            }
        }

        if (hasUpdates) {
            batch.commit()
                    .addOnFailureListener(e -> Ui.toast(this, "Finalize failed: " + e.getMessage()));
        }
    }




}
