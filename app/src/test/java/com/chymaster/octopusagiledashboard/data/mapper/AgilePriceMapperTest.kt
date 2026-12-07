package com.chymaster.octopusagiledashboard.data.mapper

import com.chymaster.octopusagiledashboard.data.local.entity.SlotPriceEntity
import com.chymaster.octopusagiledashboard.data.remote.dto.AgileRateDto
import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import com.chymaster.octopusagiledashboard.domain.tariff.OPEN_ENDED_MILLIS
import com.chymaster.octopusagiledashboard.domain.tariff.SlotGrid
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class AgilePriceMapperTest {

    private val slot = SlotGrid.SLOT_MILLIS
    private val base = SlotGrid.floorToSlot(1_700_000_000_000L)

    @Test
    fun `a missing valid_to becomes an open ended rate`() {
        // Flexible/quarterly publishes the period in force without an end.
        // Inventing a 30-minute end hid the rate from every later slot.
        val dto = AgileRateDto(
            valueExcVat = 26.5956,
            valueIncVat = 26.5956,
            validFrom = "2026-09-30T23:00:00Z",
            validTo = null
        )
        assertEquals(
            Instant.ofEpochMilli(OPEN_ENDED_MILLIS),
            dto.toDomain("E-1R-VAR-22-11-01-C").validTo
        )
    }

    @Test
    fun `a published valid_to is kept verbatim`() {
        val dto = AgileRateDto(
            valueExcVat = 43.194,
            valueIncVat = 43.194,
            validFrom = "2026-11-23T16:00:00Z",
            validTo = "2026-11-23T19:00:00Z"
        )
        val domain = dto.toDomain("E-1R-COSY-22-12-08-C")
        assertEquals(Instant.parse("2026-11-23T16:00:00Z"), domain.validFrom)
        assertEquals(Instant.parse("2026-11-23T19:00:00Z"), domain.validTo)
    }

    @Test
    fun `a cached slot maps back to a canonical half hour interval`() {
        val entity = SlotPriceEntity(
            slotStart = base,
            priceExcVat = 9.5,
            priceIncVat = 10.0,
            tariffCode = "E-1R-COSY-22-12-08-L"
        )
        val domain = entity.toDomain()
        assertEquals(base, domain.validFrom.toEpochMilli())
        assertEquals(base + slot, domain.validTo.toEpochMilli())
        assertEquals(10.0, domain.priceIncVat, 0.001)
        assertEquals("E-1R-COSY-22-12-08-L", domain.tariffCode)
    }

    @Test
    fun `a converted slot maps to its storage row`() {
        val domain = AgilePrice(
            validFrom = Instant.ofEpochMilli(base),
            validTo = Instant.ofEpochMilli(base + slot),
            priceExcVat = 9.5,
            priceIncVat = 10.0,
            tariffCode = "E-1R-COSY-22-12-08-L"
        )
        val entity = domain.toSlotEntity()
        assertEquals(base, entity.slotStart)
        assertEquals(9.5, entity.priceExcVat, 0.001)
        assertEquals(10.0, entity.priceIncVat, 0.001)
        assertEquals("E-1R-COSY-22-12-08-L", entity.tariffCode)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a slot without a tariff code cannot be stored`() {
        AgilePrice(
            validFrom = Instant.ofEpochMilli(base),
            validTo = Instant.ofEpochMilli(base + slot),
            priceExcVat = 9.5,
            priceIncVat = 10.0,
            tariffCode = null
        ).toSlotEntity()
    }
}
