package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizeCitySearchQueryUseCaseTest {

    private val useCase = NormalizeCitySearchQueryUseCase()

    @Test
    fun blankQuery_returnsEmpty() {
        assertEquals("", useCase(""))
        assertEquals("", useCase("   \t  "))
    }

    @Test
    fun onlySpecialFtsCharacters_returnsEmpty() {
        assertEquals("", useCase("\"*():-"))
        assertEquals("", useCase("  ( - : * )  "))
    }

    @Test
    fun arabicCharacters_areNormalizedBeforeAppendingWildcard() {
        assertEquals("الري*", useCase("الري"))
        assertEquals("ابوظبي*", useCase("أبوظبي"))
        assertEquals("اربد*", useCase("إربد"))
        assertEquals("اسفي*", useCase("آسفي"))
        assertEquals("مكه* المكرمه*", useCase("مكة المكرمة"))
        assertEquals("قري*", useCase("قرى"))
    }

    @Test
    fun multiWordAndSpecialChars_sanitizedAndAppendedWithWildcard() {
        assertEquals("New* York*", useCase("New-York"))
        assertEquals("Cairo* EG*", useCase("  Cairo (EG):*\" "))
    }
}
