package com.freedom.player.core.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.DrawableRes
import com.freedom.player.core.ui.R

data class AppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val aliasName: String,
    @DrawableRes val previewResId: Int
)

object AppIconManager {
    val icons: List<AppIconOption> = listOf(
        AppIconOption(
            id = "gold",
            title = "Golden Bow",
            subtitle = "Luminous amber-gold recurve bow with radiant play arrowhead",
            badge = "DEFAULT",
            aliasName = "com.freedom.player.MainActivityGold",
            previewResId = R.drawable.ic_app_icon_gold_preview
        ),
        AppIconOption(
            id = "silver",
            title = "Silver Bow",
            subtitle = "Sleek silver recurve bow with vibrant orange arrowhead",
            badge = "PLATINUM",
            aliasName = "com.freedom.player.MainActivitySilver",
            previewResId = R.drawable.ic_app_icon_silver_preview
        ),
        AppIconOption(
            id = "classic_bow",
            title = "Classic Bow",
            subtitle = "Modern recurve bow launching a luminous play arrowhead",
            badge = "CLASSIC",
            aliasName = "com.freedom.player.MainActivityBow",
            previewResId = R.drawable.ic_app_icon_bow_preview
        ),
        AppIconOption(
            id = "falcon",
            title = "Freedom Falcon",
            subtitle = "Swept-back aerodynamic wings propelling forward play core",
            badge = "FLIGHT",
            aliasName = "com.freedom.player.MainActivityFalcon",
            previewResId = R.drawable.ic_app_icon_falcon_preview
        ),
        AppIconOption(
            id = "prism",
            title = "Cinema Prism",
            subtitle = "Cinematic camera lens aperture encircling illuminated play core",
            badge = "CINEMA",
            aliasName = "com.freedom.player.MainActivityPrism",
            previewResId = R.drawable.ic_app_icon_prism_preview
        ),
        AppIconOption(
            id = "geometric",
            title = "Geometric Freedom",
            subtitle = "Pure Bauhaus minimalism: titanium glyph breaking free",
            badge = "MINIMAL",
            aliasName = "com.freedom.player.MainActivityGeometric",
            previewResId = R.drawable.ic_app_icon_geometric_preview
        ),
        AppIconOption(
            id = "pulse",
            title = "Cyber Pulse",
            subtitle = "High-tech audio/video pulse waves accelerating forward",
            badge = "SYNTHWAVE",
            aliasName = "com.freedom.player.MainActivityPulse",
            previewResId = R.drawable.ic_app_icon_pulse_preview
        )
    )

    fun getIconById(id: String): AppIconOption {
        return icons.firstOrNull { it.id == id } ?: icons.first()
    }

    fun applyAppIcon(context: Context, targetId: String): Boolean {
        val targetIcon = getIconById(targetId)
        val pm = context.packageManager
        val packageName = context.packageName

        return try {
            for (icon in icons) {
                val componentName = ComponentName(packageName, icon.aliasName)
                val newState = if (icon.id == targetIcon.id) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    componentName,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        } catch (e: Exception) {
            Log.e("AppIconManager", "Failed to switch dynamic app icon to ${targetIcon.aliasName}", e)
            false
        }
    }
}
