package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Orchestrates querying all mobility providers with bounded concurrency,
 * individual 4-second timeouts, and resilient partial-failure isolation.
 */
class ProviderManager(
    private val adapters: List<RideProviderAdapter> = listOf(
        UberAdapter(),
        OlaAdapter(),
        RapidoAdapter(),
        NammaYatriAdapter(),
        BluSmartAdapter(),
        ShoffrAdapter()
    )
) {
    data class ProviderQueryResult(
        val rideOptions: List<RideOption>,
        val providerStatuses: Map<ProviderType, String>
    )

    suspend fun fetchAllEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint,
        timeoutMillis: Long = 4000L
    ): ProviderQueryResult = coroutineScope {
        val statuses = mutableMapOf<ProviderType, String>()

        val deferredResults = adapters.map { adapter ->
            async {
                try {
                    val result = withTimeoutOrNull(timeoutMillis) {
                        adapter.getEstimates(origin, destination, pickupPoint)
                    }
                    if (result != null) {
                        Pair(adapter.providerType, result)
                    } else {
                        // Timed out
                        Pair(adapter.providerType, emptyList<RideOption>())
                    }
                } catch (e: Exception) {
                    // Handled error
                    Pair(adapter.providerType, emptyList<RideOption>())
                }
            }
        }

        val completed = deferredResults.awaitAll()
        val allOptions = mutableListOf<RideOption>()

        for ((providerType, options) in completed) {
            if (options.isNotEmpty()) {
                allOptions.addAll(options)
                statuses[providerType] = "Available (${options.size} options)"
            } else {
                statuses[providerType] = "Unavailable or timed out"
            }
        }

        ProviderQueryResult(
            rideOptions = allOptions,
            providerStatuses = statuses
        )
    }
}
