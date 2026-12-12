package com.sushanth.hopshare.data.local

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RoutePriceSummary
import com.sushanth.hopshare.domain.model.VehicleCategory
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Price history that survives app restarts. Keeps an in-memory copy for fast queries
 * and rewrites a small tab-separated file after every change (capacity is bounded at 500 rows).
 * Writes run on a single background thread so callers on the main thread never block on disk.
 * Seeds sample corridor data only when no history file exists yet.
 */
class FilePriceHistoryRepository(
    private val file: File
) : PriceHistoryRepository {

    private val memory: InMemoryPriceHistoryRepository
    private val writer = Executors.newSingleThreadExecutor { r ->
        Thread(r, "price-history-writer").apply { isDaemon = true }
    }

    init {
        val existing = load()
        memory = InMemoryPriceHistoryRepository(seedSampleData = existing == null)
        existing?.let { memory.recordMultiple(it) }
        if (existing == null) save()
    }

    @Synchronized
    override fun recordObservation(observation: PriceObservation) {
        memory.recordObservation(observation)
        save()
    }

    @Synchronized
    override fun recordMultiple(observations: List<PriceObservation>) {
        if (observations.isEmpty()) return
        memory.recordMultiple(observations)
        save()
    }

    override fun getSummaryForRoute(origin: LocationPoint, destination: LocationPoint): RoutePriceSummary? =
        memory.getSummaryForRoute(origin, destination)

    override fun getAllObservations(): List<PriceObservation> = memory.getAllObservations()

    @Synchronized
    override fun clearAllHistory() {
        memory.clearAllHistory()
        save()
    }

    @Synchronized
    override fun purgeObservationsOlderThan(days: Int) {
        memory.purgeObservationsOlderThan(days)
        save()
    }

    /** Returns null when there is no file yet (first launch); unreadable rows are skipped. */
    private fun load(): List<PriceObservation>? {
        if (!file.exists()) return null
        return runCatching {
            file.readLines().mapNotNull(::decode)
        }.getOrDefault(emptyList())
    }

    /** Blocks until queued writes reach disk. For tests and shutdown only. */
    fun awaitPendingWrites(timeoutMillis: Long = 5_000) {
        writer.submit {}.get(timeoutMillis, TimeUnit.MILLISECONDS)
    }

    private fun save() {
        // Snapshot now (cheap, in memory); serialize and write on the background thread.
        val snapshot = memory.getAllObservations()
        writer.execute {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(snapshot.joinToString("\n", transform = ::encode))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
    }

    private fun encode(o: PriceObservation): String = listOf(
        o.id, o.provider.name, o.originAreaHash, o.destAreaHash, o.vehicleCategory.name,
        o.fareAmount, o.currency, o.distanceKm, o.timestampMillis, o.surgeMultiplier
    ).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ').replace('\r', ' ') }

    private fun decode(line: String): PriceObservation? {
        val f = line.split('\t')
        if (f.size != 10) return null
        return runCatching {
            PriceObservation(
                id = f[0],
                provider = ProviderType.valueOf(f[1]),
                originAreaHash = f[2],
                destAreaHash = f[3],
                vehicleCategory = VehicleCategory.valueOf(f[4]),
                fareAmount = f[5].toDouble(),
                currency = f[6],
                distanceKm = f[7].toDouble(),
                timestampMillis = f[8].toLong(),
                surgeMultiplier = f[9].toDouble()
            )
        }.getOrNull()
    }
}
