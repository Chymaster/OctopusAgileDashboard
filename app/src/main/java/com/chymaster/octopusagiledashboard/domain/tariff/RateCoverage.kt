package com.chymaster.octopusagiledashboard.domain.tariff

/**
 * Decides what still has to be loaded for a window, now that every tariff is
 * stored as one row per canonical half-hour slot.
 *
 * Coverage is simply slot existence: walk the expected slot starts in
 * `[startMillis, endMillis)` and report the first one that has no cached row.
 * Because conversion is idempotent (`REPLACE` on the `(slotStart, tariffCode)`
 * key), a single fetch from that slot through the segment end repairs an
 * interior hole as well as a missing tail.
 */
object RateCoverage {

    /** What to load for a window, given the slots already cached. */
    sealed interface Load {
        /** Every expected slot is cached. */
        data object None : Load

        /** Fetch from this slot start through the end of the window. */
        data class Fetch(val fromMillis: Long) : Load
    }

    /**
     * @param cachedSlotStarts starts of the cached slots (order irrelevant;
     *   duplicates ignored).
     */
    fun plan(
        cachedSlotStarts: List<Long>,
        startMillis: Long,
        endMillis: Long,
        slotMillis: Long = SlotGrid.SLOT_MILLIS
    ): Load {
        val first = ceilToGrid(startMillis, slotMillis)
        if (first >= endMillis) return Load.None

        val cached = cachedSlotStarts
            .asSequence()
            .filter { it >= first && it < endMillis }
            .toHashSet()

        var slot = first
        while (slot < endMillis) {
            if (slot !in cached) return Load.Fetch(slot)
            slot += slotMillis
        }
        return Load.None
    }

    private fun ceilToGrid(epochMillis: Long, slotMillis: Long): Long {
        val floored = Math.floorDiv(epochMillis, slotMillis) * slotMillis
        return if (floored == epochMillis) floored else floored + slotMillis
    }
}
