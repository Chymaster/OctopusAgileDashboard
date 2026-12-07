package com.chymaster.octopusagiledashboard.domain.tariff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotGridTest {

    private val slot = SlotGrid.SLOT_MILLIS
    private val base = SlotGrid.floorToSlot(1_700_000_000_000L)

    @Test
    fun `aligned instants are recognised`() {
        assertTrue(SlotGrid.isAligned(base))
        assertTrue(SlotGrid.isAligned(base + slot))
        assertFalse(SlotGrid.isAligned(base + 1))
        assertFalse(SlotGrid.isAligned(base + slot - 1))
    }

    @Test
    fun `floor moves back to the slot start`() {
        assertEquals(base, SlotGrid.floorToSlot(base))
        assertEquals(base, SlotGrid.floorToSlot(base + 1))
        assertEquals(base, SlotGrid.floorToSlot(base + slot - 1))
        assertEquals(base + slot, SlotGrid.floorToSlot(base + slot))
    }

    @Test
    fun `ceil moves forward to the next slot start`() {
        assertEquals(base, SlotGrid.ceilToSlot(base))
        assertEquals(base + slot, SlotGrid.ceilToSlot(base + 1))
        assertEquals(base + slot, SlotGrid.ceilToSlot(base + slot))
    }

    @Test
    fun `floor and ceil handle instants before the epoch`() {
        assertEquals(-slot, SlotGrid.floorToSlot(-1L))
        assertEquals(0L, SlotGrid.ceilToSlot(-1L))
        assertEquals(-slot, SlotGrid.ceilToSlot(-slot))
        assertTrue(SlotGrid.isAligned(-slot))
    }

    @Test
    fun `expected slot count excludes a partial start and the end boundary`() {
        assertEquals(1, SlotGrid.expectedSlotCount(base, base + slot))
        assertEquals(3, SlotGrid.expectedSlotCount(base, base + 3 * slot))
        // An off-grid start begins at the next slot start.
        assertEquals(2, SlotGrid.expectedSlotCount(base + 1, base + 3 * slot))
        // A slot start at the end is outside the half-open window.
        assertEquals(0, SlotGrid.expectedSlotCount(base + slot, base + slot))
        assertEquals(0, SlotGrid.expectedSlotCount(base, base))
    }
}
