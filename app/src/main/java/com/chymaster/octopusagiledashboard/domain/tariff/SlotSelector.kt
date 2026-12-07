package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.model.AgilePrice

/**
 * Selects the canonical slot rows that belong to the tariff in force at each
 * slot start.
 *
 * Storage is already one row per slot, so this is an exact match: a row is
 * kept only when its own tariff code equals the tariff mapped to its
 * `validFrom`. That prevents cross-tariff borrowing and stale carry-forward —
 * a slot with no row for the tariff in force stays unpriced.
 *
 * Callers supply [rows] in ascending slot order (Room `ORDER BY slotStart ASC`
 * or the sorted in-memory cache), so the output is not re-sorted.
 */
object SlotSelector {

    fun selectCanonical(
        rows: List<AgilePrice>,
        slotTariffs: Map<Long, String>
    ): List<AgilePrice> {
        if (rows.isEmpty() || slotTariffs.isEmpty()) return emptyList()
        val out = ArrayList<AgilePrice>(rows.size)
        for (row in rows) {
            val slotStart = row.validFrom.toEpochMilli()
            if (slotTariffs[slotStart] == row.tariffCode) out.add(row)
        }
        return out
    }
}
