package com.chymaster.octopusagiledashboard.data.mapper

import com.chymaster.octopusagiledashboard.data.local.entity.SlotPriceEntity
import com.chymaster.octopusagiledashboard.data.remote.dto.AgileRateDto
import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import com.chymaster.octopusagiledashboard.domain.tariff.OPEN_ENDED_MILLIS
import com.chymaster.octopusagiledashboard.domain.tariff.SlotGrid
import java.time.Instant
import java.time.OffsetDateTime

// Octopus omits valid_to for the period still in force (e.g. Flexible's
// current quarterly rate). That is an open-ended period, not a 30-minute one:
// keep it open as converter input so it prices every slot until a later period
// supersedes it.
private fun parseRateEnd(validTo: String?): Instant {
    if (validTo != null) return OffsetDateTime.parse(validTo).toInstant()
    return Instant.ofEpochMilli(OPEN_ENDED_MILLIS)
}

/** A converted canonical slot row. */
fun AgilePrice.toSlotEntity(): SlotPriceEntity {
    val code = requireNotNull(tariffCode) { "A slot price must carry a tariff code" }
    return SlotPriceEntity(
        slotStart = validFrom.toEpochMilli(),
        priceExcVat = priceExcVat,
        priceIncVat = priceIncVat,
        tariffCode = code
    )
}

/** A cached slot row, expanded back to its canonical 30-minute interval. */
fun SlotPriceEntity.toDomain(): AgilePrice {
    return AgilePrice(
        validFrom = Instant.ofEpochMilli(slotStart),
        validTo = Instant.ofEpochMilli(slotStart + SlotGrid.SLOT_MILLIS),
        priceExcVat = priceExcVat,
        priceIncVat = priceIncVat,
        tariffCode = tariffCode
    )
}

/**
 * API interval → domain interval. Rates may be multi-hour, daily, quarterly or
 * open-ended; the tariff converter expands them into half-hour slots before
 * storage.
 */
fun AgileRateDto.toDomain(tariffCode: String? = null): AgilePrice {
    val validFromInstant = OffsetDateTime.parse(validFrom).toInstant()
    val validToInstant = parseRateEnd(validTo)
    return AgilePrice(
        validFrom = validFromInstant,
        validTo = validToInstant,
        priceExcVat = valueExcVat,
        priceIncVat = valueIncVat,
        tariffCode = tariffCode
    )
}
