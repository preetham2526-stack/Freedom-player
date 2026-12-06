package com.freedom.player.feature.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi
import com.freedom.player.core.ui.R

object PipHelper {
    const val ACTION_PIP_PLAY_PAUSE = "com.freedom.player.PIP_PLAY_PAUSE"
    const val ACTION_PIP_SEEK_BACK = "com.freedom.player.PIP_SEEK_BACK"
    const val ACTION_PIP_SEEK_FORWARD = "com.freedom.player.PIP_SEEK_FORWARD"

    @RequiresApi(Build.VERSION_CODES.O)
    fun buildPipParams(context: Context, isPlaying: Boolean, aspectRatio: Float?): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()

        // Seek Back (-5s)
        val backIntent = Intent(ACTION_PIP_SEEK_BACK).setPackage(context.packageName)
        val backPendingIntent = PendingIntent.getBroadcast(
            context, 101, backIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val backAction = RemoteAction(
            Icon.createWithResource(context, R.drawable.ic_m3_prev),
            "-5s",
            "-5s",
            backPendingIntent
        )

        // Play / Pause
        val playPauseIntent = Intent(ACTION_PIP_PLAY_PAUSE).setPackage(context.packageName)
        val playPausePendingIntent = PendingIntent.getBroadcast(
            context, 102, playPauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val iconRes = if (isPlaying) R.drawable.ic_m3_pause else R.drawable.ic_m3_play
        val title = if (isPlaying) "Pause" else "Play"
        val playPauseAction = RemoteAction(
            Icon.createWithResource(context, iconRes),
            title,
            title,
            playPausePendingIntent
        )

        // Seek Forward (+5s)
        val forwardIntent = Intent(ACTION_PIP_SEEK_FORWARD).setPackage(context.packageName)
        val forwardPendingIntent = PendingIntent.getBroadcast(
            context, 103, forwardIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val forwardAction = RemoteAction(
            Icon.createWithResource(context, R.drawable.ic_m3_next),
            "+5s",
            "+5s",
            forwardPendingIntent
        )

        builder.setActions(listOf(backAction, playPauseAction, forwardAction))

        // Clamped aspect ratio between 1:2.39 (0.4184f) and 2.39:1 (2.39f) per Android PiP requirements
        if (aspectRatio != null && aspectRatio > 0f) {
            val clamped = aspectRatio.coerceIn(0.41841f, 2.39f)
            val num = (clamped * 1000).toInt()
            builder.setAspectRatio(Rational(num, 1000))
        }

        return builder.build()
    }

    fun enterPip(activity: Activity?, isPlaying: Boolean, aspectRatio: Float?) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val params = buildPipParams(activity, isPlaying, aspectRatio)
        runCatching { activity.enterPictureInPictureMode(params) }
    }

    fun updatePipActions(activity: Activity?, isPlaying: Boolean, aspectRatio: Float?) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (activity.isInPictureInPictureMode) {
            val params = buildPipParams(activity, isPlaying, aspectRatio)
            runCatching { activity.setPictureInPictureParams(params) }
        }
    }
}
