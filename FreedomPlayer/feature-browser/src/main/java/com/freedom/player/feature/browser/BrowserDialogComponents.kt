@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser
import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.FolderIcon
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Fossify-inspired Sort Dialog.
 */

/**
 * Reusable modal building blocks, selection rows, and formatting utilities.
 */
@Composable
internal fun BaseModalV2(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalFreedomColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(24.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun ModalActionButtonsV2(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmText: String,
    confirmColor: Color? = null
) {
    val colors = LocalFreedomColors.current
    val finalConfirmColor = confirmColor ?: colors.accent

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .clickable(onClick = onCancel)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            BasicText(
                text = "Cancel",
                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(finalConfirmColor)
                .clickable(onClick = onConfirm)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
            BasicText(
                text = confirmText,
                style = TextStyle(color = contrastTextOn(finalConfirmColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
internal fun RadioRowV2(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (selected) colors.accent else colors.textSecondary.copy(alpha = 0.6f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colors.accent, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.text,
                fontSize = 14.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
internal fun CheckboxRowV2(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 1.5.dp,
                    color = if (checked) colors.accent else colors.textSecondary.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(4.dp)
                )
                .background(
                    if (checked) colors.accent else Color.Transparent,
                    shape = RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                BasicText(
                    text = "✓",
                    style = TextStyle(
                        color = contrastTextOn(colors.accent),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.text,
                fontSize = 14.5.sp,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
internal fun PropertyItemV2(label: String, value: String) {
    val colors = LocalFreedomColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        BasicText(
            text = label,
            style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp)
        )
        BasicText(
            text = value,
            style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Normal),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun EmptyStateV2(message: String) {
    val colors = LocalFreedomColors.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FolderIcon(color = colors.textSecondary.copy(alpha = 0.4f), modifier = Modifier.size(56.dp, 40.dp))
            Spacer(modifier = Modifier.height(12.dp))
            BasicText(
                text = message,
                style = TextStyle(color = colors.textSecondary, fontSize = 15.sp)
            )
        }
    }
}

@Composable
internal fun SortIconV2(
    color: Color,
    size: Dp = 20.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .touchTarget()
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = 1.9f.dp.toPx()
            drawLine(color, Offset(0f, h * 0.20f), Offset(w, h * 0.20f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(0f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(0f, h * 0.80f), Offset(w * 0.36f, h * 0.80f), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

internal fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

internal fun formatDuration(millis: Long): String {
    if (millis <= 0) return ""
    val totalSec = millis / 1000
    val sec = totalSec % 60
    val min = (totalSec / 60) % 60
    val hrs = totalSec / 3600
    return if (hrs > 0) {
        String.format("%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format("%02d:%02d", min, sec)
    }
}

internal fun formatDateDaily(dateMs: Long): String {
    if (dateMs <= 0) return "Unknown date"
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = dateMs }
    return when {
        now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR) -> "Today"
        now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
        now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) -> SimpleDateFormat("MMMM d", Locale.getDefault()).format(Date(dateMs))
        else -> SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(dateMs))
    }
}

internal fun formatDateMonthly(dateMs: Long): String {
    if (dateMs <= 0) return "Unknown date"
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(dateMs))
}


internal fun shareVideos(context: android.content.Context, videos: List<MediaFile>) {
    if (videos.isEmpty()) return
    val uris = ArrayList(videos.map { it.uri })
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "video/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
    }.apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share video"))
}

internal fun openVideoWith(context: android.content.Context, video: MediaFile) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(video.uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
    } catch (e: Exception) {
        android.util.Log.w("BrowserDialogs", "Cannot open video via external intent: ${video.uri}", e)
        Toast.makeText(context, "Cannot open: ${e.localizedMessage ?: "No compatible application"}", Toast.LENGTH_SHORT).show()
    }
}

