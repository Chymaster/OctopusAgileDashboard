package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SlotSelectorTest {

    private val slot = SlotGrid.SLOT_MILLIS
    private val base = SlotGrid.floorToSlot(1_700_000_000_000L)
    private val agile = "E-1R-AGILE-24-10-01-L"
    private val cosy = "E-1R-COSY-22-12-08-L"

    private fun slotPrice(fromMillis: Long, tariffCode: String?, price: Double = 10.0) =
        AgilePrice(
            validFrom = Instant.ofEpochMilli(fromMillis),
            validTo = Instant.ofEpochMilli(fromMillis + slot),
            priceExcVat = price * 0.95,
            priceIncVat = price,
            tariffCode = tariffCode
        )

    @Test
    fun `a row whose tariff is in force for its slot is kept`() {
        val rows = listOf(slotPrice(base, agile), slotPrice(base + slot, cosy))
        val selected = SlotSelector.selectCanonical(
            rows,
            mapOf(base to agile, base + slot to cosy)
        )
        assertEquals(listOf(base, base + slot), selected.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `a row applying a different tariff is dropped`() {
        val rows = listOf(slotPrice(base, agile))
        val selected = SlotSelector.selectCanonical(rows, mapOf(base to cosy))
        assertTrue(selected.isEmpty())
    }

    @Test
    fun `a slot with no row for the tariff in force stays unpriced`() {
        val rows = listOf(slotPrice(base, agile), slotPrice(base + 2 * slot, cosy))
        val selected = SlotSelector.selectCanonical(
            rows,
            mapOf(base to agile, base + slot to cosy, base + 2 * slot to cosy)
        )
        // The middle slot has no Cosy row and must not borrow the Agile one.
        assertEquals(listOf(base, base + 2 * slot), selected.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `an untagged row is never selected`() {
        val rows = listOf(slotPrice(base, tariffCode = null))
        assertTrue(SlotSelector.selectCanonical(rows, mapOf(base to agile)).isEmpty())
    }

    @Test
    fun `preserves the caller's slot order`() {
        // Callers supply rows in ascending slot order, so the selector never
        // re-sorts a year of slots on every emission.
        val rows = listOf(slotPrice(base, agile), slotPrice(base + slot, agile))
        val selected = SlotSelector.selectCanonical(rows, mapOf(base to agile, base + slot to agile))
        assertEquals(listOf(base, base + slot), selected.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `empty inputs produce empty results`() {
        assertTrue(SlotSelector.selectCanonical(emptyList(), mapOf(base to agile)).isEmpty())
        assertTrue(SlotSelector.selectCanonical(listOf(slotPrice(base, agile)), emptyMap()).isEmpty())
    }
}
