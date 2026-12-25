package com.example.medbay.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.osmdroid.tileprovider.tilesource.XYTileSource;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medbay.R;
import com.example.medbay.utils.NavigationHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.content.Intent;
import android.net.Uri;

public class PharmaciesActivity extends AppCompatActivity {

    private static final String TAG = "PharmaciesActivity";
    private static final int REQUEST_LOCATION_PERMISSION = 3001;
    private static final double SEARCH_RADIUS_METERS = 3000.0;

    private MapView mapView;
    private FusedLocationProviderClient fusedLocationClient;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private MaterialButton btnNearMe;
    private TextView tvPharmacyStatus;
    private RecyclerView rvPharmacies;
    private BottomNavigationView bottomNavigation;
    private PharmacyAdapter adapter;

    private final List<PharmacyItem> pharmacyList = new ArrayList<>();
    private final Map<String, Marker> markersById = new HashMap<>();
    private GeoPoint currentGeoPoint;
    private boolean locationRequestInFlight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Required by osmdroid before setContentView
        Configuration.getInstance().load(
                getApplicationContext(),
                getSharedPreferences("OSMPrefs", MODE_PRIVATE)
        );

        Configuration.getInstance().setUserAgentValue("MedBayApp/1.0 (contact: medbay-student-project@example.org)");

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_pharmacies);

        NavigationHelper.applySystemBarInsets(findViewById(R.id.pharmaciesRoot));

        initViews();
        setupMap();
        setupRecyclerView();
        NavigationHelper.setupBottomNavigation(this, bottomNavigation, R.id.nav_pharmacies);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        if (hasLocationPermission()) {
            locateUserAndSearch();
        } else {
            requestLocationPermission();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_pharmacies);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void initViews() {
        mapView = findViewById(R.id.mapView);
        btnNearMe = findViewById(R.id.btnNearMe);
        tvPharmacyStatus = findViewById(R.id.tvPharmacyStatus);
        rvPharmacies = findViewById(R.id.rvPharmacies);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        btnNearMe.setOnClickListener(v -> {
            if (!hasLocationPermission()) {
                requestLocationPermission();
            } else {
                locateUserAndSearch();
            }
        });

        MaterialButton btnOpenGoogleMaps = findViewById(R.id.btnOpenGoogleMaps);
        if (btnOpenGoogleMaps != null) {
            btnOpenGoogleMaps.setOnClickListener(v -> openInGoogleMaps());
        }
    }

    private void setupMap() {
        XYTileSource cyclOsm = new XYTileSource(
                "CyclOSM",
                0, 19, 256, ".png",
                new String[]{
                        "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/"
                }
        );

        mapView.setTileSource(cyclOsm);
        mapView.setMultiTouchControls(true);
        mapView.setMinZoomLevel(5.0);
        mapView.setMaxZoomLevel(19.0);
        mapView.getController().setZoom(14.5);

    }

    private void openInGoogleMaps() {
        String uriString;
        if (currentGeoPoint != null) {
            uriString = "geo:" + currentGeoPoint.getLatitude() + "," + currentGeoPoint.getLongitude() + "?q=pharmacy";
        } else {
            uriString = "geo:0,0?q=pharmacy";
        }

        Uri gmmIntentUri = Uri.parse(uriString);
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            // Fallback if Google Maps app isn't installed (opens in browser or another map app)
            Intent browserIntent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/pharmacy/"));
            startActivity(browserIntent);
        }
    }

    private void setupRecyclerView() {
        rvPharmacies.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PharmacyAdapter();
        rvPharmacies.setAdapter(adapter);
        rvPharmacies.setVisibility(View.GONE);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                REQUEST_LOCATION_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (hasLocationPermission()) {
                locateUserAndSearch();
            } else {
                setStatus(getString(R.string.pharmacies_status_permission_denied));
            }
        }
    }

    private boolean isLocationEnabled() {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        return locationManager != null
                && (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }

    private void locateUserAndSearch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestLocationPermission();
            return;
        }
        if (locationRequestInFlight) {
            return;
        }
        if (!isLocationEnabled()) {
            setStatus(getString(R.string.pharmacies_status_location_off));
            return;
        }

        locationRequestInFlight = true;
        btnNearMe.setEnabled(false);
        setStatus(getString(R.string.pharmacies_status_locating));

        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        int priority = fineGranted
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        try {
            CancellationTokenSource cts = new CancellationTokenSource();
            fusedLocationClient.getCurrentLocation(priority, cts.getToken())
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            onLocationResolved(location);
                        } else {
                            fallbackToLastLocation();
                        }
                    })
                    .addOnFailureListener(this, e -> fallbackToLastLocation());
        } catch (SecurityException e) {
            Log.e(TAG, "Location permission error", e);
            locationRequestInFlight = false;
            btnNearMe.setEnabled(true);
            setStatus(getString(R.string.pharmacies_status_permission_denied));
        }
    }

    private void fallbackToLastLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            onLocationResolved(null);
            return;
        }
        try {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, this::onLocationResolved)
                    .addOnFailureListener(this, e -> onLocationResolved(null));
        } catch (SecurityException e) {
            onLocationResolved(null);
        }
    }

    private void onLocationResolved(Location location) {
        locationRequestInFlight = false;
        btnNearMe.setEnabled(true);

        if (location == null) {
            setStatus(getString(R.string.pharmacies_status_location_unavailable));
            return;
        }

        currentGeoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        pharmacyList.clear();
        adapter.notifyDataSetChanged();
        rvPharmacies.setVisibility(View.GONE);
        renderMap();
        searchNearbyPharmacies(currentGeoPoint);
    }

    // Nearby pharmacies search via Overpass API (OpenStreetMap)

    private void searchNearbyPharmacies(GeoPoint center) {
        setStatus(getString(R.string.pharmacies_status_searching));

        executor.execute(() -> {
            List<PharmacyItem> results = new ArrayList<>();
            HttpURLConnection conn = null;
            try {
                String query = "[out:json][timeout:15];node[\"amenity\"=\"pharmacy\"](around:"
                        + (int) SEARCH_RADIUS_METERS + ","
                        + center.getLatitude() + ","
                        + center.getLongitude() + ");out;";
                String urlStr = "https://overpass-api.de/api/interpreter?data="
                        + URLEncoder.encode(query, "UTF-8");

                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", getPackageName());
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject root = new JSONObject(sb.toString());
                JSONArray elements = root.optJSONArray("elements");
                if (elements != null) {
                    for (int i = 0; i < elements.length(); i++) {
                        JSONObject el = elements.getJSONObject(i);
                        double lat = el.optDouble("lat", Double.NaN);
                        double lon = el.optDouble("lon", Double.NaN);
                        if (Double.isNaN(lat) || Double.isNaN(lon)) continue;

                        String id = String.valueOf(el.optLong("id", i));
                        JSONObject tags = el.optJSONObject("tags");
                        String name = getString(R.string.pharmacies_unknown);
                        String address = getString(R.string.pharmacies_no_address);

                        if (tags != null) {
                            String n = tags.optString("name", "");
                            if (n.isEmpty()) n = tags.optString("name:en", "");
                            if (!n.isEmpty()) name = n;

                            String street = tags.optString("addr:street", "");
                            String house = tags.optString("addr:housenumber", "");
                            String city = tags.optString("addr:city", "");
                            String fullAddr = (house + " " + street + (city.isEmpty() ? "" : ", " + city)).trim();
                            if (!fullAddr.isEmpty()) address = fullAddr;
                        }

                        GeoPoint point = new GeoPoint(lat, lon);
                        float[] dist = new float[1];
                        Location.distanceBetween(center.getLatitude(), center.getLongitude(), lat, lon, dist);
                        results.add(new PharmacyItem(id, name, address, point, dist[0]));
                    }
                }

                // Sort closest first
                Collections.sort(results, Comparator.comparingDouble(p -> p.distanceMeters));

                mainHandler.post(() -> {
                    btnNearMe.setEnabled(true);
                    pharmacyList.clear();
                    pharmacyList.addAll(results);
                    adapter.notifyDataSetChanged();

                    if (pharmacyList.isEmpty()) {
                        rvPharmacies.setVisibility(View.GONE);
                        setStatus(getString(R.string.pharmacies_status_empty));
                    } else {
                        rvPharmacies.setVisibility(View.VISIBLE);
                        setStatus(getString(R.string.pharmacies_status_results,
                                pharmacyList.size(),
                                (int) (SEARCH_RADIUS_METERS / 1000)));
                    }
                    renderMap();
                });

            } catch (Exception e) {
                Log.e(TAG, "Overpass API search failed", e);
                mainHandler.post(() -> {
                    btnNearMe.setEnabled(true);
                    setStatus(getString(R.string.pharmacies_status_search_failed));
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    // Map rendering

    private void renderMap() {
        if (mapView == null || currentGeoPoint == null) {
            return;
        }

        mapView.getOverlays().clear();
        markersById.clear();

        // User location marker
        Marker userMarker = new Marker(mapView);
        userMarker.setPosition(currentGeoPoint);
        userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        userMarker.setTitle(getString(R.string.pharmacies_your_location));
        mapView.getOverlays().add(userMarker);

        // Pharmacy markers
        for (PharmacyItem item : pharmacyList) {
            Marker marker = new Marker(mapView);
            marker.setPosition(item.location);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle(item.name);
            marker.setSnippet(item.address);
            mapView.getOverlays().add(marker);
            markersById.put(item.id, marker);
        }

        mapView.getController().animateTo(currentGeoPoint);
        mapView.getController().setZoom(14.5);
        mapView.invalidate();
    }

    private void focusOnPlace(PharmacyItem item) {
        if (mapView == null || item.location == null) {
            return;
        }
        mapView.getController().animateTo(item.location);
        mapView.getController().setZoom(17.0);
        Marker marker = markersById.get(item.id);
        if (marker != null) {
            marker.showInfoWindow();
        }
        mapView.invalidate();
    }

    // Helpers + model + adapter

    private String formatDistance(float meters) {
        if (meters < 1000f) {
            return getString(R.string.pharmacies_distance_meters, Math.round(meters));
        }
        return getString(R.string.pharmacies_distance_km, meters / 1000f);
    }

    private void setStatus(String message) {
        if (tvPharmacyStatus != null) {
            tvPharmacyStatus.setText(message);
        }
    }

    private static class PharmacyItem {
        final String id;
        final String name;
        final String address;
        final GeoPoint location;
        final float distanceMeters;

        PharmacyItem(String id, String name, String address, GeoPoint location, float distanceMeters) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.location = location;
            this.distanceMeters = distanceMeters;
        }
    }

    private class PharmacyAdapter extends RecyclerView.Adapter<PharmacyViewHolder> {

        @NonNull
        @Override
        public PharmacyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_pharmacy, parent, false);
            return new PharmacyViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PharmacyViewHolder holder, int position) {
            PharmacyItem item = pharmacyList.get(position);
            holder.tvName.setText(item.name);
            holder.tvAddress.setText(item.address);
            holder.tvDistance.setText(formatDistance(item.distanceMeters));
            holder.itemView.setOnClickListener(v -> focusOnPlace(item));
        }

        @Override
        public int getItemCount() {
            return pharmacyList.size();
        }
    }

    private static class PharmacyViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvAddress;
        final TextView tvDistance;

        PharmacyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvPharmacyName);
            tvAddress = itemView.findViewById(R.id.tvPharmacyAddress);
            tvDistance = itemView.findViewById(R.id.tvPharmacyDistance);
        }
    }
}