package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import java.time.Instant

/**
 * The single correctness engine that turns published unit-rate intervals into
 * canonical half-hour slots.
 *
 * Each emitted row is exactly one slot long and carries the price of the
 * interval in force at that slot's start (`validFrom <= slot < validTo`). An
 * open-ended interval ([OPEN_ENDED_MILLIS]) prices every slot up to the window
 * end. Slots not covered by any interval — before the first period, inside a
 * hole, or after the last published period — are left out rather than
 * borrowing a neighbouring period, so unpublished slots stay unpriced.
 *
 * Overlapping intervals follow the same rule the read path used to apply:
 * the latest interval starting at or before a slot wins while that interval
 * still covers the slot.
 */
object SlotExpander {

    fun expand(
        intervals: List<AgilePrice>,
        windowStartMillis: Long,
        windowEndMillis: Long,
        slotMillis: Long = SlotGrid.SLOT_MILLIS
    ): List<AgilePrice> {
        if (intervals.isEmpty() || windowStartMillis >= windowEndMillis) return emptyList()

        val sorted = intervals
            .filter { it.validTo.toEpochMilli() > it.validFrom.toEpochMilli() }
            .sortedBy { it.validFrom }
        if (sorted.isEmpty()) return emptyList()

        val out = ArrayList<AgilePrice>()
        var index = -1
        var slot = ceilToGrid(windowStartMillis, slotMillis)
        while (slot < windowEndMillis) {
            while (index + 1 < sorted.size &&
                sorted[index + 1].validFrom.toEpochMilli() <= slot
            ) {
                index++
            }
            if (index >= 0) {
                val rate = sorted[index]
                val effectiveEnd = minOf(rate.validTo.toEpochMilli(), windowEndMillis)
                if (slot < effectiveEnd) {
                    out.add(
                        AgilePrice(
                            validFrom = Instant.ofEpochMilli(slot),
                            validTo = Instant.ofEpochMilli(slot + slotMillis),
                            priceExcVat = rate.priceExcVat,
                            priceIncVat = rate.priceIncVat,
                            tariffCode = rate.tariffCode
                        )
                    )
                }
            }
            slot += slotMillis
        }
        return out
    }

    private fun ceilToGrid(epochMillis: Long, slotMillis: Long): Long {
        val floored = Math.floorDiv(epochMillis, slotMillis) * slotMillis
        return if (floored == epochMillis) floored else floored + slotMillis
    }
}
