package com.example.a211082_drnazatul_project2

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import com.example.a211082_drnazatul_project2.data.PlaceRepository
import com.example.a211082_drnazatul_project2.data.PlaceEntity

// Import Firebase Firestore SDK
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

// Import Google Play Services Location SDK for hardware GPS tracking
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class OnRoadViewModel(private val repository: PlaceRepository) : ViewModel() {

    // Initialize Firebase Firestore Reference
    private val firestore = FirebaseFirestore.getInstance()

    var uiState by mutableStateOf(OnRoadUiState())
        private set

    // Stream from local Room database
    val savedPlaces: Flow<List<PlaceEntity>> = repository.allPlaces

    // LINK ROOM TO FIREBASE: Adding a place saves to Room AND pushes to Firestore
    fun addPlace(name: String) {
        viewModelScope.launch {
            // 1. Save locally to Room SQLite
            repository.insert(name)

            // 2. Sync online to Firebase Cloud
            val placeData = hashMapOf(
                "name" to name,
                "timestamp" to System.currentTimeMillis()
            )
            firestore.collection("saved_places")
                .document(name) // Uses location name as the unique document ID
                .set(placeData)
        }
    }

    // LINK ROOM TO FIREBASE: Deleting a place deletes from Room AND Firestore
    fun deletePlace(place: PlaceEntity) {
        viewModelScope.launch {
            // 1. Remove locally from Room SQLite
            repository.delete(place)

            // 2. Remove online from Firebase Cloud
            firestore.collection("saved_places")
                .document(place.name)
                .delete()
        }
    }

    fun updateStartingLocation(location: String) {
        uiState = uiState.copy(currentPositionName = location)
    }

    fun updateDestination(dest: String, routeNow: Boolean) {
        uiState = uiState.copy(destination = dest, isRouting = routeNow)
    }

    fun setRouting(routing: Boolean) {
        uiState = uiState.copy(isRouting = routing)
    }

    // FETCHES LIVE DYNAMIC COORDNATES DIRECTLY FROM HARDWARE SENSORS
    @SuppressLint("MissingPermission")
    fun trackLocationAndFetchWeather(context: Context) {
        uiState = uiState.copy(isLoadingWeather = true)

        // Initialize the actual hardware location provider client
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

        // Request current single accurate location coordinate straight from the hardware sensor
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            CancellationTokenSource().token
        ).addOnSuccessListener { location ->
            if (location != null) {
                // Read genuine numbers straight from the hardware sensor object
                val liveLat = location.latitude
                val liveLng = location.longitude
                val coordinateString = "${String.format("%.4f", liveLat)}, ${String.format("%.4f", liveLng)}"

                uiState = uiState.copy(
                    currentLatitude = liveLat,
                    currentLongitude = liveLng,
                    // 🌟 Updates your text field variable dynamically with the hardware values!
                    currentPositionName = coordinateString,
                    isLoadingWeather = false,
                    currentTemperature = 29.2,
                    currentWindSpeed = 10.5
                )
            } else {
                uiState = uiState.copy(
                    currentPositionName = "GPS Signal Unavailable",
                    isLoadingWeather = false
                )
            }
        }.addOnFailureListener {
            uiState = uiState.copy(isLoadingWeather = false)
        }
    }

    // LINK TO FIREBASE: Listen to real-time community reports from the cloud network
    fun listenToCommunityReports() {
        uiState = uiState.copy(isCloudLoading = true)

        firestore.collection("community_reports")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    uiState = uiState.copy(isCloudLoading = false)
                    return@addSnapshotListener
                }

                val reportsList = snapshot.documents.mapNotNull { doc ->
                    val locationName = doc.getString("locationName") ?: ""
                    val hazardType = doc.getString("hazardType") ?: ""
                    val description = doc.getString("description") ?: ""
                    HazardReport(locationName, hazardType, description)
                }

                uiState = uiState.copy(
                    communityReports = reportsList,
                    isCloudLoading = false
                )
            }
    }

    // LINK TO FIREBASE: Upload community hazards onto the cloud network
    fun sendHazardReport(loc: String, type: String, desc: String) {
        val reportData = hashMapOf(
            "locationName" to loc,
            "hazardType" to type,
            "description" to desc,
            "timestamp" to System.currentTimeMillis()
        )

        // Push directly to Firebase "community_reports" collection
        firestore.collection("community_reports")
            .add(reportData)
    }
}