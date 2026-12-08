package com.freedom.player.feature.networkstorage.client

import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.stream.SmbLoopbackStreamServer
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SmbStorageClient(
    private val loopbackStreamServer: SmbLoopbackStreamServer
) : INetworkStorageClient {

    private val smbConfig = SmbConfig.builder()
        .withMultiProtocolNegotiate(true)
        .withDfsEnabled(true)
        .withTimeout(15, TimeUnit.SECONDS)
        .withSoTimeout(15, TimeUnit.SECONDS)
        .build()

    private val smbClient = SMBClient(smbConfig)
    private val openShares = ConcurrentHashMap<String, DiskShare>()

    private val supportedVideoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "flv", "ts", "m4v", "wmv", "3gp", "vob", "ogv",
        "m2ts", "mts", "iso", "rmvb", "asf", "divx", "f4v", "mpg", "mpeg", "tp", "trp", "m2t", "264", "265", "hevc"
    )

    private val supportedSubtitleExtensions = setOf("srt", "ass", "ssa", "vtt", "sub")

    private val commonShareProbes = listOf(
        "videos", "video", "movies", "films", "film", "series", "anime", "tv",
        "media", "shared", "public", "share", "data", "downloads",
        "users", "home", "homes", "nas", "storage", "drive", "usb", "hdd",
        "plex", "jellyfin", "c$", "d$", "e$"
    )

    override suspend fun testConnection(profile: NetworkServerProfile, credential: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("SMB testConnection")
            val (host, shareName) = parseSmbHostAndShare(profile.host, profile.pathOrShare)
            val connection = smbClient.connect(host, if (profile.port > 0) profile.port else 445)
            val authContext = buildAuthContext(profile, credential)
            val session = connection.authenticate(authContext)

            if (shareName.isNotBlank()) {
                val share = session.connectShare(shareName)
                share.close()
            } else {
                var foundShare = false
                for (probe in commonShareProbes) {
                    try {
                        val share = session.connectShare(probe)
                        share.close()
                        foundShare = true
                        break
                    } catch (_: Exception) {}
                }
                if (!foundShare) {
                    session.close()
                    connection.close()
                    throw IllegalStateException("Authenticated with $host, but no accessible default share was found. Please specify your Share Name (e.g. 'Movies', 'Users', 'D').")
                }
            }

            session.close()
            connection.close()
            true
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun listFiles(
        profile: NetworkServerProfile,
        credential: String,
        remotePath: String,
        showHidden: Boolean
    ): Result<List<RemoteMediaItem>> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("SMB listFiles")
        runCatching {
            val (host, configuredShare) = parseSmbHostAndShare(profile.host, profile.pathOrShare)
            val cleanRemote = remotePath.trim().removePrefix("/").removePrefix("\\").replace("/", "\\")
            val isRootListing = cleanRemote.isBlank()

            // If no share name is configured and we are at the root, enumerate accessible shares
            if (configuredShare.isBlank() && isRootListing) {
                val connection = smbClient.connect(host, if (profile.port > 0) profile.port else 445)
                val authContext = buildAuthContext(profile, credential)
                val session = connection.authenticate(authContext)
                val accessibleShares = mutableListOf<RemoteMediaItem>()

                for (probe in commonShareProbes) {
                    val isHiddenShare = probe.endsWith("$")
                    if (isHiddenShare && !showHidden) continue
                    try {
                        val share = session.connectShare(probe) as? DiskShare
                        if (share != null && share.isConnected) {
                            share.close()
                            accessibleShares.add(
                                RemoteMediaItem(
                                    id = "${profile.id}:$probe",
                                    serverId = profile.id,
                                    serverType = ServerType.SMB,
                                    name = probe,
                                    path = probe,
                                    isDirectory = true,
                                    containerExtension = "SHARE"
                                )
                            )
                        }
                    } catch (_: Exception) {}
                }
                session.close()
                connection.close()

                if (accessibleShares.isNotEmpty()) {
                    return@runCatching accessibleShares.sortedBy { it.name.lowercase() }
                }
                throw IllegalStateException("No accessible default SMB shares found on $host. Please edit this server and specify your Share Name.")
            }

            // Normal file listing inside a share
            val (effectiveShare, effectiveRelativeDir) = if (configuredShare.isBlank()) {
                val firstSegment = cleanRemote.substringBefore("\\")
                val remaining = cleanRemote.substringAfter("\\", "")
                firstSegment to remaining
            } else {
                val cleanWithoutShare = when {
                    cleanRemote.equals(configuredShare, ignoreCase = true) -> ""
                    cleanRemote.startsWith("$configuredShare\\", ignoreCase = true) ->
                        cleanRemote.substring(configuredShare.length + 1)
                    else -> cleanRemote
                }
                configuredShare to cleanWithoutShare
            }

            val share = getOrOpenDiskShare(profile, credential, effectiveShare)
            val fileList = try {
                share.list(effectiveRelativeDir)
            } catch (_: Exception) {
                // Connection or session expired: invalidate and reconnect with stored credentials
                invalidateShare(profile.id, effectiveShare)
                val freshShare = getOrOpenDiskShare(profile, credential, effectiveShare)
                freshShare.list(effectiveRelativeDir)
            }
            val results = mutableListOf<RemoteMediaItem>()
            val subtitleFiles = mutableListOf<Pair<String, String>>() // (name, fullPath)

            for (fileInfo in fileList) {
                val fileName = fileInfo.fileName
                if (fileName == "." || fileName == "..") continue

                val isHiddenAttr = (fileInfo.fileAttributes and FileAttributes.FILE_ATTRIBUTE_HIDDEN.value) != 0L
                val isHiddenDot = fileName.startsWith(".")
                val isHiddenShare = fileName.endsWith("$")
                val isHidden = isHiddenAttr || isHiddenDot || isHiddenShare
                if (isHidden && !showHidden) continue

                val isDir = (fileInfo.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                val fileExt = fileName.substringAfterLast('.', "").lowercase()

                if (!isDir && supportedSubtitleExtensions.contains(fileExt)) {
                    val relativeFile = if (effectiveRelativeDir.isEmpty()) fileName else "$effectiveRelativeDir\\$fileName"
                    val fullPath = if (configuredShare.isBlank()) "$effectiveShare\\$relativeFile" else relativeFile
                    subtitleFiles.add(fileName to fullPath)
                } else if (isDir || supportedVideoExtensions.contains(fileExt)) {
                    val relativeFile = if (effectiveRelativeDir.isEmpty()) fileName else "$effectiveRelativeDir\\$fileName"
                    val fullPath = if (configuredShare.isBlank()) "$effectiveShare\\$relativeFile" else relativeFile
                    val size = fileInfo.endOfFile
                    val dateModified = runCatching { fileInfo.changeTime.toEpochMillis() }.getOrDefault(0L)

                    results.add(
                        RemoteMediaItem(
                            id = "${profile.id}:$fullPath",
                            serverId = profile.id,
                            serverType = ServerType.SMB,
                            name = fileName,
                            path = fullPath,
                            sizeBytes = size,
                            dateModifiedMs = dateModified,
                            isDirectory = isDir,
                            mimeType = if (isDir) null else "video/*",
                            containerExtension = if (isDir) "FOLDER" else fileExt.uppercase()
                        )
                    )
                }
            }
            val finalResults = if (subtitleFiles.isEmpty()) {
                results
            } else {
                results.map { item ->
                    if (item.isDirectory) item else {
                        val base = item.name.substringBeforeLast('.')
                        val matched = subtitleFiles.filter { (subName, _) ->
                            val subBase = subName.substringBeforeLast('.')
                            subBase.equals(base, ignoreCase = true) || subBase.startsWith("$base.", ignoreCase = true)
                        }.map { it.second }
                        if (matched.isEmpty()) item else item.copy(externalSubtitleUrls = matched)
                    }
                }
            }
            finalResults.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun resolveStreamUri(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem
    ): Result<String> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("SMB resolveStreamUri")
        runCatching {
            val (host, configuredShare) = parseSmbHostAndShare(profile.host, profile.pathOrShare)
            val (effectiveShare, effectivePath) = if (configuredShare.isBlank()) {
                val clean = item.path.trim().removePrefix("/").removePrefix("\\").replace("/", "\\")
                val s = clean.substringBefore("\\")
                val p = clean.substringAfter("\\", "")
                s to p
            } else {
                val clean = item.path.trim().removePrefix("/").removePrefix("\\").replace("/", "\\")
                val cleanWithoutShare = when {
                    clean.equals(configuredShare, ignoreCase = true) -> ""
                    clean.startsWith("$configuredShare\\", ignoreCase = true) ->
                        clean.substring(configuredShare.length + 1)
                    else -> clean
                }
                configuredShare to cleanWithoutShare
            }

            val share = getOrOpenDiskShare(profile, credential, effectiveShare)
            loopbackStreamServer.start()
            loopbackStreamServer.registerStream(
                diskShare = share,
                relativePath = effectivePath,
                fileSizeBytes = item.sizeBytes,
                fileName = item.name
            )
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun deleteItem(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("SMB deleteItem")
            val (effectiveShare, effectivePath) = resolveShareAndRelativePath(profile, item.path)
            val share = getOrOpenDiskShare(profile, credential, effectiveShare)
            if (share.fileExists(effectivePath)) {
                share.rm(effectivePath)
                true
            } else if (share.folderExists(effectivePath)) {
                share.rmdir(effectivePath, true)
                true
            } else {
                throw IllegalStateException("File not found on SMB share: $effectivePath")
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun renameItem(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem,
        newName: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("SMB renameItem")
            val (effectiveShare, effectivePath) = resolveShareAndRelativePath(profile, item.path)
            val share = getOrOpenDiskShare(profile, credential, effectiveShare)
            val parent = effectivePath.substringBeforeLast('\\', "")
            val newRelativePath = if (parent.isBlank()) newName else "$parent\\$newName"
            val accessMask = java.util.EnumSet.of(
                com.hierynomus.msdtyp.AccessMask.DELETE,
                com.hierynomus.msdtyp.AccessMask.SYNCHRONIZE
            )
            if (share.fileExists(effectivePath)) {
                val file = share.openFile(
                    effectivePath,
                    accessMask,
                    null,
                    com.hierynomus.mssmb2.SMB2ShareAccess.ALL,
                    com.hierynomus.mssmb2.SMB2CreateDisposition.FILE_OPEN,
                    java.util.EnumSet.of(com.hierynomus.mssmb2.SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)
                )
                file.use { it.rename(newRelativePath, false) }
                true
            } else if (share.folderExists(effectivePath)) {
                val dir = share.openDirectory(
                    effectivePath,
                    accessMask,
                    null,
                    com.hierynomus.mssmb2.SMB2ShareAccess.ALL,
                    com.hierynomus.mssmb2.SMB2CreateDisposition.FILE_OPEN,
                    java.util.EnumSet.of(com.hierynomus.mssmb2.SMB2CreateOptions.FILE_DIRECTORY_FILE)
                )
                dir.use { it.rename(newRelativePath, false) }
                true
            } else {
                throw IllegalStateException("File not found on SMB share: $effectivePath")
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    private fun resolveShareAndRelativePath(profile: NetworkServerProfile, rawPath: String): Pair<String, String> {
        val (_, configuredShare) = parseSmbHostAndShare(profile.host, profile.pathOrShare)
        val clean = rawPath.trim().removePrefix("/").removePrefix("\\").replace("/", "\\")
        return if (configuredShare.isBlank()) {
            val s = clean.substringBefore("\\")
            val p = clean.substringAfter("\\", "")
            s to p
        } else {
            val cleanWithoutShare = when {
                clean.equals(configuredShare, ignoreCase = true) -> ""
                clean.startsWith("$configuredShare\\", ignoreCase = true) ->
                    clean.substring(configuredShare.length + 1)
                else -> clean
            }
            configuredShare to cleanWithoutShare
        }
    }

    fun invalidateShare(profileId: String, shareName: String? = null) {
        if (shareName != null) {
            openShares.remove("$profileId:$shareName")?.runCatching { close() }
        } else {
            val keys = openShares.keys.filter { it.startsWith("$profileId:") }
            for (k in keys) {
                openShares.remove(k)?.runCatching { close() }
            }
        }
    }

    private fun getOrOpenDiskShare(
        profile: NetworkServerProfile,
        credential: String,
        overrideShare: String? = null
    ): DiskShare {
        val (host, parsedShare) = parseSmbHostAndShare(profile.host, profile.pathOrShare)
        val configuredShare = overrideShare?.takeIf { it.isNotBlank() } ?: parsedShare
        val cacheKey = "${profile.id}:$configuredShare"
        openShares[cacheKey]?.let { if (it.isConnected) return it }

        val connection = smbClient.connect(host, if (profile.port > 0) profile.port else 445)
        val authContext = buildAuthContext(profile, credential)
        val session = connection.authenticate(authContext)

        var targetShare = configuredShare
        if (targetShare.isBlank()) {
            // Auto-probe common media shares
            for (probe in commonShareProbes) {
                try {
                    val candidate = session.connectShare(probe) as? DiskShare
                    if (candidate != null && candidate.isConnected) {
                        targetShare = probe
                        openShares[cacheKey] = candidate
                        return candidate
                    }
                } catch (_: Exception) {}
            }
            throw IllegalStateException("SMB requires a share name (e.g. 'Videos', 'Shared', 'Movies', or 'C$'). Please edit this server and specify your share name.")
        }

        val diskShare = session.connectShare(targetShare) as DiskShare
        openShares[cacheKey] = diskShare
        return diskShare
    }

    private fun buildAuthContext(profile: NetworkServerProfile, credential: String): AuthenticationContext {
        if (profile.isAnonymous) {
            return AuthenticationContext.anonymous()
        }
        val rawUser = profile.username.trim()
        val (domain, user) = if (rawUser.contains("\\")) {
            rawUser.substringBefore("\\") to rawUser.substringAfter("\\")
        } else if (rawUser.contains("@")) {
            // For Microsoft Account or user@domain, keeping the entire email/string as user
            // with empty domain allows Windows NTLM to authenticate against the local SAM database
            // without failing on unknown domains (e.g. outlook.com / gmail.com)
            "" to rawUser
        } else {
            "" to rawUser
        }
        return AuthenticationContext(user, credential.toCharArray(), domain)
    }

    private fun parseSmbHostAndShare(rawHost: String, rawShare: String): Pair<String, String> {
        var host = rawHost.trim()
            .removePrefix("smb://")
            .removePrefix("\\\\")
            .removePrefix("//")
            .trim('/')
            .trim('\\')
        var share = rawShare.trim()
            .removePrefix("/")
            .removePrefix("\\")
            .trim('/')
            .trim('\\')

        if (host.contains("/") || host.contains("\\")) {
            val separator = if (host.contains("/")) "/" else "\\"
            val parts = host.split(separator).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                host = parts[0]
                if (share.isBlank() && parts.size > 1) {
                    share = parts[1]
                }
            }
        }
        return Pair(host, share)
    }
}
