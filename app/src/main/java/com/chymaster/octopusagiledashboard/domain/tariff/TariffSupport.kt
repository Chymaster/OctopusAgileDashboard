package com.chymaster.octopusagiledashboard.domain.tariff

import com.chymaster.octopusagiledashboard.core.util.TariffCodes
import java.util.Locale

/**
 * Which published tariff shapes the slot converter can price.
 *
 * Most tariffs publish through `standard-unit-rates`, either as half-hour rows
 * (Agile), multi-hour blocks (Cosy, Go, Flux, Snug, Intelligent), daily blocks
 * (Tracker) or one open-ended period (Flexible, fixed). Those all convert.
 *
 * Two families publish something else and cannot be assigned to half-hour
 * slots without a schedule the public API does not expose:
 *
 * - Economy 7 / dual-register (`E-2R-…`): `standard-unit-rates` is HTTP 400;
 *   day and night rates are open-ended with no register-switching window.
 * - Four-rate EV (the `IOG-SMB` family): the tariff code is `E-1R` but
 *   `standard-unit-rates` returns no rows; it only publishes day, night,
 *   EV-peak and EV-off-peak rates, again with no charging window.
 */
object TariffSupport {

    private val FOUR_RATE_EV_PREFIXES = listOf("IOG-SMB")

    /** A user-facing reason the tariff cannot be priced, or null when it can. */
    fun unsupportedReason(productCode: String, tariffCode: String): String? = when {
        TariffCodes.isDualRegister(tariffCode) ->
            "Economy 7/10 (dual-register) tariffs are not supported yet"
        isFourRateEv(productCode) ->
            "Four-rate EV tariffs are not supported yet"
        else -> null
    }

    /** True for the four-rate EV product family (single-register code, no standard rates). */
    fun isFourRateEv(productCode: String): Boolean {
        val code = productCode.uppercase(Locale.ROOT)
        return FOUR_RATE_EV_PREFIXES.any { code.startsWith(it) }
    }
}
