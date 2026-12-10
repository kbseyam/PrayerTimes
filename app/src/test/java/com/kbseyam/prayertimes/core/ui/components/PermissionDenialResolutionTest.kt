package com.kbseyam.prayertimes.core.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionDenialResolutionTest {

    @Test
    fun `first explicit denial keeps rationale state and is not permanently denied`() {
        val resolution = resolvePermissionDenial(
            shouldShowRationaleBeforeLaunch = false,
            shouldShowRationaleAfterLaunch = true,
            hasAttemptedWithoutRationaleInSession = false,
        )

        assertFalse(resolution.isPermanentlyDenied)
        assertFalse(resolution.nextHasAttemptedWithoutRationale)
    }

    @Test
    fun `second explicit denial transitioning from rationale true to false is permanently denied`() {
        val resolution = resolvePermissionDenial(
            shouldShowRationaleBeforeLaunch = true,
            shouldShowRationaleAfterLaunch = false,
            hasAttemptedWithoutRationaleInSession = false,
        )

        assertTrue(resolution.isPermanentlyDenied)
        assertTrue(resolution.nextHasAttemptedWithoutRationale)
    }

    @Test
    fun `first prompt dismissal without rationale is not immediately treated as permanently denied`() {
        val resolution = resolvePermissionDenial(
            shouldShowRationaleBeforeLaunch = false,
            shouldShowRationaleAfterLaunch = false,
            hasAttemptedWithoutRationaleInSession = false,
        )

        assertFalse(resolution.isPermanentlyDenied)
        assertTrue(resolution.nextHasAttemptedWithoutRationale)
    }

    @Test
    fun `subsequent denial without rationale after prior attempt resolves as permanently denied`() {
        val resolution = resolvePermissionDenial(
            shouldShowRationaleBeforeLaunch = false,
            shouldShowRationaleAfterLaunch = false,
            hasAttemptedWithoutRationaleInSession = true,
        )

        assertTrue(resolution.isPermanentlyDenied)
        assertTrue(resolution.nextHasAttemptedWithoutRationale)
    }

    @Test
    fun `explicit denial after prior dismissal resets attempted-without-rationale flag`() {
        val resolution = resolvePermissionDenial(
            shouldShowRationaleBeforeLaunch = false,
            shouldShowRationaleAfterLaunch = true,
            hasAttemptedWithoutRationaleInSession = true,
        )

        assertFalse(resolution.isPermanentlyDenied)
        assertFalse(resolution.nextHasAttemptedWithoutRationale)
    }
}
