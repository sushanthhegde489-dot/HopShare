package com.sushanth.hopshare.domain.model

/**
 * Normalized passenger vehicle categories with legal passenger capacities and base profiles.
 */
enum class VehicleCategory(
    val displayName: String,
    val maxPassengers: Int,
    val iconKey: String,
    val description: String
) {
    BIKE(
        displayName = "Bike / Moto",
        maxPassengers = 1,
        iconKey = "two_wheeler",
        description = "Single rider motorbike or scooter"
    ),
    AUTO(
        displayName = "Auto Rickshaw",
        maxPassengers = 3,
        iconKey = "electric_rickshaw",
        description = "Three-wheeler auto for up to 3 passengers"
    ),
    CAB_ECONOMY(
        displayName = "Cab Mini / Hatchback",
        maxPassengers = 4,
        iconKey = "directions_car",
        description = "Compact 4-passenger hatchback / micro"
    ),
    CAB_SEDAN(
        displayName = "Cab Sedan / Prime",
        maxPassengers = 4,
        iconKey = "local_taxi",
        description = "Comfortable 4-passenger sedan with AC & boot space"
    ),
    CAB_XL(
        displayName = "SUV / XL",
        maxPassengers = 6,
        iconKey = "airport_shuttle",
        description = "6-passenger spacious SUV / MUV"
    ),
    LUXURY_EV(
        displayName = "Premium EV Fleet",
        maxPassengers = 4,
        iconKey = "electric_car",
        description = "Dedicated all-electric sedan (BluSmart / Shoffr)"
    );

    fun canFitGroup(groupSize: Int): Boolean = maxPassengers >= groupSize
}
