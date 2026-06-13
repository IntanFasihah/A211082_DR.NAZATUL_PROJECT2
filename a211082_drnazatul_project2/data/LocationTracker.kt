package com.example.a211082_drnazatul_project2.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class LocationTracker(private val context: Context) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun getCurrentLocation(onLocationFetched: (Double, Double) -> Unit) {
        val cancellationTokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location: Location? ->
            if (location != null) {
                // Return latitude and longitude to our app
                onLocationFetched(location.latitude, location.longitude)
            } else {
                // Default coordinates if GPS is off (e.g., Kuala Lumpur)
                onLocationFetched(3.1390, 101.6869)
            }
        }.addOnFailureListener {
            // Default coordinates on error
            onLocationFetched(3.1390, 101.6869)
        }
    }
}