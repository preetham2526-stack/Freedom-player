package com.freedom.player.core.data

/**
 * Implements the global "Smart Resume" rules:
 *  - if less than ~15s were watched, start from the beginning without asking
 *  - if the saved position is within the last ~30s of the video, treat it as finished
 *    and start from the beginning without asking
 *  - otherwise honor the global resumePlaybackMode (Ask every time / Always resume / Always start over)
 */
object SmartResume {
    const val MIN_WATCHED_MS = 15_000L
    const val NEAR_END_MARGIN_MS = 30_000L

    const val MODE_ASK = "ASK"
    const val MODE_RESUME = "RESUME"
    const val MODE_START_OVER = "START_OVER"

    fun normalizeMode(mode: String?): String = when (mode?.trim()?.uppercase()) {
        MODE_RESUME -> MODE_RESUME
        MODE_START_OVER -> MODE_START_OVER
        else -> MODE_ASK
    }

    sealed class Decision {
        object StartFresh : Decision()
        data class ResumeAutomatically(val watchState: WatchState) : Decision()
        data class Ask(val watchState: WatchState) : Decision()
    }

    fun decide(watchState: WatchState?, resumePlaybackMode: String = MODE_ASK): Decision {
        if (watchState == null) return Decision.StartFresh
        if (watchState.isFinished) return Decision.StartFresh
        if (watchState.positionMs < MIN_WATCHED_MS) return Decision.StartFresh
        if (watchState.durationMs > 0 && watchState.positionMs >= watchState.durationMs - NEAR_END_MARGIN_MS) {
            return Decision.StartFresh
        }
        return when (normalizeMode(resumePlaybackMode)) {
            MODE_RESUME -> Decision.ResumeAutomatically(watchState)
            MODE_START_OVER -> Decision.StartFresh
            else -> Decision.Ask(watchState)
        }
    }
}
