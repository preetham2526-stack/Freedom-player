@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import com.freedom.player.core.ui.getFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.freedom.player.core.data.AudioEqualizerPresets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.FolderIcon
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/**
 * Fossify-inspired Sort Dialog.
 */

/**
 * Feature and preference dialogs: Mark As, Theme Picker, Equalizer, Network Stream, Help, FCast, All Files Access.
 */
enum class MarkAsOption {
    Finished,
    New,
    LastPlayed,
    None
}

/**
 * Mark As... Dialog for batch updating watch state.
 */
@Composable
internal fun MarkAsDialogV2(
    onDismiss: () -> Unit,
    onApply: (MarkAsOption) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedOption by remember { mutableStateOf(MarkAsOption.Finished) }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Mark as...",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RadioRowV2("Mark as finished", selectedOption == MarkAsOption.Finished) { selectedOption = MarkAsOption.Finished }
        RadioRowV2("Mark as new", selectedOption == MarkAsOption.New) { selectedOption = MarkAsOption.New }
        RadioRowV2("Mark as last played", selectedOption == MarkAsOption.LastPlayed) { selectedOption = MarkAsOption.LastPlayed }
        RadioRowV2("None (Clear watch state)", selectedOption == MarkAsOption.None) { selectedOption = MarkAsOption.None }

        Spacer(modifier = Modifier.height(16.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = { onApply(selectedOption) },
            confirmText = "Apply"
        )
    }
}

/**
 * Theme Picker Dialog.
 */
@Composable
internal fun ThemePickerDialogV2(
    currentTheme: String,
    onDismiss: () -> Unit,
    onSelectTheme: (String) -> Unit
) {
    val colors = LocalFreedomColors.current
    val themes = listOf(
        "dark" to "Cinema Dark (Default)",
        "oled" to "Pure OLED Black",
        "charcoal" to "Studio Charcoal",
        "warm" to "Warm Sepia",
        "light" to "Clean Light"
    )
    val normalizedCurrent = when (currentTheme.lowercase()) {
        "oled" -> "oled"
        "charcoal", "deus", "jellybeans" -> "charcoal"
        "warm", "gruvbox", "solarized", "gotham" -> "warm"
        "light" -> "light"
        else -> "dark"
    }
    var selected by remember { mutableStateOf(normalizedCurrent) }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "App Theme & Palette",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
        ) {
            themes.forEach { (key, label) ->
                val themeCol = getFreedomColors(key)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            selected = key
                            onSelectTheme(key)
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(themeCol.background)
                            .border(1.5.dp, themeCol.accent, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (selected == key) colors.accent else colors.text,
                            fontSize = 15.sp,
                            fontWeight = if (selected == key) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (selected == key) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            drawCircle(color = colors.accent, radius = size.minDimension / 2)
                            drawCircle(color = Color.White, radius = size.minDimension / 4)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable { onDismiss() }
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                BasicText(text = "Done", style = TextStyle(color = contrastTextOn(colors.accent), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Equalizer Sound Presets Dialog.
 */
@Composable
internal fun EqualizerDialogV2(
    libraryStore: MediaLibraryStore,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()
    val presets = AudioEqualizerPresets.ALL_PRESETS
    var currentPreset by remember { mutableStateOf("Flat") }
    var currentGains by remember { mutableStateOf(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val p = libraryStore.getEqualizerPreset()
            val g = libraryStore.getEqualizerGainsSync()
            withContext(Dispatchers.Main) {
                currentPreset = p
                currentGains = g
            }
        }
    }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Equalizer Presets",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        presets.forEach { preset ->
            RadioRowV2(preset, currentPreset == preset) {
                currentPreset = preset
                val newGains = AudioEqualizerPresets.getGainsForPreset(preset, currentGains)
                currentGains = newGains
                scope.launch(Dispatchers.IO) {
                    libraryStore.saveEqualizerState(preset, newGains)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.playerAccent.copy(alpha = 0.18f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                BasicText(text = "Done", style = TextStyle(color = colors.playerAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Network Stream URL Dialog with paste & play.
 */
@Composable
internal fun NetworkStreamDialogV2(
    onDismiss: () -> Unit,
    onPlayStream: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    var urlText by remember { mutableStateOf("") }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Network Stream",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(6.dp))

        BasicText(
            text = "Enter HTTP, HLS (.m3u8), or RTSP streaming link",
            style = TextStyle(color = colors.textSecondary, fontSize = 12.sp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.background)
                .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            BasicTextField(
                value = urlText,
                onValueChange = { urlText = it },
                singleLine = true,
                textStyle = TextStyle(color = colors.text, fontSize = 13.5.sp),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                        if (!clip.isNullOrBlank()) {
                            urlText = clip.trim()
                        } else {
                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText(
                    text = "Paste from clipboard",
                    style = TextStyle(color = colors.playerAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = {
                if (urlText.isNotBlank()) {
                    onPlayStream(urlText.trim())
                } else {
                    Toast.makeText(context, "Please enter a stream URL", Toast.LENGTH_SHORT).show()
                }
            },
            confirmText = "Play"
        )
    }
}

/**
 * Help & Gestures Shortcuts Guide Dialog.
 */
@Composable
internal fun HelpDialogV2(onDismiss: () -> Unit) {
    val colors = LocalFreedomColors.current
    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Help & Shortcuts",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .height(300.dp)
        ) {
            HelpSectionItem("Left Screen Swipe", "Slide vertically on left side to adjust screen brightness.")
            HelpSectionItem("Right Screen Swipe", "Slide vertically on right side to adjust audio volume.")
            HelpSectionItem("Double Tap Seek", "Double tap left/right to seek (configurable: 3s, 5s default, 10s in Settings).")
            HelpSectionItem("Press & Hold 2x", "Press and hold video canvas to accelerate playback to 2x speed.")
            HelpSectionItem("Aspect Ratio Engine", "Tap bottom-right icon to cycle 7 aspect modes (Fit, Crop, Stretch, 100%, 16:9, 4:3, 21:9); long-press for visual selector modal.")
            HelpSectionItem("Left Edge Swipe", "Swipe inward from left edge in Root or inside Folders to open the menu drawer.")
            HelpSectionItem("Subtitle Side Panel", "Slide open subtitle track and delay configuration panel in landscape.")
            HelpSectionItem("Wireless Casting", "Tap Cast icon in player header to stream over FCast or pair via QR code.")
            HelpSectionItem("Lock Controls", "Tap Lock icon on player bottom-left to prevent accidental touches.")
            HelpSectionItem("Chapters & Bookmarks", "Visual notches on seekbar for chapters; definite amber yellow blocks for bookmarks.")
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.playerAccent.copy(alpha = 0.18f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                BasicText(text = "Got it", style = TextStyle(color = colors.playerAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
internal fun HelpSectionItem(title: String, description: String) {
    val colors = LocalFreedomColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        BasicText(
            text = title,
            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
        BasicText(
            text = description,
            style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp)
        )
    }
}

/**
 * FCast info dialog shown from the hamburger menu.
 * Casting is initiated from inside the player — guides user there.
 */
@Composable
internal fun FCastDialogV2(onDismiss: () -> Unit) {
    val colors = LocalFreedomColors.current
    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "FCast — Cast to Device",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))

        BasicText(
            text = "FreedomPlayer supports FCast for wireless media streaming to other devices on your local Wi-Fi network.",
            style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 16.sp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceContainer)
                .padding(14.dp)
        ) {
            Column {
                BasicText(
                    text = "How to cast:",
                    style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "1. Open a video in the player\n2. Tap the ⋮ menu → Tools → Cast to device\n3. Select your FCast receiver from the list",
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                BasicText(
                    text = "Receiver port: 46899",
                    style = TextStyle(color = FreedomPalette.SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.playerAccent.copy(alpha = 0.18f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                BasicText(text = "Got it", style = TextStyle(color = colors.playerAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}


@Composable
internal fun AllFilesPermissionDialog(
    onDismiss: () -> Unit,
    onGrant: () -> Unit
) {
    val colors = LocalFreedomColors.current
    BaseModalV2(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.playerAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                FolderIcon(color = colors.playerAccent, modifier = Modifier.size(22.dp, 16.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            BasicText(
                text = "All Files Access Required",
                style = TextStyle(
                    color = colors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        BasicText(
            text = "To copy, move, rename, delete videos and create folders anywhere on your device, Freedom Player requires All Files Access permission in Android Settings.\n\nTap Grant to enable 'Allow access to manage all files' for Freedom Player.",
            style = TextStyle(
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BasicText(
                    text = "Not Now",
                    style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.playerAccent)
                    .clickable { onGrant() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                BasicText(
                    text = "Grant Permission",
                    style = TextStyle(
                        color = contrastTextOn(colors.playerAccent),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

