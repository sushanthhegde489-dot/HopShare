package com.sushanth.hopshare.domain.model

/**
 * A candidate pickup point with walking distance and pedestrian transit time relative to the user.
 */
data class PickupPoint(
    val id: String,
    val location: LocationPoint,
    val walkingDistanceMeters: Double,
    val estimatedWalkingMinutes: Int,
    val isOriginalPickup: Boolean = false,
    val landmarkName: String = location.name
) {
    val formattedWalkingDistance: String
        get() = if (isOriginalPickup || walkingDistanceMeters < 10.0) {
            "Current Location (0m)"
        } else {
            "${Math.round(walkingDistanceMeters)}m walk"
        }

    val formattedWalkingTime: String
        get() = if (isOriginalPickup || estimatedWalkingMinutes <= 0) {
            "0 min"
        } else {
            "~$estimatedWalkingMinutes min"
        }
}
