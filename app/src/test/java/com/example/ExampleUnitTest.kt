package com.example

import com.example.data.model.AppConstants
import com.example.data.model.UserWallet
import com.example.data.model.formatUsd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatUsd_formatsCentsAccurately() {
        assertEquals("$0.00", formatUsd(0L))
        assertEquals("$0.05", formatUsd(5L))
        assertEquals("$5.00", formatUsd(500L))
        assertEquals("$12.50", formatUsd(1250L))
        assertEquals("$0.00", formatUsd(-10L))
    }

    @Test
    fun userWallet_dailyResetAndCheckInHelpersWork() {
        val wallet = UserWallet(
            uid = "u1",
            todayEarnedCents = 150L,
            spinCountToday = 3L,
            lastEarnDate = "2026-11-26",
            lastCheckInDate = "2026-11-26",
            accountStatus = "active"
        )
        assertEquals(150L, wallet.effectiveTodayEarnedCents("2026-11-26"))
        assertEquals(0L, wallet.effectiveTodayEarnedCents("2026-11-27"))
        assertEquals(0L, wallet.effectiveSpinCountToday("2026-11-27"))
        assertTrue(wallet.hasCheckedInToday("2026-11-26"))
        assertFalse(wallet.hasCheckedInToday("2026-11-27"))
        assertTrue(wallet.activeAccount())
        assertEquals(500L, AppConstants.MIN_WITHDRAW_CENTS)
        assertEquals(10L, AppConstants.WELCOME_NO_REFERRAL_CENTS)
        assertEquals(20L, AppConstants.WELCOME_WITH_REFERRAL_CENTS)
    }
}
