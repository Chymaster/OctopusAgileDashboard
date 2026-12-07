package com.chymaster.octopusagiledashboard.domain.tariff

/**
 * The canonical half-hour grid that every stored unit price lives on.
 *
 * A slot is identified by its start instant in epoch milliseconds, which is
 * always a multiple of [SLOT_MILLIS]. Octopus publishes rates aligned to UTC
 * :00/:30, and London local time is a whole number of hours ahead, so the
 * grid stays :00/:30 through DST transitions.
 */
object SlotGrid {

    const val SLOT_MILLIS: Long = 1_800_000L

    /** True when [epochMillis] sits exactly on the half-hour grid. */
    fun isAligned(epochMillis: Long): Boolean =
        Math.floorMod(epochMillis, SLOT_MILLIS) == 0L

    /** The start of the slot containing [epochMillis]. */
    fun floorToSlot(epochMillis: Long): Long =
        Math.floorDiv(epochMillis, SLOT_MILLIS) * SLOT_MILLIS

    /** The first slot start at or after [epochMillis]. */
    fun ceilToSlot(epochMillis: Long): Long {
        val floored = floorToSlot(epochMillis)
        return if (floored == epochMillis) floored else floored + SLOT_MILLIS
    }

    /** Number of canonical slot starts in `[startMillis, endMillis)`. */
    fun expectedSlotCount(startMillis: Long, endMillis: Long): Int {
        val first = ceilToSlot(startMillis)
        if (first >= endMillis) return 0
        val span = endMillis - first
        return ((span + SLOT_MILLIS - 1) / SLOT_MILLIS).toInt()
    }
}
