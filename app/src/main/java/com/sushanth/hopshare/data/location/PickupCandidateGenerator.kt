package com.sushanth.hopshare.data.location

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import kotlin.math.ceil
import kotlin.math.cos

/**
 * Generates plausible alternative pedestrian pickup points within the user's
 * configured walking radius to bypass crowded surge choke-points.
 */
object PickupCandidateGenerator {

    private const val PEDESTRIAN_WINDING_FACTOR = 1.25
    private const val METERS_PER_MINUTE_WALKING_SPEED = 75.0 // ~4.5 km/h

    // Offsets in meters (distance, bearing in degrees, descriptive landmark name)
    private val CANDIDATE_TEMPLATES = listOf(
        CandidateOffset(110.0, 45.0, "Crossroad Signal & Corner Pharmacy"),
        CandidateOffset(180.0, 135.0, "Secondary Metro Gate / Bus Bay"),
        CandidateOffset(280.0, 225.0, "Main Avenue Service Road"),
        CandidateOffset(380.0, 315.0, "Behind Tech Park / Plaza Entry"),
        CandidateOffset(520.0, 90.0, "Ring Road Flyover Underpass"),
        CandidateOffset(680.0, 270.0, "Outer Junction Circle")
    )

    private data class CandidateOffset(val distanceMeters: Double, val bearingDegrees: Double, val label: String)

    /**
     * Generates the baseline pickup point plus any valid candidates within maxWalkingDistanceMeters.
     */
    fun generateCandidates(
        origin: LocationPoint,
        maxWalkingDistanceMeters: Double
    ): List<PickupPoint> {
        val candidates = mutableListOf<PickupPoint>()

        // 1. Original Pickup point is always included as baseline (0m)
        val originalPoint = PickupPoint(
            id = "pickup_original",
            location = origin,
            walkingDistanceMeters = 0.0,
            estimatedWalkingMinutes = 0,
            isOriginalPickup = true,
            landmarkName = origin.name
        )
        candidates.add(originalPoint)

        if (maxWalkingDistanceMeters < 50.0) {
            return candidates
        }

        // Earth constants for local flat-earth offset approximation
        val latRad = Math.toRadians(origin.latitude)
        val metersPerDegreeLat = 111132.954
        val metersPerDegreeLon = 111132.954 * cos(latRad)

        for ((index, template) in CANDIDATE_TEMPLATES.withIndex()) {
            val estimatedPedestrianDistance = template.distanceMeters * PEDESTRIAN_WINDING_FACTOR

            if (estimatedPedestrianDistance <= maxWalkingDistanceMeters) {
                val bearingRad = Math.toRadians(template.bearingDegrees)
                val dNorth = template.distanceMeters * kotlin.math.cos(bearingRad)
                val dEast = template.distanceMeters * kotlin.math.sin(bearingRad)

                val candLat = origin.latitude + (dNorth / metersPerDegreeLat)
                val candLon = origin.longitude + (dEast / metersPerDegreeLon)

                val walkingMins = ceil(estimatedPedestrianDistance / METERS_PER_MINUTE_WALKING_SPEED).toInt().coerceAtLeast(1)

                candidates.add(
                    PickupPoint(
                        id = "pickup_cand_${index + 1}",
                        location = LocationPoint(
                            latitude = candLat,
                            longitude = candLon,
                            name = "${origin.name} (${template.label})",
                            address = "${template.label}, near ${origin.name}"
                        ),
                        walkingDistanceMeters = Math.round(estimatedPedestrianDistance).toDouble(),
                        estimatedWalkingMinutes = walkingMins,
                        isOriginalPickup = false,
                        landmarkName = template.label
                    )
                )
            }
        }

        return candidates
    }
}
