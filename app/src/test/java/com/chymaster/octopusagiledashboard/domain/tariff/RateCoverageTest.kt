package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.tariff.RateCoverage.Load
import org.junit.Assert.assertEquals
import org.junit.Test

class RateCoverageTest {

    private val slot = SlotGrid.SLOT_MILLIS
    private val hour = 3_600_000L
    private val day = 24 * hour
    private val midnight = SlotGrid.floorToSlot(1_700_000_000_000L)
    private val slotsPerDay = (day / slot).toInt() // 48

    private fun starts(count: Int, from: Long = midnight): List<Long> =
        (0 until count).map { from + it * slot }

    @Test
    fun `complete slot cache needs no fetch`() {
        assertEquals(Load.None, RateCoverage.plan(starts(slotsPerDay), midnight, midnight + day))
    }

    @Test
    fun `empty cache fetches the whole window`() {
        assertEquals(
            Load.Fetch(midnight, midnight + day),
            RateCoverage.plan(emptyList(), midnight, midnight + day)
        )
    }

    @Test
    fun `an interior hole fetches only the hole`() {
        // The reported behaviour: one missing slot must not re-download the
        // rest of the window.
        val cached = starts(slotsPerDay).filter { it != midnight + 10 * slot }
        assertEquals(
            Load.Fetch(midnight + 10 * slot, midnight + 11 * slot),
            RateCoverage.plan(cached, midnight, midnight + day)
        )
    }

    @Test
    fun `only the first missing run is fetched`() {
        val cached = starts(slotsPerDay).filter {
            it != midnight + 5 * slot && it != midnight + 10 * slot
        }
        assertEquals(
            Load.Fetch(midnight + 5 * slot, midnight + 6 * slot),
            RateCoverage.plan(cached, midnight, midnight + day)
        )
    }

    @Test
    fun `a missing tail fetches from the tail to the window end`() {
        val cached = starts(10)
        assertEquals(
            Load.Fetch(midnight + 10 * slot, midnight + day),
            RateCoverage.plan(cached, midnight, midnight + day)
        )
    }

    @Test
    fun `a multi-slot hole is fetched as one run`() {
        val cached = starts(slotsPerDay).filter { it < midnight + 4 * slot || it >= midnight + 7 * slot }
        assertEquals(
            Load.Fetch(midnight + 4 * slot, midnight + 7 * slot),
            RateCoverage.plan(cached, midnight, midnight + day)
        )
    }

    @Test
    fun `a gap before the first published slot is allowed`() {
        // Nothing was published for the opening slots (publication lag or a
        // tariff that began later); that must not loop fetch forever.
        val cached = starts(slotsPerDay).drop(5)
        assertEquals(Load.None, RateCoverage.plan(cached, midnight, midnight + day))
    }

    @Test
    fun `an off-grid window start uses the next canonical slot`() {
        assertEquals(
            Load.Fetch(midnight + slot, midnight + day),
            RateCoverage.plan(emptyList(), midnight + 1, midnight + day)
        )
    }

    @Test
    fun `a slot at the window end is not expected`() {
        assertEquals(Load.None, RateCoverage.plan(starts(slotsPerDay), midnight, midnight + day))
    }

    @Test
    fun `entries before the first expected slot are ignored`() {
        val cached = listOf(midnight - slot) + starts(slotsPerDay)
        assertEquals(Load.None, RateCoverage.plan(cached, midnight, midnight + day))
    }

    @Test
    fun `duplicates do not fake completeness`() {
        val cached = (0 until 10).flatMap { listOf(midnight + it * slot, midnight + it * slot) }
        assertEquals(
            Load.Fetch(midnight + 10 * slot, midnight + day),
            RateCoverage.plan(cached, midnight, midnight + day)
        )
    }

    @Test
    fun `unordered cache entries still count`() {
        assertEquals(Load.None, RateCoverage.plan(starts(slotsPerDay).reversed(), midnight, midnight + day))
    }

    @Test
    fun `an empty window needs no fetch`() {
        assertEquals(Load.None, RateCoverage.plan(emptyList(), midnight, midnight))
        assertEquals(Load.None, RateCoverage.plan(emptyList(), midnight + slot, midnight))
    }
}
