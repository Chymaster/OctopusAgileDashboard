package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.domain.model.AgilePrice
import java.time.Instant
import java.util.Locale

/**
 * Converts one tariff's published rate intervals into canonical half-hour
 * slots before they are stored.
 *
 * The conversion is tariff-aware: Agile publishes 30-minute rows already, so
 * its converter is effectively an identity; standard/variable/fixed/time-of-use
 * tariffs publish a price per block of time, so their converter expands each
 * block into the slots it covers.
 */
fun interface TariffRateConverter {
    fun convert(
        intervals: List<AgilePrice>,
        windowStartMillis: Long,
        windowEndMillis: Long
    ): List<AgilePrice>
}

/** Agile-style tariffs: every input row is already one half-hour slot. */
object HalfHourlyRateConverter : TariffRateConverter {

    override fun convert(
        intervals: List<AgilePrice>,
        windowStartMillis: Long,
        windowEndMillis: Long
    ): List<AgilePrice> {
        // Defensive: if the payload is not the expected shape, expand it so
        // valid prices are still stored instead of being dropped.
        if (!TariffRateConverters.looksHalfHourly(intervals)) {
            return SlotExpander.expand(intervals, windowStartMillis, windowEndMillis)
        }

        val firstSlot = SlotGrid.ceilToSlot(windowStartMillis)
        val bySlot = LinkedHashMap<Long, AgilePrice>()
        for (rate in intervals) {
            val from = rate.validFrom.toEpochMilli()
            if (from < firstSlot || from >= windowEndMillis) continue
            bySlot[from] = AgilePrice(
                validFrom = Instant.ofEpochMilli(from),
                validTo = Instant.ofEpochMilli(from + SlotGrid.SLOT_MILLIS),
                priceExcVat = rate.priceExcVat,
                priceIncVat = rate.priceIncVat,
                tariffCode = rate.tariffCode
            )
        }
        return bySlot.values.sortedBy { it.validFrom }
    }
}

/** Block tariffs (Flexible, Cosy, fixed, Go, Tracker, …). */
object BlockRateConverter : TariffRateConverter {

    override fun convert(
        intervals: List<AgilePrice>,
        windowStartMillis: Long,
        windowEndMillis: Long
    ): List<AgilePrice> =
        SlotExpander.expand(intervals, windowStartMillis, windowEndMillis)
}

/** Fallback for unknown products: infer the shape from the published rows. */
object ShapeDetectingConverter : TariffRateConverter {

    override fun convert(
        intervals: List<AgilePrice>,
        windowStartMillis: Long,
        windowEndMillis: Long
    ): List<AgilePrice> =
        if (TariffRateConverters.looksHalfHourly(intervals)) {
            HalfHourlyRateConverter.convert(intervals, windowStartMillis, windowEndMillis)
        } else {
            BlockRateConverter.convert(intervals, windowStartMillis, windowEndMillis)
        }
}

/**
 * Per-product conversion policy. Known product families are mapped explicitly;
 * anything unknown falls back to shape detection. Block expansion is a safe
 * superset of half-hourly identity — a 30-minute row expands to exactly one
 * slot — so a misclassification cannot corrupt the stored prices.
 */
object TariffRateConverters {

    private val HALF_HOURLY_PREFIXES = listOf("AGILE")

    private val BLOCK_PREFIXES = listOf(
        "VAR",
        "COSY",
        "GO",
        "SILVER",
        "OE-FIX",
        "COSY-FIX",
        "GO-FIX",
        "INTELLI"
    )

    fun forProduct(productCode: String): TariffRateConverter {
        val code = productCode.uppercase(Locale.ROOT)
        return when {
            HALF_HOURLY_PREFIXES.any { code.startsWith(it) } -> HalfHourlyRateConverter
            BLOCK_PREFIXES.any { code.startsWith(it) } -> BlockRateConverter
            else -> ShapeDetectingConverter
        }
    }

    fun forRates(productCode: String?, intervals: List<AgilePrice>): TariffRateConverter =
        if (productCode.isNullOrBlank()) ShapeDetectingConverter else forProduct(productCode)

    /** True when every row is an aligned, exactly-30-minute interval. */
    fun looksHalfHourly(intervals: List<AgilePrice>): Boolean {
        if (intervals.isEmpty()) return false
        return intervals.all { rate ->
            val from = rate.validFrom.toEpochMilli()
            val to = rate.validTo.toEpochMilli()
            SlotGrid.isAligned(from) && to - from == SlotGrid.SLOT_MILLIS
        }
    }
}
