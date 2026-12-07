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
    fun `empty cache fetches from the first expected slot`() {
        assertEquals(Load.Fetch(midnight), RateCoverage.plan(emptyList(), midnight, midnight + day))
    }

    @Test
    fun `an interior hole resumes from the missing slot`() {
        val cached = starts(slotsPerDay).filter { it != midnight + 10 * slot }
        assertEquals(Load.Fetch(midnight + 10 * slot), RateCoverage.plan(cached, midnight, midnight + day))
    }

    @Test
    fun `a missing tail resumes from the first missing slot`() {
        // The reported bug: prices stop part-way through the window and the
        // rest must be fetched from the tail, not ignored or re-downloaded.
        val cached = starts(10)
        assertEquals(Load.Fetch(midnight + 10 * slot), RateCoverage.plan(cached, midnight, midnight + day))
    }

    @Test
    fun `an off-grid window start uses the next canonical slot`() {
        assertEquals(Load.Fetch(midnight + slot), RateCoverage.plan(emptyList(), midnight + 1, midnight + day))
    }

    @Test
    fun `a slot at the window end is not expected`() {
        // Slots [midnight, midnight + day) are 48; the start at midnight + day
        // is outside the half-open window.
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
        assertEquals(Load.Fetch(midnight + 10 * slot), RateCoverage.plan(cached, midnight, midnight + day))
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
