package com.semyqofu.secuex.matrix

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

object MatrixSyncParser {

    fun applySyncResponse(
        current: MatrixStoreState,
        syncJson: JsonObject,
        myUserId: String
    ): MatrixStoreState {
        val nextBatch = syncJson.optString("next_batch") ?: current.nextBatch

        // 1. Parse m.direct account data if present
        var directRoomIds = current.directRoomIds
        syncJson.optObject("account_data")?.optArray("events")?.let { events ->
            for (elem in events) {
                val ev = elem.asJsonObjectOrNull() ?: continue
                if (ev.optString("type") == "m.direct") {
                    val content = ev.optObject("content") ?: continue
                    val parsedDirect = mutableSetOf<String>()
                    for ((_, roomListElem) in content.entrySet()) {
                        val arr = roomListElem.asJsonArrayOrNull() ?: continue
                        for (roomIdElem in arr) {
                            roomIdElem.asStringOrNull()?.let { parsedDirect.add(it) }
                        }
                    }
                    directRoomIds = parsedDirect
                }
            }
        }

        val updatedRooms = current.rooms.toMutableMap()
        val roomsObj = syncJson.optObject("rooms")

        // 2. Joined rooms
        roomsObj?.optObject("join")?.entrySet()?.forEach { (roomId, roomElem) ->
            val roomObj = roomElem.asJsonObjectOrNull() ?: return@forEach
            val prevRoom = updatedRooms[roomId]
            val parsed = parseJoinedRoom(
                roomId = roomId,
                roomObj = roomObj,
                existing = prevRoom,
                myUserId = myUserId,
                isDirectFromAccountData = directRoomIds.contains(roomId)
            )
            updatedRooms[roomId] = parsed
        }

        // 3. Invited rooms
        roomsObj?.optObject("invite")?.entrySet()?.forEach { (roomId, roomElem) ->
            val roomObj = roomElem.asJsonObjectOrNull() ?: return@forEach
            val parsed = parseInvitedRoom(
                roomId = roomId,
                roomObj = roomObj,
                existing = updatedRooms[roomId],
                myUserId = myUserId
            )
            updatedRooms[roomId] = parsed
        }

        // 4. Left rooms — remove from active list
        roomsObj?.optObject("leave")?.entrySet()?.forEach { (roomId, _) ->
            updatedRooms.remove(roomId)
        }

        // Ensure m.direct flag updates across all rooms
        val finalRooms = updatedRooms.mapValues { (roomId, data) ->
            val direct = directRoomIds.contains(roomId) ||
                (data.members.size == 2 && data.summary.canonicalAlias == null && data.summary.name.isNotBlank())
            if (data.summary.isDirect != direct) {
                data.copy(summary = data.summary.copy(isDirect = direct))
            } else {
                data
            }
        }

        return current.copy(
            nextBatch = nextBatch,
            directRoomIds = directRoomIds,
            rooms = finalRooms
        )
    }

    private fun parseJoinedRoom(
        roomId: String,
        roomObj: JsonObject,
        existing: RoomStateData?,
        myUserId: String,
        isDirectFromAccountData: Boolean
    ): RoomStateData {
        val members = (existing?.members ?: emptyMap()).toMutableMap()
        var name = existing?.summary?.name?.takeIf { it != roomId }
        var topic = existing?.summary?.topic
        var canonicalAlias = existing?.summary?.canonicalAlias
        var avatarMxc = existing?.summary?.avatarMxc
        var isEncrypted = existing?.summary?.isEncrypted ?: false

        // Apply state events first, then timeline state events
        val stateEvents = mutableListOf<JsonObject>()
        roomObj.optObject("state")?.optArray("events")?.forEach { elem ->
            elem.asJsonObjectOrNull()?.let { stateEvents.add(it) }
        }
        val timelineObj = roomObj.optObject("timeline")
        val timelineEvents = mutableListOf<JsonObject>()
        timelineObj?.optArray("events")?.forEach { elem ->
            val ev = elem.asJsonObjectOrNull() ?: return@forEach
            timelineEvents.add(ev)
            if (ev.has("state_key")) {
                stateEvents.add(ev)
            }
        }

        for (ev in stateEvents) {
            val type = ev.optString("type") ?: continue
            val content = ev.optObject("content") ?: continue
            when (type) {
                "m.room.name" -> {
                    val n = content.optString("name")?.takeIf { it.isNotBlank() }
                    if (n != null) name = n
                }
                "m.room.topic" -> {
                    topic = content.optString("topic")
                }
                "m.room.canonical_alias" -> {
                    canonicalAlias = content.optString("alias")?.takeIf { it.isNotBlank() }
                }
                "m.room.avatar" -> {
                    avatarMxc = content.optString("url")?.takeIf { it.isNotBlank() }
                }
                "m.room.encryption" -> {
                    isEncrypted = true
                }
                "m.room.member" -> {
                    val stateKey = ev.optString("state_key") ?: continue
                    val membership = content.optString("membership") ?: "join"
                    val displayName = content.optString("displayname")?.takeIf { it.isNotBlank() }
                        ?: stateKey.substringBefore(':').removePrefix("@")
                    val mAvatar = content.optString("avatar_url")?.takeIf { it.isNotBlank() }
                    if (membership == "join" || membership == "invite") {
                        members[stateKey] = RoomMember(
                            userId = stateKey,
                            displayName = displayName,
                            avatarMxc = mAvatar,
                            membership = membership
                        )
                    } else if (membership == "leave" || membership == "ban") {
                        members.remove(stateKey)
                    }
                }
            }
        }

        val rawReactions = (existing?.rawReactions ?: emptyMap()).toMutableMap()
        val redactedIds = (existing?.redactedEventIds ?: emptySet()).toMutableSet()
        val messageMap = (existing?.messages ?: emptyList())
            .associateBy { it.eventId }
            .toMutableMap()

        // Remove any local optimistic messages whose txnId matches incoming server event
        val incomingTxnIds = timelineEvents.mapNotNull {
            it.optObject("unsigned")?.optString("transaction_id")
        }.toSet()
        if (incomingTxnIds.isNotEmpty()) {
            val keysToRemove = messageMap.values
                .filter { it.localTxnId != null && it.localTxnId in incomingTxnIds }
                .map { it.eventId }
            keysToRemove.forEach { messageMap.remove(it) }
        }

        for (ev in timelineEvents) {
            val type = ev.optString("type") ?: continue
            val eventId = ev.optString("event_id") ?: continue
            val senderId = ev.optString("sender") ?: ""
            val ts = ev.optLong("origin_server_ts") ?: System.currentTimeMillis()
            val content = ev.optObject("content") ?: JsonObject()

            when (type) {
                "m.room.redaction" -> {
                    val redacts = ev.optString("redacts") ?: content.optString("redacts")
                    if (redacts != null) {
                        redactedIds.add(redacts)
                        rawReactions.remove(redacts)
                        messageMap[redacts]?.let { old ->
                            messageMap[redacts] = old.copy(
                                body = "Message removed",
                                msgType = "m.redacted",
                                mediaMxcUrl = null
                            )
                        }
                    }
                }
                "m.reaction" -> {
                    val relatesTo = content.optObject("m.relates_to")
                    val relType = relatesTo?.optString("rel_type")
                    val targetId = relatesTo?.optString("event_id")
                    val key = relatesTo?.optString("key")
                    if (relType == "m.annotation" && targetId != null && key != null && eventId !in redactedIds) {
                        // Drop any optimistic local_react_ placeholder for this exact (target, emoji, sender)
                        val staleLocalKeys = rawReactions.entries
                            .filter { (id, r) ->
                                id.startsWith("local_react_") &&
                                    r.targetEventId == targetId &&
                                    r.emoji == key &&
                                    r.senderId == senderId
                            }
                            .map { it.key }
                        staleLocalKeys.forEach { rawReactions.remove(it) }
                        rawReactions[eventId] = RawReactionEvent(
                            eventId = eventId,
                            targetEventId = targetId,
                            emoji = key,
                            senderId = senderId
                        )
                    }
                }
                "m.room.message", "m.room.encrypted" -> {
                    val relatesTo = content.optObject("m.relates_to")
                    val relType = relatesTo?.optString("rel_type")
                    if (relType == "m.replace") {
                        val targetId = relatesTo.optString("event_id")
                        val newContent = content.optObject("m.new_content")
                        val newBody = newContent?.optString("body")
                        if (targetId != null && newBody != null) {
                            val existingTarget = messageMap[targetId]
                            if (existingTarget != null) {
                                messageMap[targetId] = existingTarget.copy(
                                    body = newBody,
                                    isEdited = true
                                )
                            }
                        }
                        continue
                    }

                    val parsedMessage = parseTimelineMessageEvent(
                        roomId = roomId,
                        ev = ev,
                        members = members,
                        existingMessages = messageMap,
                        isRedacted = eventId in redactedIds
                    )
                    if (parsedMessage != null) {
                        messageMap[parsedMessage.eventId] = parsedMessage
                    }
                }
            }
        }

        // Rebuild reaction aggregates onto messages (prefer real server events over local placeholders)
        val dedupedReactions = rawReactions.values
            .groupBy { Triple(it.targetEventId, it.emoji, it.senderId) }
            .map { (_, items) ->
                items.firstOrNull { !it.eventId.startsWith("local_react_") } ?: items.first()
            }
        val reactionsByTarget = dedupedReactions.groupBy { it.targetEventId }
        val sortedMessages = messageMap.values
            .sortedBy { it.timestamp }
            .map { msg ->
                val list = reactionsByTarget[msg.eventId].orEmpty()
                val grouped = list.groupBy { it.emoji }.map { (emoji, items) ->
                    val mine = items.firstOrNull { it.senderId == myUserId }
                    MessageReaction(
                        emoji = emoji,
                        count = items.size,
                        reactedByMe = mine != null,
                        myReactionEventId = mine?.eventId
                    )
                }
                msg.copy(reactions = grouped)
            }

        // Ephemeral typing
        var typingUserIds = existing?.summary?.typingUserIds ?: emptyList()
        roomObj.optObject("ephemeral")?.optArray("events")?.forEach { elem ->
            val ev = elem.asJsonObjectOrNull() ?: return@forEach
            if (ev.optString("type") == "m.typing") {
                val ids = ev.optObject("content")?.optArray("user_ids")
                    ?.mapNotNull { it.asStringOrNull() }
                    ?.filter { it != myUserId }
                    ?: emptyList()
                typingUserIds = ids
            }
        }

        val unreadObj = roomObj.optObject("unread_notifications")
        val unreadCount = unreadObj?.optInt("notification_count") ?: (existing?.summary?.unreadCount ?: 0)
        val highlightCount = unreadObj?.optInt("highlight_count") ?: (existing?.summary?.highlightCount ?: 0)

        val heroIds = roomObj.optObject("summary")?.optArray("m.heroes")
            ?.mapNotNull { it.asStringOrNull() }
            ?: emptyList()

        val resolvedName = resolveRoomName(
            explicitName = name,
            canonicalAlias = canonicalAlias,
            members = members,
            heroIds = heroIds,
            myUserId = myUserId,
            roomId = roomId
        )

        val heroAvatar = avatarMxc ?: resolveDirectHeroAvatar(
            isDirect = isDirectFromAccountData || (members.size == 2 && name == null),
            members = members,
            myUserId = myUserId
        )

        val lastMsg = sortedMessages.lastOrNull()
        val prevBatch = timelineObj?.optString("prev_batch") ?: existing?.summary?.prevBatchToken
        val joinedMemberCount = roomObj.optObject("summary")?.optInt("m.joined_member_count")
            ?: members.size.coerceAtLeast(existing?.summary?.memberCount ?: 0)

        val summary = RoomSummary(
            roomId = roomId,
            name = resolvedName,
            topic = topic,
            canonicalAlias = canonicalAlias,
            avatarMxc = heroAvatar,
            isDirect = isDirectFromAccountData || (members.size == 2 && name == null && canonicalAlias == null),
            isEncrypted = isEncrypted,
            membership = RoomMembership.JOIN,
            unreadCount = unreadCount,
            highlightCount = highlightCount,
            lastMessagePreview = lastMsg?.let { formatPreview(it) } ?: (existing?.summary?.lastMessagePreview ?: ""),
            lastMessageSender = lastMsg?.senderName ?: existing?.summary?.lastMessageSender,
            lastEventTimestamp = lastMsg?.timestamp ?: (existing?.summary?.lastEventTimestamp ?: 0L),
            typingUserIds = typingUserIds,
            memberCount = joinedMemberCount,
            prevBatchToken = prevBatch
        )

        return RoomStateData(
            summary = summary,
            messages = sortedMessages,
            members = members,
            rawReactions = rawReactions,
            redactedEventIds = redactedIds
        )
    }

    private fun parseInvitedRoom(
        roomId: String,
        roomObj: JsonObject,
        existing: RoomStateData?,
        myUserId: String
    ): RoomStateData {
        var name = existing?.summary?.name?.takeIf { it != roomId }
        var avatarMxc = existing?.summary?.avatarMxc
        var inviterId = existing?.summary?.inviterId
        val members = (existing?.members ?: emptyMap()).toMutableMap()

        roomObj.optObject("invite_state")?.optArray("events")?.forEach { elem ->
            val ev = elem.asJsonObjectOrNull() ?: return@forEach
            val type = ev.optString("type") ?: return@forEach
            val content = ev.optObject("content") ?: return@forEach
            when (type) {
                "m.room.name" -> name = content.optString("name")?.takeIf { it.isNotBlank() } ?: name
                "m.room.avatar" -> avatarMxc = content.optString("url")?.takeIf { it.isNotBlank() } ?: avatarMxc
                "m.room.member" -> {
                    val stateKey = ev.optString("state_key") ?: return@forEach
                    val sender = ev.optString("sender")
                    if (stateKey == myUserId && sender != null) {
                        inviterId = sender
                    }
                    val displayName = content.optString("displayname")?.takeIf { it.isNotBlank() }
                        ?: stateKey.substringBefore(':').removePrefix("@")
                    members[stateKey] = RoomMember(
                        userId = stateKey,
                        displayName = displayName,
                        avatarMxc = content.optString("avatar_url")?.takeIf { it.isNotBlank() },
                        membership = content.optString("membership") ?: "invite"
                    )
                }
            }
        }

        val resolvedName = resolveRoomName(
            explicitName = name,
            canonicalAlias = null,
            members = members,
            myUserId = myUserId,
            roomId = roomId
        )

        val inviterName = inviterId?.let { id ->
            members[id]?.displayName ?: id.substringBefore(':').removePrefix("@")
        }

        val summary = RoomSummary(
            roomId = roomId,
            name = resolvedName,
            avatarMxc = avatarMxc ?: inviterId?.let { members[it]?.avatarMxc },
            isDirect = true,
            membership = RoomMembership.INVITE,
            inviterId = inviterId,
            lastMessagePreview = if (inviterName != null) "Invited by $inviterName" else "Room invitation",
            lastEventTimestamp = System.currentTimeMillis(),
            memberCount = members.size
        )

        return RoomStateData(
            summary = summary,
            messages = emptyList(),
            members = members
        )
    }

    fun parseTimelineMessageEvent(
        roomId: String,
        ev: JsonObject,
        members: Map<String, RoomMember>,
        existingMessages: Map<String, TimelineMessage>,
        isRedacted: Boolean = false
    ): TimelineMessage? {
        val eventId = ev.optString("event_id") ?: return null
        val type = ev.optString("type") ?: return null
        val senderId = ev.optString("sender") ?: return null
        val ts = ev.optLong("origin_server_ts") ?: System.currentTimeMillis()
        val content = ev.optObject("content") ?: JsonObject()
        val member = members[senderId]
        val senderName = member?.displayName ?: senderId.substringBefore(':').removePrefix("@")
        val senderAvatar = member?.avatarMxc

        if (isRedacted || (ev.optObject("unsigned")?.has("redacted_because") == true)) {
            return TimelineMessage(
                eventId = eventId,
                roomId = roomId,
                senderId = senderId,
                senderName = senderName,
                senderAvatarMxc = senderAvatar,
                timestamp = ts,
                body = "Message removed",
                msgType = "m.redacted"
            )
        }

        if (type == "m.room.encrypted") {
            return TimelineMessage(
                eventId = eventId,
                roomId = roomId,
                senderId = senderId,
                senderName = senderName,
                senderAvatarMxc = senderAvatar,
                timestamp = ts,
                body = "Encrypted message (waiting for keys from your other devices)",
                msgType = "m.encrypted",
                rawEncryptedJson = ev.toString()
            )
        }

        val msgType = content.optString("msgtype") ?: "m.text"
        val rawBody = content.optString("body") ?: ""
        val cleanBody = stripReplyFallback(rawBody)

        val mediaFileObj = content.optObject("file")
        val mediaUrl = content.optString("url")?.takeIf { it.startsWith("mxc://") }
            ?: mediaFileObj?.optString("url")?.takeIf { it.startsWith("mxc://") }
        val mediaFilename = content.optString("filename")
            ?: cleanBody.takeIf { msgType in setOf("m.file", "m.image", "m.video", "m.audio") }
        val infoObj = content.optObject("info")
        val mimeType = infoObj?.optString("mimetype")
        val sizeBytes = infoObj?.optLong("size")?.takeIf { it > 0L }
        val width = infoObj?.optInt("w")
        val height = infoObj?.optInt("h")
        val mscAudioObj = content.optObject("org.matrix.msc1767.audio")
        val audioDurationMs = mscAudioObj?.optLong("duration")?.takeIf { it > 0L }
            ?: infoObj?.optLong("duration")?.takeIf { it > 0L }
        val audioWaveform = mscAudioObj?.optArray("waveform")
            ?.mapNotNull { elem ->
                runCatching { elem.asInt.coerceIn(0, 1024) }.getOrNull()
            }
            ?.takeIf { it.isNotEmpty() }
        val isVoiceMessage = content.has("org.matrix.msc3245.voice")

        val replyToId = content.optObject("m.relates_to")
            ?.optObject("m.in_reply_to")
            ?.optString("event_id")
        val replyTarget = replyToId?.let { existingMessages[it] }

        val txnId = ev.optObject("unsigned")?.optString("transaction_id")
            ?: existingMessages[eventId]?.localTxnId
        val preservedLocalUri = ev.optString("local_decrypted_path")
            ?: existingMessages[eventId]?.localPreviewUri

        return TimelineMessage(
            eventId = eventId,
            roomId = roomId,
            senderId = senderId,
            senderName = senderName,
            senderAvatarMxc = senderAvatar,
            timestamp = ts,
            body = cleanBody,
            msgType = msgType,
            mediaMxcUrl = mediaUrl,
            mediaFilename = mediaFilename,
            mediaMimeType = mimeType,
            mediaSizeBytes = sizeBytes,
            mediaEncryptedFileJson = mediaFileObj?.toString(),
            mediaWidth = width,
            mediaHeight = height,
            audioDurationMs = audioDurationMs,
            audioWaveform = audioWaveform,
            isVoiceMessage = isVoiceMessage,
            replyToEventId = replyToId,
            replyToSenderName = replyTarget?.senderName,
            replyToBody = replyTarget?.body,
            localTxnId = txnId,
            localPreviewUri = preservedLocalUri
        )
    }

    private fun resolveRoomName(
        explicitName: String?,
        canonicalAlias: String?,
        members: Map<String, RoomMember>,
        heroIds: List<String> = emptyList(),
        myUserId: String,
        roomId: String
    ): String {
        if (!explicitName.isNullOrBlank()) return explicitName
        if (!canonicalAlias.isNullOrBlank()) return canonicalAlias
        val others = members.values.filter { it.userId != myUserId }
        return when {
            others.size == 1 -> others.first().displayName
            others.size in 2..3 -> others.joinToString(", ") { it.displayName }
            others.size > 3 -> "${others.take(2).joinToString(", ") { it.displayName }} +${others.size - 2}"
            heroIds.isNotEmpty() -> heroIds.joinToString(", ") { id ->
                members[id]?.displayName ?: id.substringBefore(':').removePrefix("@")
            }
            members.containsKey(myUserId) -> members[myUserId]?.displayName ?: myUserId.substringBefore(':').removePrefix("@")
            else -> roomId.substringBefore(':').ifBlank { "Empty room" }
        }
    }

    private fun resolveDirectHeroAvatar(
        isDirect: Boolean,
        members: Map<String, RoomMember>,
        myUserId: String
    ): String? {
        if (!isDirect) return null
        return members.values.firstOrNull { it.userId != myUserId }?.avatarMxc
    }

    private fun formatPreview(msg: TimelineMessage): String {
        return when (msg.msgType) {
            "m.image" -> "Photo: ${msg.body}".trim()
            "m.video" -> "Video: ${msg.body}".trim()
            "m.audio" -> if (msg.isVoiceMessage) "Voice message" else "Audio message"
            "m.file" -> "File: ${msg.body}".trim()
            "m.encrypted" -> "Encrypted message"
            "m.redacted" -> "Message removed"
            else -> msg.body.replace('\n', ' ')
        }
    }

    private fun stripReplyFallback(body: String): String {
        if (!body.startsWith("> ")) return body
        val lines = body.lines()
        val firstNonQuote = lines.indexOfFirst { !it.startsWith(">") }
        if (firstNonQuote <= 0) return body
        return lines.drop(firstNonQuote).joinToString("\n").trimStart('\n')
    }
}

private fun JsonObject.optObject(key: String): JsonObject? {
    val el = get(key) ?: return null
    return if (el.isJsonObject) el.asJsonObject else null
}

private fun JsonObject.optArray(key: String): JsonArray? {
    val el = get(key) ?: return null
    return if (el.isJsonArray) el.asJsonArray else null
}

private fun JsonObject.optString(key: String): String? {
    val el = get(key) ?: return null
    return if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString else null
}

private fun JsonObject.optLong(key: String): Long? {
    val el = get(key) ?: return null
    return if (el.isJsonPrimitive && el.asJsonPrimitive.isNumber) el.asLong else null
}

private fun JsonObject.optInt(key: String): Int? {
    val el = get(key) ?: return null
    return if (el.isJsonPrimitive && el.asJsonPrimitive.isNumber) el.asInt else null
}

private fun JsonElement.asJsonObjectOrNull(): JsonObject? =
    if (isJsonObject) asJsonObject else null

private fun JsonElement.asJsonArrayOrNull(): JsonArray? =
    if (isJsonArray) asJsonArray else null

private fun JsonElement.asStringOrNull(): String? =
    if (isJsonPrimitive && asJsonPrimitive.isString) asString else null
