package com.chymaster.octopusagiledashboard.domain.tariff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TariffSupportTest {

    @Test
    fun `dual register tariffs are reported unsupported`() {
        assertEquals(
            "Economy 7/10 (dual-register) tariffs are not supported yet",
            TariffSupport.unsupportedReason("VAR-22-11-01", "E-2R-VAR-22-11-01-A")
        )
    }

    @Test
    fun `four rate EV products are reported unsupported`() {
        assertEquals(
            "Four-rate EV tariffs are not supported yet",
            TariffSupport.unsupportedReason(
                "IOG-SMB-VAR-26-11-04",
                "E-1R-IOG-SMB-VAR-26-11-04-A"
            )
        )
        assertTrue(TariffSupport.isFourRateEv("iog-smb-fix-12m-26-11-11"))
    }

    @Test
    fun `ordinary single register tariffs are supported`() {
        assertNull(TariffSupport.unsupportedReason("AGILE-24-10-01", "E-1R-AGILE-24-10-01-L"))
        assertNull(TariffSupport.unsupportedReason("SILVER-23-12-06", "E-1R-SILVER-23-12-06-L"))
        assertNull(TariffSupport.unsupportedReason("INTELLI-VAR-24-10-29", "E-1R-INTELLI-VAR-24-10-29-L"))
        assertNull(TariffSupport.unsupportedReason("SMART-PREPAY-VAR-22-10-22", "E-1R-SMART-PREPAY-VAR-22-10-22-A"))
        assertFalse(TariffSupport.isFourRateEv("INTELLI-VAR-24-10-29"))
    }
}
