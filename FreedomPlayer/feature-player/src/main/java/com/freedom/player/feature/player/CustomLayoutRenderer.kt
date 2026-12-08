package com.freedom.player.feature.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*


/**
 * Mode 5 Runtime Renderer & In-Situ Customizer for Landscape Player.
 * Renders the 8-Zone Grid conforming to the Customizable Layout Engine specification.
 */
@Composable
fun CustomLandscapeGridChrome(
    state: PlayerState,
    onBack: () -> Unit,
    latchedBars: PaddingValues,
    onSwitchToPortrait: () -> Unit,
    onSaveLayout: (CustomGridLayout) -> Unit
) {
    val layout = remember(state.customLandscapeLayout) {
        (state.customLandscapeLayout ?: CustomLayoutDefaults.createLandscapeA()).withEnforcedIndestructibleTokens()
    }
    var workingLayout by remember(layout) { mutableStateOf(layout) }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val clearance = rememberLandscapeEdgeClearance(includeNavBar = state.showNavBarInPlayer)

    val detectedStartDp = with(density) { clearance.startPx.toDp() }
    val detectedEndDp = with(density) { clearance.endPx.toDp() }

    val safeNavStartDp = if (detectedStartDp > 10.dp) detectedStartDp else 0.dp
    val safeNavEndDp = if (detectedEndDp > 10.dp) detectedEndDp else 0.dp

    val startMargin by animateDpAsState(
        targetValue = if (safeNavStartDp > 0.dp) (safeNavStartDp + 14.dp) else 24.dp,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "customLandscapeStartMargin"
    )

    val endMargin by animateDpAsState(
        targetValue = if (state.isLandscapeSidebarOpen) 16.dp else if (safeNavEndDp > 0.dp) (safeNavEndDp + 10.dp) else 16.dp,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "customLandscapeEndMargin"
    )

    // Measure side strip widths: Zone 7 (Left) and Zone 8 (Right)
    val hasLeftStrip = workingLayout.leftVerticalStrip.isNotEmpty()
    val hasRightStrip = workingLayout.rightVerticalStrip.isNotEmpty()

    val isGlass = workingLayout.headerButtonStyle == "glass"
    val backgroundAlpha = if (state.isEditMode && state.activeWorkbenchZone != null) 0.04f else 1.0f

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(backgroundAlpha)
                .padding(
                    start = startMargin,
                    end = endMargin,
                    top = 10.dp,
                    bottom = 4.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ================= ZONE 1: HEADER ZONE =================
            ZoneContainer(
                name = "Zone 1: Header",
                zoneKey = "headerZone",
                isEditMode = state.isEditMode,
                isSelected = state.selectedEditZone == "headerZone",
                isEmpty = workingLayout.headerZone.isEmpty(),
                onSelect = {
                    state.selectedEditZone = "headerZone"
                    state.activeWorkbenchZone = "headerZone"
                    state.selectedEditTokenIndex = -1
                },
                onAddClick = {
                    state.selectedEditZone = "headerZone"
                    state.activeWorkbenchZone = "headerZone"
                    state.selectedEditTokenIndex = -1
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                CustomHeaderZone(
                    tokens = workingLayout.headerZone,
                    isGlass = isGlass,
                    state = state,
                    onBack = onBack,
                    isEditMode = state.isEditMode,
                    onTokenClick = { idx ->
                        state.selectedEditZone = "headerZone"
                        state.activeWorkbenchZone = "headerZone"
                        state.selectedEditTokenIndex = idx
                    }
                )
            }

            // ================= MIDDLE CONTAINER (Between Top & Bottom) =================
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ZONE 7: Left Vertical Strip (Stack Bottom-to-Top)
                if (hasLeftStrip || state.isEditMode) {
                    ZoneContainer(
                        name = "Zone 7: Left Strip",
                        zoneKey = "leftVerticalStrip",
                        isEditMode = state.isEditMode,
                        isSelected = state.selectedEditZone == "leftVerticalStrip",
                        isEmpty = workingLayout.leftVerticalStrip.isEmpty(),
                        onSelect = {
                            state.selectedEditZone = "leftVerticalStrip"
                            state.activeWorkbenchZone = "leftVerticalStrip"
                            state.selectedEditTokenIndex = -1
                        },
                        onAddClick = {
                            state.selectedEditZone = "leftVerticalStrip"
                            state.activeWorkbenchZone = "leftVerticalStrip"
                            state.selectedEditTokenIndex = -1
                        },
                        modifier = Modifier
                            .width(if (workingLayout.leftVerticalStrip.isNotEmpty() || !state.isEditMode) 58.dp else 100.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            workingLayout.leftVerticalStrip.reversed().forEachIndexed { revIdx, token ->
                                val origIdx = workingLayout.leftVerticalStrip.size - 1 - revIdx
                                RenderActionToken(
                                    token = token,
                                    state = state,
                                    isGlass = isGlass,
                                    onBack = onBack,
                                    onRotate = onSwitchToPortrait,
                                    isEditMode = state.isEditMode,
                                    onClick = {
                                        if (state.isEditMode) {
                                            state.selectedEditZone = "leftVerticalStrip"
                                            state.activeWorkbenchZone = "leftVerticalStrip"
                                            state.selectedEditTokenIndex = origIdx
                                        }
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                // Intermediate Horizontal Stack (Zones 2, 3, 4, 5)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // ZONE 2: Tool Bubble Zone
                    if (workingLayout.toolBubbleZone.isNotEmpty() || state.isEditMode) {
                        ZoneContainer(
                            name = "Zone 2: Tool Bubbles",
                            zoneKey = "toolBubbleZone",
                            isEditMode = state.isEditMode,
                            isSelected = state.selectedEditZone == "toolBubbleZone",
                            isEmpty = workingLayout.toolBubbleZone.isEmpty(),
                            onSelect = {
                                state.selectedEditZone = "toolBubbleZone"
                                state.activeWorkbenchZone = "toolBubbleZone"
                                state.selectedEditTokenIndex = -1
                            },
                            onAddClick = {
                                state.selectedEditZone = "toolBubbleZone"
                                state.activeWorkbenchZone = "toolBubbleZone"
                                state.selectedEditTokenIndex = -1
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                workingLayout.toolBubbleZone.forEachIndexed { idx, token ->
                                    RenderActionToken(
                                        token = token,
                                        state = state,
                                        isGlass = isGlass,
                                        onBack = onBack,
                                        onRotate = onSwitchToPortrait,
                                        isEditMode = state.isEditMode,
                                        onClick = {
                                            if (state.isEditMode) {
                                                state.selectedEditZone = "toolBubbleZone"
                                                state.activeWorkbenchZone = "toolBubbleZone"
                                                state.selectedEditTokenIndex = idx
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(0.dp))
                    }

                    // ZONE 3: Below-Tool Zone (Latent: collapses to 0dp when empty)
                    if (workingLayout.belowToolZone.isNotEmpty() || state.isEditMode) {
                        ZoneContainer(
                            name = "Zone 3: Below-Tool",
                            zoneKey = "belowToolZone",
                            isEditMode = state.isEditMode,
                            isSelected = state.selectedEditZone == "belowToolZone",
                            isEmpty = workingLayout.belowToolZone.isEmpty(),
                            onSelect = {
                                state.selectedEditZone = "belowToolZone"
                                state.activeWorkbenchZone = "belowToolZone"
                                state.selectedEditTokenIndex = -1
                            },
                            onAddClick = {
                                state.selectedEditZone = "belowToolZone"
                                state.activeWorkbenchZone = "belowToolZone"
                                state.selectedEditTokenIndex = -1
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                workingLayout.belowToolZone.forEachIndexed { idx, token ->
                                    RenderActionToken(
                                        token = token,
                                        state = state,
                                        isGlass = isGlass,
                                        onBack = onBack,
                                        onRotate = onSwitchToPortrait,
                                        isEditMode = state.isEditMode,
                                        onClick = {
                                            if (state.isEditMode) {
                                                state.selectedEditZone = "belowToolZone"
                                                state.activeWorkbenchZone = "belowToolZone"
                                                state.selectedEditTokenIndex = idx
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // ZONE 4: Central Canvas Zone (Trimmed & Touch-Transparent Parent!)
                    if (workingLayout.centerCanvasZone.isNotEmpty() || state.isEditMode) {
                        ZoneContainer(
                            name = "Zone 4: Center Canvas",
                            zoneKey = "centerCanvasZone",
                            isEditMode = state.isEditMode,
                            isSelected = state.selectedEditZone == "centerCanvasZone",
                            isEmpty = workingLayout.centerCanvasZone.isEmpty(),
                            onSelect = {
                                state.selectedEditZone = "centerCanvasZone"
                                state.activeWorkbenchZone = "centerCanvasZone"
                                state.selectedEditTokenIndex = -1
                            },
                            onAddClick = {
                                state.selectedEditZone = "centerCanvasZone"
                                state.activeWorkbenchZone = "centerCanvasZone"
                                state.selectedEditTokenIndex = -1
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Parent Box has ZERO touch interception so volume/brightness swipes pass through cleanly!
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    workingLayout.centerCanvasZone.forEachIndexed { idx, token ->
                                        RenderActionToken(
                                            token = token,
                                            state = state,
                                            isGlass = isGlass,
                                            onBack = onBack,
                                            onRotate = onSwitchToPortrait,
                                            isEditMode = state.isEditMode,
                                            onClick = {
                                                if (state.isEditMode) {
                                                    state.selectedEditZone = "centerCanvasZone"
                                                    state.activeWorkbenchZone = "centerCanvasZone"
                                                    state.selectedEditTokenIndex = idx
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(0.dp))
                    }

                    // ZONE 5: Above-Progress Zone (Latent: collapses to 0dp when empty)
                    if (workingLayout.aboveProgressZone.isNotEmpty() || state.isEditMode) {
                        ZoneContainer(
                            name = "Zone 5: Above-Progress",
                            zoneKey = "aboveProgressZone",
                            isEditMode = state.isEditMode,
                            isSelected = state.selectedEditZone == "aboveProgressZone",
                            isEmpty = workingLayout.aboveProgressZone.isEmpty(),
                            onSelect = {
                                state.selectedEditZone = "aboveProgressZone"
                                state.activeWorkbenchZone = "aboveProgressZone"
                                state.selectedEditTokenIndex = -1
                            },
                            onAddClick = {
                                state.selectedEditZone = "aboveProgressZone"
                                state.activeWorkbenchZone = "aboveProgressZone"
                                state.selectedEditTokenIndex = -1
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                workingLayout.aboveProgressZone.forEachIndexed { idx, token ->
                                    RenderActionToken(
                                        token = token,
                                        state = state,
                                        isGlass = isGlass,
                                        onBack = onBack,
                                        onRotate = onSwitchToPortrait,
                                        isEditMode = state.isEditMode,
                                        onClick = {
                                            if (state.isEditMode) {
                                                state.selectedEditZone = "aboveProgressZone"
                                                state.activeWorkbenchZone = "aboveProgressZone"
                                                state.selectedEditTokenIndex = idx
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(0.dp))
                    }
                }

                // ZONE 8: Right Vertical Strip (Stack Bottom-to-Top)
                if (hasRightStrip || state.isEditMode) {
                    ZoneContainer(
                        name = "Zone 8: Right Strip",
                        zoneKey = "rightVerticalStrip",
                        isEditMode = state.isEditMode,
                        isSelected = state.selectedEditZone == "rightVerticalStrip",
                        isEmpty = workingLayout.rightVerticalStrip.isEmpty(),
                        onSelect = {
                            state.selectedEditZone = "rightVerticalStrip"
                            state.activeWorkbenchZone = "rightVerticalStrip"
                            state.selectedEditTokenIndex = -1
                        },
                        onAddClick = {
                            state.selectedEditZone = "rightVerticalStrip"
                            state.activeWorkbenchZone = "rightVerticalStrip"
                            state.selectedEditTokenIndex = -1
                        },
                        modifier = Modifier
                            .width(if (workingLayout.rightVerticalStrip.isNotEmpty() || !state.isEditMode) 58.dp else 100.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            workingLayout.rightVerticalStrip.reversed().forEachIndexed { revIdx, token ->
                                val origIdx = workingLayout.rightVerticalStrip.size - 1 - revIdx
                                RenderActionToken(
                                    token = token,
                                    state = state,
                                    isGlass = isGlass,
                                    onBack = onBack,
                                    onRotate = onSwitchToPortrait,
                                    isEditMode = state.isEditMode,
                                    onClick = {
                                        if (state.isEditMode) {
                                            state.selectedEditZone = "rightVerticalStrip"
                                            state.activeWorkbenchZone = "rightVerticalStrip"
                                            state.selectedEditTokenIndex = origIdx
                                        }
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // ================= ZONE 6: SEEK & BOTTOM TRANSPORT ZONE =================
            ZoneContainer(
                name = "Zone 6: Seek & Bottom Transport",
                zoneKey = "bottomTransportZone",
                isEditMode = state.isEditMode,
                isSelected = state.selectedEditZone == "bottomTransportZone",
                isEmpty = workingLayout.bottomTransportZone.isEmpty(),
                onSelect = {
                    state.selectedEditZone = "bottomTransportZone"
                    state.activeWorkbenchZone = "bottomTransportZone"
                    state.selectedEditTokenIndex = -1
                },
                onAddClick = {
                    state.selectedEditZone = "bottomTransportZone"
                    state.activeWorkbenchZone = "bottomTransportZone"
                    state.selectedEditTokenIndex = -1
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                CustomBottomTransportZone(
                    tokens = workingLayout.bottomTransportZone,
                    state = state,
                    isGlass = isGlass,
                    onBack = onBack,
                    onRotate = onSwitchToPortrait,
                    isEditMode = state.isEditMode,
                    onTokenClick = { idx ->
                        state.selectedEditZone = "bottomTransportZone"
                        state.activeWorkbenchZone = "bottomTransportZone"
                        state.selectedEditTokenIndex = idx
                    }
                )
            }
        }

        // ================= IN-SITU EDIT MODE CONTROLLER OVERLAY =================
        if (state.isEditMode) {
            if (state.activeWorkbenchZone == null) {
                // Docked cleanly at the BOTTOM so the top header is 100% visible and unblocked
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    InSituEditBottomBar(
                        onApplyTemplate = { template ->
                            workingLayout = when (template) {
                                "center" -> CustomLayoutDefaults.createLandscapeA()
                                "bottom" -> CustomLayoutDefaults.createLandscapeB()
                                "minimalist" -> CustomLayoutDefaults.createMinimalist()
                                "one_handed" -> CustomLayoutDefaults.createOneHanded()
                                else -> CustomLayoutDefaults.createLandscapeA()
                            }
                            state.selectedEditZone = null
                            state.selectedEditTokenIndex = -1
                            state.showToast("Loaded $template template")
                        },
                        onReset = {
                            workingLayout = layout
                            state.selectedEditZone = null
                            state.selectedEditTokenIndex = -1
                            state.showToast("Reset to saved layout")
                        },
                        onDone = {
                            onSaveLayout(workingLayout.withEnforcedIndestructibleTokens())
                            state.isEditMode = false
                            state.activeWorkbenchZone = null
                            state.selectedEditZone = null
                            state.selectedEditTokenIndex = -1
                        },
                        onCancel = {
                            workingLayout = layout
                            state.isEditMode = false
                            state.activeWorkbenchZone = null
                            state.selectedEditZone = null
                            state.selectedEditTokenIndex = -1
                        }
                    )
                }
            } else {
                // Option B: Magnified Center Workbench for the active zone
                val currentActiveZone = state.activeWorkbenchZone!!
                MagnifiedCenterWorkbench(
                    activeZone = currentActiveZone,
                    workingLayout = workingLayout,
                    state = state,
                    isGlass = isGlass,
                    onBack = onBack,
                    onRotate = onSwitchToPortrait,
                    onUpdateLayout = { updated ->
                        workingLayout = updated.withEnforcedIndestructibleTokens()
                    },
                    onClose = {
                        state.activeWorkbenchZone = null
                        state.selectedEditTokenIndex = -1
                    },
                    onResetZoneToDefault = {
                        val defaultLayout = CustomLayoutDefaults.createLandscapeA()
                        val defaultTokens = getZoneTokens(defaultLayout, currentActiveZone)
                        workingLayout = setZoneTokens(workingLayout, currentActiveZone, defaultTokens).withEnforcedIndestructibleTokens()
                        state.showToast("Reset ${zoneDisplayName(currentActiveZone)} to default")
                    }
                )
            }
        }
    }
}

