package com.freedom.player.feature.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.SettingsBackupManager
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.data.WatchState
import kotlinx.coroutines.runBlocking
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.settings.MorpheSettingsBackupDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w400dp-h850dp-xhdpi")
class SettingsBackupDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backupManager_handlesSpecialFloatAndSummarizesCounts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudioTemplates.init(context)
        val presets = StudioTemplates.FACTORY_PRESETS.map { meta ->
            NamedStudioPreset(
                name = meta.name,
                config = StudioTemplates.loadFactoryPreset(meta.name, context)
            )
        }
        val settings = AppSettings(
            customStudioLayout = presets.first().config,
            savedStudioPresets = presets
        )

        val exported = SettingsBackupManager.exportToJson(
            settings = settings,
            playerBrightness = Float.NaN,
            quickSettingsJson = """{"autoPlay":true}"""
        )
        val imported = SettingsBackupManager.importFromJson(exported).getOrThrow()
        val summary = SettingsBackupManager.summarize(imported, exported.toByteArray(Charsets.UTF_8).size)

        assertEquals(2, summary.schemaVersion)
        assertEquals(presets.size, summary.presetCount)
        assertTrue(summary.hasQuickSettings)
        assertEquals("""{"autoPlay":true}""", imported.quickSettingsJson)
        assertTrue(summary.sizeBytes > 1000)
    }

    @Test
    fun restoreWatchStates_filtersNetworkPathsAndUpdatesFlow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = MediaLibraryStore(context)

        store.restoreWatchStates(
            mapOf(
                "/storage/emulated/0/Movies/local.mp4" to WatchState(positionMs = 1234L, durationMs = 5000L),
                "smb://192.168.1.10/share/secret.mp4" to WatchState(positionMs = 999L, durationMs = 2000L),
                "http://192.168.1.10:8080/stream.mkv" to WatchState(positionMs = 555L, durationMs = 1000L)
            )
        )

        val emitted = MediaLibraryStore.globalWatchStatesFlow.value
        assertEquals(1, emitted.size)
        assertTrue(emitted.containsKey("/storage/emulated/0/Movies/local.mp4"))
    }

    @Test
    fun backupDialog_opensWithPresetsAndRestoresFromManualPaste() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudioTemplates.init(context)
        val presets = StudioTemplates.FACTORY_PRESETS.map { meta ->
            NamedStudioPreset(
                name = meta.name,
                config = StudioTemplates.loadFactoryPreset(meta.name, context)
            )
        }
        val currentSettings = AppSettings(
            customStudioLayout = presets.first().config,
            savedStudioPresets = presets
        )
        val restorePayloadJson = SettingsBackupManager.exportToJson(
            AppSettings(controlsTimeoutSeconds = 9)
        )

        var appliedSettings: AppSettings? = null
        var dismissed = false

        composeRule.setContent {
            FreedomTheme(themeKey = "obsidian_gold") {
                MorpheSettingsBackupDialog(
                    currentSettings = currentSettings,
                    store = null,
                    onApplySettings = { appliedSettings = it },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithText("Backup & Restore").assertIsDisplayed()
        composeRule.onNodeWithText("Export File").assertIsDisplayed()
        composeRule.onNodeWithText("Import File").assertIsDisplayed()
        composeRule.onNodeWithText("Include Bookmarks").assertIsDisplayed()
        composeRule.onNodeWithText("Include Watch History").assertIsDisplayed()

        // Tapping Apply & Restore without staged import should show guidance instead of crashing
        composeRule.onNodeWithText("APPLY & RESTORE").performClick()
        composeRule.onNodeWithText("Import a file or paste JSON first").assertIsDisplayed()

        // Put full Schema v2 JSON on clipboard, tap Paste JSON, and Apply & Restore
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("backup", restorePayloadJson))
        composeRule.onNodeWithText("Paste JSON").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            runCatching {
                composeRule.onNodeWithText("Clipboard validated. Tap 'Apply & Restore' to commit.")
                    .assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("APPLY & RESTORE").performClick()

        composeRule.waitUntil(timeoutMillis = 5000) { appliedSettings != null && dismissed }
        assertNotNull(appliedSettings)
        assertEquals(9, appliedSettings?.controlsTimeoutSeconds)
    }
}
