package com.freedom.player.feature.networkstorage.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddServerDialog(
    storageManager: NetworkStorageManager,
    initialProfile: NetworkServerProfile? = null,
    onDismiss: () -> Unit,
    onSaved: (NetworkServerProfile) -> Unit
) {
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(initialProfile?.type ?: ServerType.SMB) }
    var name by remember { mutableStateOf(initialProfile?.name ?: "") }
    var host by remember { mutableStateOf(initialProfile?.host ?: "") }
    var port by remember { mutableStateOf(initialProfile?.port?.takeIf { it > 0 }?.toString() ?: "") }
    var pathOrShare by remember { mutableStateOf(initialProfile?.pathOrShare ?: "") }
    var username by remember { mutableStateOf(initialProfile?.username ?: "") }
    var password by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(initialProfile?.isAnonymous ?: false) }
    var useSsl by remember { mutableStateOf(initialProfile?.useSsl ?: false) }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf(false) }

    // Auto-fill default ports when switching protocol
    LaunchedEffect(selectedType, useSsl) {
        val defaultPort = when (selectedType) {
            ServerType.SMB -> 445
            ServerType.WEBDAV -> if (useSsl) 443 else 80
            ServerType.JELLYFIN -> if (useSsl) 8920 else 8096
        }
        if (port.isBlank() || port == "445" || port == "80" || port == "443" || port == "8096" || port == "8920") {
            port = defaultPort.toString()
        }
    }

    // Auto-sanitizer for pasted URLs/shares
    fun handleHostChanged(raw: String) {
        var clean = raw.trim()
        if (clean.startsWith("smb://", ignoreCase = true)) {
            clean = clean.removePrefix("smb://")
            selectedType = ServerType.SMB
        } else if (clean.startsWith("http://", ignoreCase = true)) {
            clean = clean.removePrefix("http://")
            useSsl = false
        } else if (clean.startsWith("https://", ignoreCase = true)) {
            clean = clean.removePrefix("https://")
            useSsl = true
        }

        clean = clean.removePrefix("\\\\").removePrefix("//")

        // Split host and path if pasted with slash (e.g. 192.168.1.50/Videos)
        if (clean.contains("/") || clean.contains("\\")) {
            val delimiter = if (clean.contains("/")) "/" else "\\"
            val parts = clean.split(delimiter).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                host = parts[0]
                if (parts.size > 1 && pathOrShare.isBlank()) {
                    pathOrShare = parts.drop(1).joinToString("/")
                }
                return
            }
        }
        host = clean
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .clickable(enabled = false) {}
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header
                    BasicText(
                        text = if (initialProfile == null) "Add Network Storage" else "Edit Network Server",
                        style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Segmented Protocol Selector Tabs (Hairline Studio Pill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerLow)
                            .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ServerType.values().forEach { type ->
                            val isSelected = selectedType == type
                            val (typeIcon, typeLabel) = when (type) {
                                ServerType.SMB -> Pair(CoreUiR.drawable.ic_m3_lan, "SMB / Samba")
                                ServerType.WEBDAV -> Pair(CoreUiR.drawable.ic_m3_cloud, "WebDAV")
                                ServerType.JELLYFIN -> Pair(CoreUiR.drawable.ic_m3_movie, "Jellyfin")
                            }

                            val onAccentColor = contrastTextOn(colors.accent)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSelected) colors.accent else Color.Transparent)
                                    .clickable { selectedType = type }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(typeIcon),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(if (isSelected) onAccentColor else colors.textSecondary),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    BasicText(
                                        text = typeLabel,
                                        style = TextStyle(
                                            color = if (isSelected) onAccentColor else colors.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Server Display Name
                    InputField(
                        label = "Display Name (optional)",
                        value = name,
                        placeholder = "e.g. Home NAS or Media Server",
                        onValueChange = { name = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Host & Port Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(0.7f)) {
                            InputField(
                                label = "Host / IP Address",
                                value = host,
                                placeholder = "192.168.1.100",
                                onValueChange = { handleHostChanged(it) }
                            )
                        }
                        Box(modifier = Modifier.weight(0.3f)) {
                            InputField(
                                label = "Port",
                                value = port,
                                placeholder = when (selectedType) {
                                    ServerType.SMB -> "445"
                                    ServerType.WEBDAV -> if (useSsl) "443" else "80"
                                    ServerType.JELLYFIN -> if (useSsl) "8920" else "8096"
                                },
                                keyboardType = KeyboardType.Number,
                                onValueChange = { port = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Path / Share name with concise M3E helper
                    val (pathLabel, pathPlaceholder, pathHelper) = when (selectedType) {
                        ServerType.SMB -> Triple(
                            "Share Name",
                            "e.g. Videos or Movies",
                            "Shared folder name on your host"
                        )
                        ServerType.WEBDAV -> Triple(
                            "Remote Path",
                            "/",
                            "WebDAV root (e.g. '/')"
                        )
                        ServerType.JELLYFIN -> Triple(
                            "Base Path (usually '/')",
                            "/",
                            null
                        )
                    }

                    InputField(
                        label = pathLabel,
                        value = pathOrShare,
                        placeholder = pathPlaceholder,
                        helperText = pathHelper,
                        onValueChange = { pathOrShare = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // SSL Toggle for WebDAV / Jellyfin
                    if (selectedType != ServerType.SMB) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceContainerHigh.copy(alpha = 0.5f))
                                .clickable { useSsl = !useSsl }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                text = "Use Secure HTTPS (SSL / TLS)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            MorpheSwitch(
                                checked = useSsl,
                                onCheckedChange = { useSsl = it }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Anonymous Toggle (for SMB & WebDAV)
                    if (selectedType != ServerType.JELLYFIN) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceContainerHigh.copy(alpha = 0.5f))
                                .clickable { isAnonymous = !isAnonymous }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                text = "Anonymous / Guest Login",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            MorpheSwitch(
                                checked = isAnonymous,
                                onCheckedChange = { isAnonymous = it }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Username & Password fields
                    if (!isAnonymous || selectedType == ServerType.JELLYFIN) {
                        InputField(
                            label = "Username",
                            value = username,
                            placeholder = if (selectedType == ServerType.SMB) "Windows username or email" else "username",
                            helperText = if (selectedType == ServerType.SMB) "Windows: local username (e.g. john) or Microsoft email" else null,
                            onValueChange = { username = it }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        InputField(
                            label = "Password",
                            value = password,
                            placeholder = if (initialProfile != null) "•••••••• (Leave blank to keep unchanged)" else "password",
                            helperText = if (selectedType == ServerType.SMB) "Windows password (SMB protocol rejects Windows PINs)" else null,
                            isPassword = true,
                            onValueChange = { password = it }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Test Status Badge (Sanitized)
                    if (testResult != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (testSuccess) FreedomPalette.SuccessGreen.copy(alpha = 0.15f) else FreedomPalette.DangerRed.copy(alpha = 0.15f))
                                .border(
                                    0.8.dp,
                                    if (testSuccess) FreedomPalette.SuccessGreen.copy(alpha = 0.5f) else FreedomPalette.DangerRed.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(if (testSuccess) CoreUiR.drawable.ic_m3_check else CoreUiR.drawable.ic_m3_close),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(if (testSuccess) FreedomPalette.SuccessGreen else FreedomPalette.DangerRed),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicText(
                                    text = testResult!!,
                                    style = TextStyle(
                                        color = if (testSuccess) FreedomPalette.SuccessGreen else FreedomPalette.DangerRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Action Buttons Row: Cancel, Test Connection, Save Server
                    val canSave = host.isNotBlank()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cancel (subtle)
                        Box(
                            modifier = Modifier
                                .weight(0.68f)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer.copy(alpha = 0.6f))
                                .clickable { onDismiss() }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "Cancel",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }

                        // Test Connection (tonal)
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .clip(CircleShape)
                                .background(colors.surfaceContainerHigh)
                                .clickable(enabled = host.isNotBlank() && !isTesting) {
                                    isTesting = true
                                    testResult = null
                                    scope.launch {
                                        try {
                                            val testProfile = NetworkServerProfile(
                                                id = initialProfile?.id ?: "test_preview",
                                                name = name.ifBlank { host },
                                                type = selectedType,
                                                host = host.trim(),
                                                port = port.toIntOrNull() ?: 0,
                                                pathOrShare = pathOrShare.trim(),
                                                username = username.trim(),
                                                isAnonymous = isAnonymous,
                                                useSsl = useSsl
                                            )
                                            val effectivePassword = if (password.isNotBlank()) {
                                                password
                                            } else if (initialProfile != null) {
                                                storageManager.getCredential(initialProfile.id)
                                            } else {
                                                ""
                                            }
                                            val res = storageManager.testConnection(testProfile, effectivePassword)
                                            if (res.isSuccess) {
                                                testSuccess = true
                                                testResult = "Connection successful!"
                                            } else {
                                                testSuccess = false
                                                testResult = NetworkErrorSanitizer.sanitize(res.exceptionOrNull())
                                            }
                                        } catch (e: Exception) {
                                            testSuccess = false
                                            testResult = NetworkErrorSanitizer.sanitize(e)
                                        } finally {
                                            isTesting = false
                                        }
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = if (isTesting) "Testing..." else "Test Connection",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    color = if (host.isNotBlank()) colors.text else colors.textSecondary.copy(alpha = 0.6f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }

                        // Save Server (Primary M3E Pill)
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .clip(CircleShape)
                                .background(if (canSave) colors.accent else colors.accent.copy(alpha = 0.28f))
                                .clickable(enabled = canSave) {
                                    val profile = NetworkServerProfile(
                                        id = initialProfile?.id ?: UUID.randomUUID().toString(),
                                        name = name.ifBlank { host },
                                        type = selectedType,
                                        host = host.trim(),
                                        port = port.toIntOrNull() ?: 0,
                                        pathOrShare = pathOrShare.trim(),
                                        username = username.trim(),
                                        isAnonymous = isAnonymous,
                                        useSsl = useSsl,
                                        isPinnedToMain = initialProfile?.isPinnedToMain ?: false,
                                        lastConnectedMs = System.currentTimeMillis()
                                    )
                                    val cred = if (password.isNotBlank()) password else null
                                    scope.launch {
                                        storageManager.saveServer(profile, cred)
                                        onSaved(profile)
                                        onDismiss()
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val saveTextTint = contrastTextOn(colors.accent)
                            BasicText(
                                text = "Save Server",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    color = if (canSave) saveTextTint else saveTextTint.copy(alpha = 0.65f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InputField(
    label: String,
    value: String,
    placeholder: String,
    helperText: String? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    val colors = LocalFreedomColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        BasicText(
            text = label,
            style = TextStyle(color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerLow)
                .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = TextStyle(color = colors.textSecondary.copy(alpha = 0.45f), fontSize = 13.sp)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (helperText != null) {
            Spacer(modifier = Modifier.height(3.dp))
            BasicText(
                text = helperText,
                style = TextStyle(color = colors.textSecondary.copy(alpha = 0.7f), fontSize = 10.sp)
            )
        }
    }
}
