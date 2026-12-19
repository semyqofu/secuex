package com.semyqofu.secuex.matrix

import android.net.Uri

object MxcUrlResolver {
    /**
     * Converts an mxc://server/mediaId URI into an authenticated Matrix client media URL
     * (Matrix 1.11+ v1 endpoint, which modern homeservers such as matrix.org require)
     * or legacy v3 endpoint if preferred.
     */
    fun toDownloadUrl(
        mxcUrl: String?,
        homeserverUrl: String,
        useAuthenticatedEndpoint: Boolean = true
    ): String? {
        if (mxcUrl.isNullOrBlank() || !mxcUrl.startsWith("mxc://")) return null
        val path = mxcUrl.removePrefix("mxc://")
        val slash = path.indexOf('/')
        if (slash <= 0 || slash >= path.lastIndex) return null
        val serverName = Uri.encode(path.substring(0, slash))
        val mediaId = Uri.encode(path.substring(slash + 1))
        val base = homeserverUrl.trimEnd('/')
        return if (useAuthenticatedEndpoint) {
            "$base/_matrix/client/v1/media/download/$serverName/$mediaId"
        } else {
            "$base/_matrix/media/v3/download/$serverName/$mediaId"
        }
    }

    fun toThumbnailUrl(
        mxcUrl: String?,
        homeserverUrl: String,
        width: Int = 192,
        height: Int = 192,
        method: String = "crop"
    ): String? {
        if (mxcUrl.isNullOrBlank() || !mxcUrl.startsWith("mxc://")) return null
        val path = mxcUrl.removePrefix("mxc://")
        val slash = path.indexOf('/')
        if (slash <= 0 || slash >= path.lastIndex) return null
        val serverName = Uri.encode(path.substring(0, slash))
        val mediaId = Uri.encode(path.substring(slash + 1))
        val base = homeserverUrl.trimEnd('/')
        return "$base/_matrix/client/v1/media/thumbnail/$serverName/$mediaId?width=$width&height=$height&method=$method"
    }

    /**
     * Pure JVM-safe variant for unit tests without android.net.Uri dependency.
     */
    fun toDownloadUrlJvm(
        mxcUrl: String?,
        homeserverUrl: String,
        useAuthenticatedEndpoint: Boolean = true
    ): String? {
        if (mxcUrl.isNullOrBlank() || !mxcUrl.startsWith("mxc://")) return null
        val path = mxcUrl.removePrefix("mxc://")
        val slash = path.indexOf('/')
        if (slash <= 0 || slash >= path.lastIndex) return null
        val serverName = path.substring(0, slash)
        val mediaId = path.substring(slash + 1)
        val base = homeserverUrl.trimEnd('/')
        return if (useAuthenticatedEndpoint) {
            "$base/_matrix/client/v1/media/download/$serverName/$mediaId"
        } else {
            "$base/_matrix/media/v3/download/$serverName/$mediaId"
        }
    }
}
