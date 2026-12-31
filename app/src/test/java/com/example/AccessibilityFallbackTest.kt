package com.example

import com.example.data.AccessibilityMode
import com.example.data.AccessibilityStatusResolver
import com.example.data.FallbackActionFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityFallbackTest {

    @Test
    fun resolvesActiveWhenConnected() {
        val state = AccessibilityStatusResolver.resolve(
            isConnected = true,
            isEnabledInSettings = true,
            preferFallbackMode = true,
            sdkInt = 34,
        )
        assertEquals(AccessibilityMode.ACTIVE, state.mode)
        assertTrue(state.canUseOverlay)
        assertTrue(state.supportsRestrictedSettingsUnlock)
    }

    @Test
    fun resolvesEnabledNotBoundWhenSystemRestrictsService() {
        val state = AccessibilityStatusResolver.resolve(
            isConnected = false,
            isEnabledInSettings = true,
            preferFallbackMode = false,
            sdkInt = 34,
        )
        assertEquals(AccessibilityMode.ENABLED_NOT_BOUND, state.mode)
        assertFalse(state.canUseOverlay)
        assertTrue(state.summaryMessage.contains("baterai", ignoreCase = true))
    }

    @Test
    fun resolvesUserDeclinedWhenPreferFallbackIsTrue() {
        val state = AccessibilityStatusResolver.resolve(
            isConnected = false,
            isEnabledInSettings = false,
            preferFallbackMode = true,
            sdkInt = 33,
        )
        assertEquals(AccessibilityMode.USER_DECLINED, state.mode)
        assertFalse(state.canUseOverlay)
        assertEquals("MODE FALLBACK", state.mode.badgeLabel)
    }

    @Test
    fun resolvesRestrictedOrDisabledOnFreshState() {
        val state32 = AccessibilityStatusResolver.resolve(
            isConnected = false,
            isEnabledInSettings = false,
            preferFallbackMode = false,
            sdkInt = 32,
        )
        assertEquals(AccessibilityMode.RESTRICTED_OR_DISABLED, state32.mode)
        assertFalse(state32.supportsRestrictedSettingsUnlock)

        val failure = FallbackActionFailure("Scan Layar", "FLAG_SECURE", "Dialihkan ke Photo Picker.")
        val state34 = AccessibilityStatusResolver.resolve(
            isConnected = false,
            isEnabledInSettings = false,
            preferFallbackMode = false,
            sdkInt = 34,
            lastActionFailure = failure,
        )
        assertTrue(state34.supportsRestrictedSettingsUnlock)
        assertEquals(failure, state34.lastActionFailure)
        assertTrue(state34.summaryMessage.contains("Setelan Terbatas"))
    }

    @Test
    fun fallbackNoticesExplainExactCause() {
        assertTrue(
            AccessibilityStatusResolver.fallbackNoticeFor("Game", AccessibilityMode.ENABLED_NOT_BOUND)
                .contains("dibatasi sistem"),
        )
        assertTrue(
            AccessibilityStatusResolver.fallbackNoticeFor("Game", AccessibilityMode.USER_DECLINED)
                .contains("Mode cadangan"),
        )
        assertTrue(
            AccessibilityStatusResolver.fallbackNoticeFor("Game", AccessibilityMode.RESTRICTED_OR_DISABLED)
                .contains("tidak aktif"),
        )
        assertTrue(
            AccessibilityStatusResolver.fallbackNoticeFor("Game", AccessibilityMode.ACTIVE)
                .contains("tidak tersedia"),
        )
    }
}
