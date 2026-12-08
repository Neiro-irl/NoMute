package com.neiro.aftertone.ui.screens

import com.neiro.aftertone.ui.theme.AftertonePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LaunchPreviewPaletteTest {
    @Test
    fun defaultPaletteMatchesTheApprovedPlumAndLilacPreview() {
        assertEquals(AftertonePalette.BURGUNDY_MIST, AftertonePalette.default)
    }

    @Test
    fun userVisibleLegacyPaletteTitleIsNotTheRetiredBrand() {
        assertNotEquals("Aftertone", AftertonePalette.AFTERTONE.title)
    }
}
