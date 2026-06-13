package com.example.a211082_drnazatul_project2

data class OnRoadUiState(
    val isRouting: Boolean = false,
    val currentPositionName: String = "My Current Location",
    val destination: String = "",
    val currentLatitude: Double = 2.9936,
    val currentLongitude: Double = 101.7821,
    val isLoadingWeather: Boolean = false,
    val currentTemperature: Double = 28.5,
    val currentWindSpeed: Double = 12.0,
    val isCloudLoading: Boolean = false,
    val communityReports: List<HazardReport> = emptyList()
)

data class HazardReport(
    val locationName: String,
    val hazardType: String,
    val description: String
)