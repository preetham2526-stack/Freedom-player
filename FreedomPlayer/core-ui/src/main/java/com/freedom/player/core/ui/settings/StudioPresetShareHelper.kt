package com.freedom.player.core.ui.settings

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioPresetHelper
import java.io.File

/**
 * Helper to write and share studio layout presets as JSON files via FileProvider.
 */
object StudioPresetShareHelper {

    fun sharePresetFile(context: Context, preset: NamedStudioPreset) {
        runCatching {
            val safeName = preset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40).ifBlank { "layout" }
            val cacheDir = File(context.cacheDir, "shared_presets").apply { mkdirs() }
            val file = File(cacheDir, "$safeName.json")
            val jsonContent = StudioPresetHelper.exportToJson(preset)
            file.writeText(jsonContent)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Freedom Player Layout: ${preset.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Layout File")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }.onFailure {
            android.widget.Toast.makeText(context, "Failed to share preset file: ${it.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
