package com.freedom.player.feature.player

import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.settings.LayoutStudioScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w400dp-h850dp-xhdpi")
class LayoutStudioThemeAndUxTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun layoutStudio_rendersInLightThemeWithVisibleSectionAndAddItemControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudioTemplates.init(context)
        val initialConfig = StudioTemplates.clonePillYouTube(context)

        composeRule.setContent {
            FreedomTheme(themeKey = "light") {
                LayoutStudioScreen(
                    initialConfig = initialConfig,
                    onSaveConfig = {},
                    onClose = {},
                    appSettings = AppSettings(appTheme = "light")
                )
            }
        }

        composeRule.onNodeWithText("Layout Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
        composeRule.onNodeWithText("+ Section").assertIsDisplayed()
        composeRule.onNodeWithText("Section Vertical Position").assertIsDisplayed()
        composeRule.onNodeWithText("▲ Up").assertIsDisplayed()
        composeRule.onNodeWithText("▼ Down").assertIsDisplayed()
        composeRule.onNodeWithText("+ Add Item").assertIsDisplayed()

        // Verify + Section opens the New Custom Section modal directly
        composeRule.onNodeWithText("+ Section").performClick()
        assertTrue(
            runCatching {
                composeRule.onNodeWithText("NEW CUSTOM SECTION").assertIsDisplayed()
                true
            }.getOrDefault(false)
        )
    }
}
