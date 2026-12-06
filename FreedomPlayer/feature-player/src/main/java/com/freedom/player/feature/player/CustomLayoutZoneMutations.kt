package com.freedom.player.feature.player

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*


internal fun updateTokenInZone(
    layout: CustomGridLayout,
    zone: String,
    index: Int,
    transform: (CustomLayoutToken) -> CustomLayoutToken
): CustomGridLayout {
    fun updateList(list: List<CustomLayoutToken>): List<CustomLayoutToken> {
        return list.mapIndexed { i, token -> if (i == index) transform(token) else token }
    }
    return when (zone) {
        "headerZone" -> layout.copy(headerZone = updateList(layout.headerZone))
        "leftVerticalStrip" -> layout.copy(leftVerticalStrip = updateList(layout.leftVerticalStrip))
        "rightVerticalStrip" -> layout.copy(rightVerticalStrip = updateList(layout.rightVerticalStrip))
        "toolBubbleZone" -> layout.copy(toolBubbleZone = updateList(layout.toolBubbleZone))
        "belowToolZone" -> layout.copy(belowToolZone = updateList(layout.belowToolZone))
        "centerCanvasZone" -> layout.copy(centerCanvasZone = updateList(layout.centerCanvasZone))
        "aboveProgressZone" -> layout.copy(aboveProgressZone = updateList(layout.aboveProgressZone))
        "bottomTransportZone" -> layout.copy(bottomTransportZone = updateList(layout.bottomTransportZone))
        else -> layout
    }
}


internal fun removeTokenFromZone(
    layout: CustomGridLayout,
    zone: String,
    index: Int
): CustomGridLayout {
    fun removeAt(list: List<CustomLayoutToken>): List<CustomLayoutToken> {
        return list.filterIndexed { i, _ -> i != index }
    }
    return when (zone) {
        "headerZone" -> layout.copy(headerZone = removeAt(layout.headerZone))
        "leftVerticalStrip" -> layout.copy(leftVerticalStrip = removeAt(layout.leftVerticalStrip))
        "rightVerticalStrip" -> layout.copy(rightVerticalStrip = removeAt(layout.rightVerticalStrip))
        "toolBubbleZone" -> layout.copy(toolBubbleZone = removeAt(layout.toolBubbleZone))
        "belowToolZone" -> layout.copy(belowToolZone = removeAt(layout.belowToolZone))
        "centerCanvasZone" -> layout.copy(centerCanvasZone = removeAt(layout.centerCanvasZone))
        "aboveProgressZone" -> layout.copy(aboveProgressZone = removeAt(layout.aboveProgressZone))
        "bottomTransportZone" -> layout.copy(bottomTransportZone = removeAt(layout.bottomTransportZone))
        else -> layout
    }
}


internal fun swapTokensInZone(
    layout: CustomGridLayout,
    zone: String,
    fromIdx: Int,
    toIdx: Int
): CustomGridLayout {
    fun swapList(list: List<CustomLayoutToken>): List<CustomLayoutToken> {
        if (fromIdx !in list.indices || toIdx !in list.indices) return list
        val mutable = list.toMutableList()
        val temp = mutable[fromIdx]
        mutable[fromIdx] = mutable[toIdx]
        mutable[toIdx] = temp
        return mutable
    }
    return when (zone) {
        "headerZone" -> layout.copy(headerZone = swapList(layout.headerZone))
        "leftVerticalStrip" -> layout.copy(leftVerticalStrip = swapList(layout.leftVerticalStrip))
        "rightVerticalStrip" -> layout.copy(rightVerticalStrip = swapList(layout.rightVerticalStrip))
        "toolBubbleZone" -> layout.copy(toolBubbleZone = swapList(layout.toolBubbleZone))
        "belowToolZone" -> layout.copy(belowToolZone = swapList(layout.belowToolZone))
        "centerCanvasZone" -> layout.copy(centerCanvasZone = swapList(layout.centerCanvasZone))
        "aboveProgressZone" -> layout.copy(aboveProgressZone = swapList(layout.aboveProgressZone))
        "bottomTransportZone" -> layout.copy(bottomTransportZone = swapList(layout.bottomTransportZone))
        else -> layout
    }
}


internal fun addTokenToZone(
    layout: CustomGridLayout,
    targetZone: String,
    token: CustomLayoutToken
): CustomGridLayout {
    return when (targetZone) {
        "headerZone" -> layout.copy(headerZone = layout.headerZone + token)
        "leftVerticalStrip" -> layout.copy(leftVerticalStrip = layout.leftVerticalStrip + token)
        "rightVerticalStrip" -> layout.copy(rightVerticalStrip = layout.rightVerticalStrip + token)
        "toolBubbleZone" -> layout.copy(toolBubbleZone = layout.toolBubbleZone + token)
        "belowToolZone" -> layout.copy(belowToolZone = layout.belowToolZone + token)
        "centerCanvasZone" -> layout.copy(centerCanvasZone = layout.centerCanvasZone + token)
        "aboveProgressZone" -> layout.copy(aboveProgressZone = layout.aboveProgressZone + token)
        "bottomTransportZone" -> layout.copy(bottomTransportZone = layout.bottomTransportZone + token)
        else -> layout
    }
}


internal fun getZoneTokens(layout: CustomGridLayout, zone: String): List<CustomLayoutToken> {
    return when (zone) {
        "headerZone" -> layout.headerZone
        "leftVerticalStrip" -> layout.leftVerticalStrip
        "rightVerticalStrip" -> layout.rightVerticalStrip
        "toolBubbleZone" -> layout.toolBubbleZone
        "belowToolZone" -> layout.belowToolZone
        "centerCanvasZone" -> layout.centerCanvasZone
        "aboveProgressZone" -> layout.aboveProgressZone
        "bottomTransportZone" -> layout.bottomTransportZone
        else -> emptyList()
    }
}


internal fun setZoneTokens(layout: CustomGridLayout, zone: String, tokens: List<CustomLayoutToken>): CustomGridLayout {
    return when (zone) {
        "headerZone" -> layout.copy(headerZone = tokens)
        "leftVerticalStrip" -> layout.copy(leftVerticalStrip = tokens)
        "rightVerticalStrip" -> layout.copy(rightVerticalStrip = tokens)
        "toolBubbleZone" -> layout.copy(toolBubbleZone = tokens)
        "belowToolZone" -> layout.copy(belowToolZone = tokens)
        "centerCanvasZone" -> layout.copy(centerCanvasZone = tokens)
        "aboveProgressZone" -> layout.copy(aboveProgressZone = tokens)
        "bottomTransportZone" -> layout.copy(bottomTransportZone = tokens)
        else -> layout
    }
}


internal fun zoneDisplayName(zoneKey: String): String {
    return when (zoneKey) {
        "headerZone" -> "Header"
        "leftVerticalStrip" -> "Left Strip"
        "rightVerticalStrip" -> "Right Strip"
        "toolBubbleZone" -> "Tool Bubbles"
        "belowToolZone" -> "Below Tool"
        "centerCanvasZone" -> "Center Canvas"
        "aboveProgressZone" -> "Above Progress"
        "bottomTransportZone" -> "Bottom Transport"
        else -> zoneKey
    }
}

