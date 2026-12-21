package com.semyqofu.secuex.matrix

data class MatrixSession(
    val homeserverUrl: String,
    val userId: String,
    val accessToken: String,
    val deviceId: String,
    val nextBatch: String? = null,
    val displayName: String? = null,
    val avatarMxc: String? = null,
    val isDemo: Boolean = false
) {
    val serverName: String
        get() = userId.substringAfter(':', missingDelimiterValue = "")
            .ifBlank { homeserverUrl.removePrefix("https://").removePrefix("http://").substringBefore('/') }
}

data class HomeserverInfo(
    val baseUrl: String,
    val serverName: String,
    val supportsPassword: Boolean,
    val supportsSso: Boolean,
    val versions: List<String>,
    val registrationSupported: Boolean = false,
    val registrationFlows: List<List<String>> = emptyList(),
    val registrationNote: String? = null
) {
    val supportsOpenRegistration: Boolean
        get() = registrationFlows.any { it == listOf("m.login.dummy") || it.isEmpty() }

    val supportsTokenRegistration: Boolean
        get() = registrationFlows.any { stages ->
            stages.isNotEmpty() && stages.all { it == "m.login.registration_token" || it == "m.login.dummy" }
        }
}

enum class RoomMembership {
    JOIN,
    INVITE
}

enum class DeliveryStatus {
    SENT,
    SENDING,
    FAILED
}

data class MessageReaction(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean,
    val myReactionEventId: String? = null
)

data class RawReactionEvent(
    val eventId: String,
    val targetEventId: String,
    val emoji: String,
    val senderId: String
)

data class RoomMember(
    val userId: String,
    val displayName: String,
    val avatarMxc: String? = null,
    val membership: String = "join"
)

data class TimelineMessage(
    val eventId: String,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarMxc: String? = null,
    val timestamp: Long,
    val body: String,
    val msgType: String = "m.text",
    val mediaMxcUrl: String? = null,
    val mediaFilename: String? = null,
    val mediaMimeType: String? = null,
    val mediaSizeBytes: Long? = null,
    val mediaEncryptedFileJson: String? = null,
    val mediaWidth: Int? = null,
    val mediaHeight: Int? = null,
    val audioDurationMs: Long? = null,
    val audioWaveform: List<Int>? = null,
    val isVoiceMessage: Boolean = false,
    val replyToEventId: String? = null,
    val replyToSenderName: String? = null,
    val replyToBody: String? = null,
    val reactions: List<MessageReaction> = emptyList(),
    val deliveryStatus: DeliveryStatus = DeliveryStatus.SENT,
    val isEdited: Boolean = false,
    val localTxnId: String? = null,
    val localPreviewUri: String? = null,
    val rawEncryptedJson: String? = null
)

data class RoomSummary(
    val roomId: String,
    val name: String,
    val topic: String? = null,
    val canonicalAlias: String? = null,
    val avatarMxc: String? = null,
    val isDirect: Boolean = false,
    val isEncrypted: Boolean = false,
    val membership: RoomMembership = RoomMembership.JOIN,
    val inviterId: String? = null,
    val unreadCount: Int = 0,
    val highlightCount: Int = 0,
    val lastMessagePreview: String = "",
    val lastMessageSender: String? = null,
    val lastEventTimestamp: Long = 0L,
    val typingUserIds: List<String> = emptyList(),
    val memberCount: Int = 0,
    val prevBatchToken: String? = null
)

data class RoomStateData(
    val summary: RoomSummary,
    val messages: List<TimelineMessage> = emptyList(),
    val members: Map<String, RoomMember> = emptyMap(),
    val rawReactions: Map<String, RawReactionEvent> = emptyMap(),
    val redactedEventIds: Set<String> = emptySet()
)

data class MatrixStoreState(
    val nextBatch: String? = null,
    val directRoomIds: Set<String> = emptySet(),
    val rooms: Map<String, RoomStateData> = emptyMap()
)

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data object Live : SyncStatus
    data class Error(val message: String) : SyncStatus
}

sealed interface IncomingNotificationEvent {
    data class NewMessage(
        val roomId: String,
        val roomName: String,
        val isDirect: Boolean,
        val isEncrypted: Boolean,
        val eventId: String,
        val senderId: String,
        val senderName: String,
        val body: String,
        val msgType: String,
        val timestamp: Long
    ) : IncomingNotificationEvent

    data class RoomInvite(
        val roomId: String,
        val roomName: String,
        val inviterId: String?
    ) : IncomingNotificationEvent
}
