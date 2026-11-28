package com.example

import com.example.model.DeviceCategory
import com.example.model.RemoteCommand
import com.example.model.RemoteTab
import com.example.model.TvScreenSimulationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testRemoteCommandProperties() {
        assertEquals("DPAD_UP", RemoteCommand.Up.id)
        assertEquals("Up", RemoteCommand.Up.label)

        assertEquals("DPAD_CENTER", RemoteCommand.Center.id)
        assertEquals("POWER", RemoteCommand.Power.id)
        assertEquals("VOL_UP", RemoteCommand.VolumeUp.id)
        assertEquals("CH_UP", RemoteCommand.ChannelUp.id)

        val appCmd = RemoteCommand.LaunchApp("YouTube", "com.google.android.youtube.tv")
        assertEquals("APP_YouTube", appCmd.id)
        assertEquals("YouTube", appCmd.label)
    }

    @Test
    fun testTvScreenSimulationState() {
        val state = TvScreenSimulationState(
            isPoweredOn = true,
            volumeLevel = 30,
            channelNumber = 5
        )
        assertTrue(state.isPoweredOn)
        assertEquals(30, state.volumeLevel)
        assertEquals(5, state.channelNumber)
    }

    @Test
    fun testRemoteTabs() {
        assertEquals(6, RemoteTab.values().size)
        assertTrue(RemoteTab.values().contains(RemoteTab.TRACKPAD))
    }

    @Test
    fun testAppLanguageSupport() {
        val he = com.example.localization.AppLanguage.fromCode("he")
        val ru = com.example.localization.AppLanguage.fromCode("ru")
        val en = com.example.localization.AppLanguage.fromCode("en")

        assertEquals(com.example.localization.AppLanguage.HEBREW, he)
        assertTrue(he.isRtl)

        assertEquals(com.example.localization.AppLanguage.RUSSIAN, ru)
        assertFalse(ru.isRtl)
        assertEquals("Русский", ru.displayName)

        assertEquals(com.example.localization.AppLanguage.ENGLISH, en)
        assertFalse(en.isRtl)
    }

    @Test
    fun testRussianTranslations() {
        val ruStrings = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.RUSSIAN)
        assertEquals("Пульт", ruStrings.tabNav)
        assertEquals("Трекпад", ruStrings.tabMouse)
        assertEquals("Медиа", ruStrings.tabMedia)
        assertEquals("Цифры", ruStrings.tabKeypad)
        assertEquals("Приложения", ruStrings.tabApps)
        assertEquals("Настройки", ruStrings.tabSetup)
        assertEquals("РУ", ruStrings.quickLanguageBadge)
        assertEquals("Язык и вибро", ruStrings.settingsCatGeneral)
    }

    @Test
    fun testHebrewSettingsCategories() {
        val heStrings = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.HEBREW)
        assertEquals("שפה ורטט", heStrings.settingsCatGeneral)
        assertEquals("תאורה ומראה", heStrings.settingsCatStyle)
        assertEquals("אבחון ובדיקה", heStrings.settingsCatDiagnostics)
    }

    @Test
    fun testThemeModeEnum() {
        assertEquals(com.example.model.ThemeMode.SYSTEM, com.example.model.ThemeMode.fromCode("system"))
        assertEquals(com.example.model.ThemeMode.DARK, com.example.model.ThemeMode.fromCode("dark"))
        assertEquals(com.example.model.ThemeMode.LIGHT, com.example.model.ThemeMode.fromCode("light"))
        assertEquals(com.example.model.ThemeMode.SYSTEM, com.example.model.ThemeMode.fromCode(null))
        assertEquals(com.example.model.ThemeMode.SYSTEM, com.example.model.ThemeMode.fromCode("unknown"))
    }

    @Test
    fun testThemeStrings() {
        val he = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.HEBREW)
        assertEquals("מצב תצוגה", he.themeModeLabel)
        assertEquals("מערכת", he.themeModeSystem)
        assertEquals("מצב כהה", he.themeModeDark)
        assertEquals("מצב בהיר", he.themeModeLight)

        val ru = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.RUSSIAN)
        assertEquals("Тема оформления", ru.themeModeLabel)
        assertEquals("Системная", ru.themeModeSystem)
        assertEquals("Тёмная", ru.themeModeDark)
        assertEquals("Светлая", ru.themeModeLight)

        val en = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.ENGLISH)
        assertEquals("Display Theme", en.themeModeLabel)
        assertEquals("System", en.themeModeSystem)
        assertEquals("Dark Mode", en.themeModeDark)
        assertEquals("Bright Mode", en.themeModeLight)
    }

    @Test
    fun testScanningScreenStrings() {
        val he = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.HEBREW)
        assertEquals("סריקת טלוויזיות ומסכי Android TV", he.scanningTitle)
        assertEquals("בטל", he.cancelPairing)
        assertEquals("סרוק שוב", he.rescan)

        val en = com.example.localization.AppStrings.get(com.example.localization.AppLanguage.ENGLISH)
        assertEquals("Android TV Device Scanner", en.scanningTitle)
        assertEquals("Cancel", en.cancelPairing)
        assertEquals("Rescan", en.rescan)
    }
}

