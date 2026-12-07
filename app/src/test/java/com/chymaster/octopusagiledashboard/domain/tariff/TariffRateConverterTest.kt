package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TariffRateConverterTest {

    private val slot = SlotGrid.SLOT_MILLIS
    private val hour = 60 * 60 * 1000L
    private val day = 24 * hour
    private val base = SlotGrid.floorToSlot(1_700_000_000_000L)
    private val cosy = "E-1R-COSY-22-12-08-L"

    private fun rate(
        fromMillis: Long,
        toMillis: Long?,
        priceIncVat: Double = 10.0,
        tariffCode: String = cosy
    ) = AgilePrice(
        validFrom = Instant.ofEpochMilli(fromMillis),
        validTo = toMillis?.let { Instant.ofEpochMilli(it) }
            ?: Instant.ofEpochMilli(OPEN_ENDED_MILLIS),
        priceExcVat = priceIncVat * 0.95,
        priceIncVat = priceIncVat,
        tariffCode = tariffCode
    )

    private fun convert(
        intervals: List<AgilePrice>,
        startMillis: Long,
        endMillis: Long,
        productCode: String = "COSY-22-12-08"
    ): List<AgilePrice> =
        TariffRateConverters.forProduct(productCode).convert(intervals, startMillis, endMillis)

    // ── Half-hourly tariffs (Agile) ─────────────────────────────────────

    @Test
    fun `agile half-hourly rows map to one slot each`() {
        val rates = listOf(
            rate(base, base + slot),
            rate(base + slot, base + 2 * slot),
            rate(base + 2 * slot, base + 3 * slot)
        )
        val slots = convert(rates, base, base + 3 * slot, productCode = "AGILE-24-10-01")
        assertEquals(3, slots.size)
        assertEquals(listOf(base, base + slot, base + 2 * slot), slots.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `a half-hourly tariff with a long row is still expanded`() {
        // Defensive: a malformed Agile payload must not drop a valid price.
        val slots = convert(
            listOf(rate(base, base + 2 * slot)),
            base,
            base + 2 * slot,
            productCode = "AGILE-24-10-01"
        )
        assertEquals(2, slots.size)
    }

    // ── Block tariffs ───────────────────────────────────────────────────

    @Test
    fun `a three hour block expands to six slots`() {
        val slots = convert(listOf(rate(base, base + 3 * hour)), base, base + 3 * hour)
        assertEquals(6, slots.size)
        assertEquals(base, slots.first().validFrom.toEpochMilli())
        assertEquals(base + 5 * slot, slots.last().validFrom.toEpochMilli())
        assertTrue(slots.all { it.priceIncVat == 10.0 })
        assertTrue(slots.all { it.validTo.toEpochMilli() - it.validFrom.toEpochMilli() == slot })
    }

    @Test
    fun `a daily block expands to forty eight slots`() {
        val slots = convert(listOf(rate(base, base + day)), base, base + day)
        assertEquals(48, slots.size)
        assertTrue(slots.all { it.priceIncVat == 10.0 })
    }

    @Test
    fun `octopus go blocks expand to a full day with the cheap band`() {
        // Real GO-VAR-22-10-14 shape: cheap 00:30–05:30, standard otherwise,
        // with the overnight block continuing across midnight.
        val go = "E-1R-GO-VAR-22-10-14-L"
        val rates = listOf(
            rate(base - 18 * hour - 30 * 60_000L, base + 30 * 60_000L, 34.6974, go),
            rate(base + 30 * 60_000L, base + 5 * hour + 30 * 60_000L, 9.4, go),
            rate(base + 5 * hour + 30 * 60_000L, base + day + 30 * 60_000L, 34.6974, go)
        )
        val slots = convert(rates, base, base + day, productCode = "GO-VAR-22-10-14")

        assertEquals(48, slots.size)
        assertEquals(34.6974, slots.first().priceIncVat, 0.001) // 00:00 comes from the prior block
        val cheap = slots.filter { it.priceIncVat == 9.4 }
        assertEquals(10, cheap.size) // 00:30 through 05:00 starts
        assertEquals(base + 30 * 60_000L, cheap.first().validFrom.toEpochMilli())
        assertEquals(base + 5 * hour, cheap.last().validFrom.toEpochMilli())
        assertEquals(34.6974, slots.last().priceIncVat, 0.001)
    }

    @Test
    fun `tracker daily blocks price each day separately`() {
        val tracker = "E-1R-SILVER-23-12-06-L"
        val rates = listOf(
            rate(base, base + day, 31.59, tracker),
            rate(base + day, base + 2 * day, 37.21, tracker)
        )
        val slots = convert(rates, base, base + 2 * day, productCode = "SILVER-23-12-06")

        assertEquals(96, slots.size)
        assertEquals(31.59, slots.first().priceIncVat, 0.001)
        assertEquals(31.59, slots[47].priceIncVat, 0.001)
        assertEquals(37.21, slots[48].priceIncVat, 0.001)
        assertEquals(37.21, slots.last().priceIncVat, 0.001)
    }

    @Test
    fun `an open ended block is clipped to the window end`() {
        val slots = convert(listOf(rate(base - 30 * day, toMillis = null)), base, base + 8 * slot)
        assertEquals(8, slots.size)
        assertEquals(base + 8 * slot, slots.last().validTo.toEpochMilli())
        assertTrue(slots.all { it.validTo.toEpochMilli() < OPEN_ENDED_MILLIS })
    }

    @Test
    fun `an interval beginning before the window starts at the first canonical slot`() {
        val slots = convert(
            listOf(rate(base - 2 * hour, base + 2 * hour)),
            base + 1,
            base + 2 * hour
        )
        assertEquals(base + slot, slots.first().validFrom.toEpochMilli())
        assertEquals(3, slots.size) // 00:30, 01:00, 01:30
    }

    @Test
    fun `off grid start and end use canonical slot boundaries`() {
        val minute = 60_000L
        // Block 12:00–14:00, requested 12:17–12:40.
        val slots = convert(
            listOf(rate(base, base + 2 * hour)),
            base + 17 * minute,
            base + 40 * minute
        )
        assertEquals(1, slots.size)
        assertEquals(base + slot, slots.single().validFrom.toEpochMilli())
    }

    @Test
    fun `an interior gap emits no slots for the hole`() {
        val rates = listOf(
            rate(base, base + slot),
            rate(base + 3 * slot, base + 4 * slot)
        )
        val slots = convert(rates, base, base + 4 * slot)
        assertEquals(listOf(base, base + 3 * slot), slots.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `a later starting interval wins where the intervals overlap`() {
        val rates = listOf(
            rate(base, base + 2 * hour, priceIncVat = 10.0),
            rate(base + slot, base + 3 * hour, priceIncVat = 20.0)
        )
        val slots = convert(rates, base, base + 3 * hour)
        assertEquals(6, slots.size)
        assertEquals(10.0, slots.first().priceIncVat, 0.001)
        assertTrue(slots.drop(1).all { it.priceIncVat == 20.0 })
    }

    @Test
    fun `a nested later interval does not hide the earlier one after it ends`() {
        // A corrected/nested period B ends before the period A it overlapped;
        // slots after B must fall back to A.
        val rates = listOf(
            rate(base, base + 3 * hour, priceIncVat = 10.0),
            rate(base + hour, base + 2 * hour, priceIncVat = 20.0)
        )
        val slots = convert(rates, base, base + 3 * hour)
        assertEquals(6, slots.size)
        assertEquals(
            listOf(10.0, 10.0, 20.0, 20.0, 10.0, 10.0),
            slots.map { it.priceIncVat }
        )
    }

    @Test
    fun `slots after the last published period are left unpriced`() {
        val slots = convert(listOf(rate(base, base + 3 * hour)), base, base + 10 * slot)
        assertEquals(6, slots.size)
        assertEquals(base + 5 * slot, slots.last().validFrom.toEpochMilli())
    }

    @Test
    fun `empty inputs or an empty window produce no slots`() {
        assertTrue(convert(emptyList(), base, base + day).isEmpty())
        assertTrue(convert(listOf(rate(base, base + hour)), base, base).isEmpty())
    }

    @Test
    fun `every emitted slot start is aligned`() {
        val slots = convert(listOf(rate(base + 1, base + 90 * 60_000L)), base, base + 2 * hour)
        assertTrue(slots.isNotEmpty())
        assertTrue(slots.all { SlotGrid.isAligned(it.validFrom.toEpochMilli()) })
    }

    // ── Registry ────────────────────────────────────────────────────────

    @Test
    fun `agile products use the half-hourly converter`() {
        assertSame(HalfHourlyRateConverter, TariffRateConverters.forProduct("AGILE-24-10-01"))
        assertSame(HalfHourlyRateConverter, TariffRateConverters.forProduct("AGILE-OUTGOING-19-05-13"))
    }

    @Test
    fun `known block products use the block converter`() {
        listOf(
            "VAR-22-11-01",
            "COSY-22-12-08",
            "GO-VAR-22-10-14",
            "SILVER-23-12-06",
            "OE-FIX-12M-25-09-09",
            "COSY-FIX-12M-25-09-24",
            "GO-FIX-12M-25-08-29",
            "INTELLI-VAR-24-10-29"
        ).forEach {
            assertSame(it, BlockRateConverter, TariffRateConverters.forProduct(it))
        }
    }

    @Test
    fun `unknown products fall back to shape detection`() {
        assertSame(ShapeDetectingConverter, TariffRateConverters.forProduct("FUTURE-TARIFF-1"))
    }

    @Test
    fun `an unknown product with half-hourly rows expands identically`() {
        val rates = listOf(rate(base, base + slot), rate(base + slot, base + 2 * slot))
        val slots = convert(rates, base, base + 2 * slot, productCode = "FUTURE-TARIFF-1")
        assertEquals(listOf(base, base + slot), slots.map { it.validFrom.toEpochMilli() })
    }

    @Test
    fun `shape detection only accepts aligned thirty minute rows`() {
        assertTrue(TariffRateConverters.looksHalfHourly(listOf(rate(base, base + slot))))
        assertTrue(!TariffRateConverters.looksHalfHourly(listOf(rate(base, base + hour))))
        assertTrue(!TariffRateConverters.looksHalfHourly(listOf(rate(base + 1, base + slot + 1))))
        assertTrue(!TariffRateConverters.looksHalfHourly(emptyList()))
    }
}
