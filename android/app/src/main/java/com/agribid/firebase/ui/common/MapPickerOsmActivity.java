package com.agribid.firebase.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.agribid.firebase.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.events.MapEventsReceiver;

public class MapPickerOsmActivity extends AppCompatActivity {

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";

    private MapView map;
    private Marker marker;
    private GeoPoint selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // OSMDroid requires a user-agent
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_map_picker_osm);

        map = findViewById(R.id.map);
        Button btnConfirm = findViewById(R.id.btnConfirmLocation);

        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(12.0);

        // Default to Colombo (change if needed)
        GeoPoint start = new GeoPoint(6.9271, 79.8612);
        map.getController().setCenter(start);

        // Tap-to-select overlay
        MapEventsReceiver receiver = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                selected = p;

                if (marker != null) map.getOverlays().remove(marker);

                marker = new Marker(map);
                marker.setPosition(p);
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                marker.setTitle("Selected");
                map.getOverlays().add(marker);

                map.invalidate();
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        };

        map.getOverlays().add(new MapEventsOverlay(receiver));

        btnConfirm.setOnClickListener(v -> {
            if (selected == null) {
                setResult(RESULT_CANCELED);
                finish();
                return;
            }

            Intent data = new Intent();
            data.putExtra(EXTRA_LAT, selected.getLatitude());
            data.putExtra(EXTRA_LNG, selected.getLongitude());
            setResult(RESULT_OK, data);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.onPause();
    }
}
