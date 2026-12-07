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

        val startMs = LongArray(sorted.size) { sorted[it].validFrom.toEpochMilli() }
        val endMs = LongArray(sorted.size) { sorted[it].validTo.toEpochMilli() }
        // Highest end seen up to each index, so a slot can stop scanning back
        // as soon as no earlier interval can still cover it.
        val maxEndPrefix = LongArray(sorted.size)
        var maxEnd = Long.MIN_VALUE
        for (i in sorted.indices) {
            maxEnd = maxOf(maxEnd, endMs[i])
            maxEndPrefix[i] = maxEnd
        }

        val out = ArrayList<AgilePrice>()
        var index = -1
        var slot = SlotGrid.ceilToGrid(windowStartMillis, slotMillis)
        while (slot < windowEndMillis) {
            while (index + 1 < sorted.size && startMs[index + 1] <= slot) {
                index++
            }
            // The latest interval that both starts at or before the slot and
            // still covers it wins. If a later-starting (possibly nested)
            // interval has already ended, fall back to an earlier one.
            var chosen = -1
            var j = index
            while (j >= 0) {
                if (slot < endMs[j]) {
                    chosen = j
                    break
                }
                if (maxEndPrefix[j] <= slot) break
                j--
            }
            if (chosen >= 0) {
                val rate = sorted[chosen]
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
            slot += slotMillis
        }
        return out
    }
}
