package com.example.medbay.activities;

import android.Manifest;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.CircularBounds;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.model.PlaceTypes;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.android.libraries.places.api.net.SearchNearbyRequest;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pharmacies Near You screen.
 * Shows the user's location on Google Maps and searches for nearby pharmacies
 * using the Google Places SDK for Android (Places API New).
 */
public class PharmaciesActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "PharmaciesActivity";
    private static final String MAPS_API_KEY_METADATA = "com.google.android.geo.API_KEY";
    private static final int REQUEST_LOCATION_PERMISSION = 3001;
    private static final double SEARCH_RADIUS_METERS = 3000.0;
    private static final int MAX_RESULTS = 20;

    private GoogleMap googleMap;
    private boolean mapReady = false;
    private PlacesClient placesClient;
    private FusedLocationProviderClient fusedLocationClient;

    private MaterialButton btnNearMe;
    private TextView tvPharmacyStatus;
    private RecyclerView rvPharmacies;
    private BottomNavigationView bottomNavigation;
    private PharmacyAdapter adapter;

    private final List<Place> pharmacyList = new ArrayList<>();
    private final Map<String, Marker> markersById = new HashMap<>();
    private LatLng currentLatLng;
    private boolean locationRequestInFlight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_pharmacies);

        NavigationHelper.applySystemBarInsets(findViewById(R.id.pharmaciesRoot));

        initViews();
        setupRecyclerView();
        NavigationHelper.setupBottomNavigation(this, bottomNavigation, R.id.nav_pharmacies);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        initPlaces();

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        if (placesClient == null) {
            // Error status was already set by initPlaces().
            return;
        }

        if (hasLocationPermission()) {
            locateUserAndSearch();
        } else {
            requestLocationPermission();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_pharmacies);
        }
    }

    private void initViews() {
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
    }

    private void setupRecyclerView() {
        rvPharmacies.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PharmacyAdapter();
        rvPharmacies.setAdapter(adapter);
        rvPharmacies.setVisibility(View.GONE);
    }

    // ---------------------------------------------------------------------
    // API key + Places initialization
    // ---------------------------------------------------------------------

    /**
     * Reads the build-time injected API key from the merged manifest.
     * The key itself lives only in local.properties.
     */
    private String readMapsApiKey() {
        try {
            ApplicationInfo appInfo = getPackageManager().getApplicationInfo(
                    getPackageName(), PackageManager.GET_META_DATA);
            if (appInfo.metaData != null) {
                Object value = appInfo.metaData.get(MAPS_API_KEY_METADATA);
                if (value != null) {
                    return String.valueOf(value).trim();
                }
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Unable to read app metadata", e);
        }
        return "";
    }

    private void initPlaces() {
        String apiKey = readMapsApiKey();
        if (apiKey.isEmpty() || apiKey.contains("${")) {
            placesClient = null;
            setStatus(getString(R.string.pharmacies_status_missing_key));
            return;
        }

        try {
            if (!Places.isInitialized()) {
                Places.initializeWithNewPlacesApiEnabled(getApplicationContext(), apiKey);
            }
            placesClient = Places.createClient(this);
        } catch (Exception e) {
            Log.e(TAG, "Places SDK initialization failed", e);
            placesClient = null;
            setStatus(getString(R.string.pharmacies_status_missing_key));
        }
    }

    // ---------------------------------------------------------------------
    // Location
    // ---------------------------------------------------------------------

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
        LocationManager locationManager =
                (LocationManager) getSystemService(LOCATION_SERVICE);
        return locationManager != null
                && (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }

    private void locateUserAndSearch() {
        if (placesClient == null) {
            setStatus(getString(R.string.pharmacies_status_missing_key));
            return;
        }
        if (!hasLocationPermission()) {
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

        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(priority, cancellationTokenSource.getToken())
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        onLocationResolved(location);
                    } else {
                        fallbackToLastLocation();
                    }
                })
                .addOnFailureListener(this, e -> {
                    Log.w(TAG, "Current location request failed, trying last location", e);
                    fallbackToLastLocation();
                });
    }

    private void fallbackToLastLocation() {
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> onLocationResolved(location))
                .addOnFailureListener(this, e -> onLocationResolved(null));
    }

    private void onLocationResolved(Location location) {
        locationRequestInFlight = false;
        btnNearMe.setEnabled(true);

        if (location == null) {
            setStatus(getString(R.string.pharmacies_status_location_unavailable));
            return;
        }

        currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
        pharmacyList.clear();
        adapter.notifyDataSetChanged();
        rvPharmacies.setVisibility(View.GONE);
        renderMap();
        searchNearbyPharmacies(currentLatLng);
    }

    // ---------------------------------------------------------------------
    // Nearby pharmacies search
    // ---------------------------------------------------------------------

    private void searchNearbyPharmacies(LatLng center) {
        if (placesClient == null) {
            setStatus(getString(R.string.pharmacies_status_missing_key));
            btnNearMe.setEnabled(true);
            return;
        }

        setStatus(getString(R.string.pharmacies_status_searching));

        SearchNearbyRequest request = SearchNearbyRequest.builder(
                        CircularBounds.newInstance(center, SEARCH_RADIUS_METERS),
                        Arrays.asList(
                                Place.Field.ID,
                                Place.Field.DISPLAY_NAME,
                                Place.Field.LOCATION,
                                Place.Field.FORMATTED_ADDRESS,
                                Place.Field.SHORT_FORMATTED_ADDRESS))
                .setIncludedTypes(Arrays.asList(PlaceTypes.PHARMACY, PlaceTypes.DRUGSTORE))
                .setMaxResultCount(MAX_RESULTS)
                .setRankPreference(SearchNearbyRequest.RankPreference.DISTANCE)
                .build();

        placesClient.searchNearby(request)
                .addOnSuccessListener(this, response -> {
                    btnNearMe.setEnabled(true);
                    pharmacyList.clear();
                    if (response.getPlaces() != null) {
                        pharmacyList.addAll(response.getPlaces());
                    }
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
                })
                .addOnFailureListener(this, e -> {
                    btnNearMe.setEnabled(true);
                    Log.e(TAG, "Nearby pharmacy search failed", e);
                    setStatus(getString(R.string.pharmacies_status_search_failed));
                });
    }

    // ---------------------------------------------------------------------
    // Map rendering
    // ---------------------------------------------------------------------

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        mapReady = true;

        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setMapToolbarEnabled(true);

        if (currentLatLng != null) {
            renderMap();
        }
    }

    private void renderMap() {
        if (!mapReady || googleMap == null || currentLatLng == null) {
            return;
        }

        googleMap.clear();
        markersById.clear();

        googleMap.addMarker(new MarkerOptions()
                .position(currentLatLng)
                .title(getString(R.string.pharmacies_your_location))
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

        LatLngBounds.Builder boundsBuilder = LatLngBounds.builder();
        boundsBuilder.include(currentLatLng);

        for (Place place : pharmacyList) {
            LatLng location = place.getLocation();
            if (location == null) {
                continue;
            }
            String name = place.getDisplayName() != null && !place.getDisplayName().trim().isEmpty()
                    ? place.getDisplayName()
                    : getString(R.string.pharmacies_unknown);
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(location)
                    .title(name)
                    .snippet(getPlaceAddress(place)));
            if (marker != null && place.getId() != null) {
                markersById.put(place.getId(), marker);
            }
            boundsBuilder.include(location);
        }

        // Reserve space for the floating results panel so markers stay visible above it.
        googleMap.setPadding(0, dp(16), 0, pharmacyList.isEmpty() ? dp(120) : dp(250));

        if (pharmacyList.isEmpty()) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 14f));
        } else {
            try {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(
                        boundsBuilder.build(), dp(32)));
            } catch (Exception e) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 13f));
            }
        }
    }

    private void focusOnPlace(Place place) {
        if (!mapReady || googleMap == null || place.getLocation() == null) {
            return;
        }
        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(place.getLocation(), 16f));
        if (place.getId() != null) {
            Marker marker = markersById.get(place.getId());
            if (marker != null) {
                marker.showInfoWindow();
            }
        }
    }

    // ---------------------------------------------------------------------
    // Helpers + adapter
    // ---------------------------------------------------------------------

    private String getPlaceAddress(Place place) {
        if (place.getFormattedAddress() != null && !place.getFormattedAddress().trim().isEmpty()) {
            return place.getFormattedAddress();
        }
        if (place.getShortFormattedAddress() != null
                && !place.getShortFormattedAddress().trim().isEmpty()) {
            return place.getShortFormattedAddress();
        }
        return getString(R.string.pharmacies_no_address);
    }

    private String formatDistance(LatLng from, LatLng to) {
        if (from == null || to == null) {
            return "";
        }
        float[] results = new float[1];
        Location.distanceBetween(
                from.latitude, from.longitude,
                to.latitude, to.longitude,
                results);
        float meters = results[0];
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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
            Place place = pharmacyList.get(position);
            String name = place.getDisplayName() != null && !place.getDisplayName().trim().isEmpty()
                    ? place.getDisplayName()
                    : getString(R.string.pharmacies_unknown);
            holder.tvName.setText(name);
            holder.tvAddress.setText(getPlaceAddress(place));
            holder.tvDistance.setText(formatDistance(currentLatLng, place.getLocation()));
            holder.itemView.setOnClickListener(v -> focusOnPlace(place));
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
