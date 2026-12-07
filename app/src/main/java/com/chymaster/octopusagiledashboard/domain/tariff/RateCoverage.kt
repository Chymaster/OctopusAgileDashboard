package com.chymaster.octopusagiledashboard.domain.tariff

/**
 * Decides what still has to be loaded for a window, now that every tariff is
 * stored as one row per canonical half-hour slot.
 *
 * Coverage is slot existence: walk the expected slot starts in
 * `[startMillis, endMillis)` and report the first missing run. Fetching only
 * that run (rather than everything after it) keeps an interior hole cheap,
 * while a missing tail naturally runs to the window end. Because insertion is
 * idempotent (`REPLACE` on the `(slotStart, tariffCode)` key), re-expanding a
 * run is safe.
 *
 * A gap *before the first cached slot* is treated as complete: when a tariff
 * has not published rates for the start of the window (publication lag, or an
 * agreement that begins later), those slots stay unpriced and must not make
 * the window permanently incomplete.
 */
object RateCoverage {

    /** What to load for a window, given the slots already cached. */
    sealed interface Load {
        /** Every expected slot is cached (leading gaps allowed). */
        data object None : Load

        /** Fetch the first missing run `[fromMillis, toMillis)`. */
        data class Fetch(val fromMillis: Long, val toMillis: Long) : Load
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
        val first = SlotGrid.ceilToGrid(startMillis, slotMillis)
        if (first >= endMillis) return Load.None

        val cached = cachedSlotStarts
            .asSequence()
            .filter { it >= first && it < endMillis }
            .toHashSet()
        if (cached.isEmpty()) return Load.Fetch(first, endMillis)

        // Allow a gap before the first published slot; start checking at the
        // earliest slot that exists.
        var slot = maxOf(first, cached.minOrNull()!!)
        while (slot < endMillis) {
            if (slot !in cached) {
                var runEnd = slot + slotMillis
                while (runEnd < endMillis && runEnd !in cached) {
                    runEnd += slotMillis
                }
                return Load.Fetch(slot, minOf(runEnd, endMillis))
            }
            slot += slotMillis
        }
        return Load.None
    }
}
