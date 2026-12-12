package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.FilePriceHistoryRepository
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FilePriceHistoryRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun obs(id: String) = PriceObservation(
        id = id,
        provider = ProviderType.RAPIDO,
        originAreaHash = "12.97,77.59",
        destAreaHash = "12.93,77.62",
        vehicleCategory = VehicleCategory.AUTO,
        fareAmount = 123.5,
        distanceKm = 5.2,
        surgeMultiplier = 1.2
    )

    @Test
    fun firstLaunch_seedsSampleData_andWritesFile() {
        val file = File(tmp.root, "history.tsv")
        val repo = FilePriceHistoryRepository(file)
        repo.awaitPendingWrites()
        assertTrue(repo.getAllObservations().isNotEmpty())
        assertTrue(file.exists())
    }

    @Test
    fun observations_surviveRestart() {
        val file = File(tmp.root, "history.tsv")
        val first = FilePriceHistoryRepository(file)
        first.recordObservation(obs("live_1"))
        first.awaitPendingWrites()
        val countBefore = first.getAllObservations().size

        val reopened = FilePriceHistoryRepository(file)
        assertEquals(countBefore, reopened.getAllObservations().size)
        assertEquals(obs("live_1").copy(timestampMillis = reopened.getAllObservations().last().timestampMillis),
            reopened.getAllObservations().last())
    }

    @Test
    fun clearedHistory_staysClearedAfterRestart_withoutReseeding() {
        val file = File(tmp.root, "history.tsv")
        FilePriceHistoryRepository(file).apply { clearAllHistory(); awaitPendingWrites() }
        assertTrue(FilePriceHistoryRepository(file).getAllObservations().isEmpty())
    }

    @Test
    fun corruptRows_areSkipped() {
        val file = File(tmp.root, "history.tsv")
        FilePriceHistoryRepository(file).apply { clearAllHistory(); recordObservation(obs("ok")); awaitPendingWrites() }
        file.appendText("\ngarbage\tline")
        assertEquals(listOf("ok"), FilePriceHistoryRepository(file).getAllObservations().map { it.id })
    }
}
