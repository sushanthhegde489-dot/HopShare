package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Orchestrates querying all mobility providers with bounded concurrency,
 * individual 4-second timeouts, and resilient partial-failure isolation.
 */
class ProviderManager(
    private val adapters: List<RideProviderAdapter> = defaultAdapters()
) {
    companion object {
        fun defaultAdapters(uberAffiliateClientId: String = ""): List<RideProviderAdapter> = listOf(
            UberAdapter(uberAffiliateClientId),
            OlaAdapter(),
            RapidoAdapter(),
            NammaYatriAdapter(),
            BluSmartAdapter(),
            ShoffrAdapter()
        )
    }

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
        val statuses = LinkedHashMap<ProviderType, String>(adapters.size)

        val deferredResults = adapters.map { adapter ->
            async {
                try {
                    val result = withTimeoutOrNull(timeoutMillis) {
                        adapter.getEstimates(origin, destination, pickupPoint)
                    }
                    adapter.providerType to (result ?: emptyList())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    adapter.providerType to emptyList<RideOption>()
                }
            }
        }

        val completed = deferredResults.awaitAll()
        val allOptions = ArrayList<RideOption>(completed.size * 3)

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
