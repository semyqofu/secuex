package com.semyqofu.secuex.matrix

object DemoMatrixData {
    const val DEMO_USER_ID = "@you:matrix.org"

    fun createDemoSession(): MatrixSession = MatrixSession(
        homeserverUrl = "https://matrix.org",
        userId = DEMO_USER_ID,
        accessToken = "demo_token",
        deviceId = "SECUEX_DEMO",
        displayName = "Alex (Demo)",
        isDemo = true
    )

    fun createInitialStore(): MatrixStoreState {
        val now = System.currentTimeMillis()
        val aliceId = "@alice:matrix.org"
        val leoId = "@leo:mozilla.org"
        val saraId = "@sara:kde.org"

        val dmMembers = mapOf(
            DEMO_USER_ID to RoomMember(DEMO_USER_ID, "Alex"),
            aliceId to RoomMember(aliceId, "Alice")
        )
        val dmMessages = listOf(
            TimelineMessage(
                eventId = "\$dm1",
                roomId = "!dm_alice:matrix.org",
                senderId = aliceId,
                senderName = "Alice",
                timestamp = now - 3_600_000L,
                body = "Hey! Have you tried the new Material 3 Expressive build of Secuex?"
            ),
            TimelineMessage(
                eventId = "\$dm2",
                roomId = "!dm_alice:matrix.org",
                senderId = DEMO_USER_ID,
                senderName = "Alex",
                timestamp = now - 3_420_000L,
                body = "Just launched it on my phone — the spring physics and morphing shapes feel super snappy.",
                reactions = listOf(MessageReaction("🔥", 1, false), MessageReaction("❤️", 1, true, "\$r1"))
            ),
            TimelineMessage(
                eventId = "\$dm3",
                roomId = "!dm_alice:matrix.org",
                senderId = aliceId,
                senderName = "Alice",
                timestamp = now - 1_800_000L,
                body = "Also replies and reactions work right inline!",
                replyToEventId = "\$dm2",
                replyToSenderName = "Alex",
                replyToBody = "Just launched it on my phone — the spring physics and morphing shapes feel super snappy."
            ),
            TimelineMessage(
                eventId = "\$dm4",
                roomId = "!dm_alice:matrix.org",
                senderId = aliceId,
                senderName = "Alice",
                timestamp = now - 240_000L,
                body = "Send me a message or tap a bubble to test reactions ✨"
            )
        )

        val designMembers = mapOf(
            DEMO_USER_ID to RoomMember(DEMO_USER_ID, "Alex"),
            aliceId to RoomMember(aliceId, "Alice"),
            leoId to RoomMember(leoId, "Leo"),
            saraId to RoomMember(saraId, "Sara")
        )
        val designMessages = listOf(
            TimelineMessage(
                eventId = "\$des1",
                roomId = "!secuex_design:matrix.org",
                senderId = leoId,
                senderName = "Leo",
                timestamp = now - 7_200_000L,
                body = "Uploaded the new M3E shape tokens: 22dp outer bubble radius, 6dp grouped inner radius."
            ),
            TimelineMessage(
                eventId = "\$des2",
                roomId = "!secuex_design:matrix.org",
                senderId = saraId,
                senderName = "Sara",
                timestamp = now - 7_000_000L,
                body = "And the wavy sync indicator + MaterialShapes avatars look unmistakable compared to standard Material 3.",
                reactions = listOf(MessageReaction("👍", 3, true, "\$r2"), MessageReaction("🎨", 2, false))
            ),
            TimelineMessage(
                eventId = "\$des3",
                roomId = "!secuex_design:matrix.org",
                senderId = aliceId,
                senderName = "Alice",
                timestamp = now - 900_000L,
                body = "Remember to check dark mode contrast and Dynamic Color on Android 16!"
            )
        )

        val matrixHqMembers = mapOf(
            DEMO_USER_ID to RoomMember(DEMO_USER_ID, "Alex"),
            leoId to RoomMember(leoId, "Leo"),
            saraId to RoomMember(saraId, "Sara")
        )
        val matrixHqMessages = listOf(
            TimelineMessage(
                eventId = "\$hq1",
                roomId = "!matrix_hq:matrix.org",
                senderId = saraId,
                senderName = "Sara",
                timestamp = now - 10_800_000L,
                body = "Welcome to Matrix HQ! Pure Kotlin Client-Server v3 sync is active."
            ),
            TimelineMessage(
                eventId = "\$hq2",
                roomId = "!matrix_hq:matrix.org",
                senderId = leoId,
                senderName = "Leo",
                timestamp = now - 5_400_000L,
                body = "Tip: You can sign out in Settings anytime to log into your real homeserver."
            )
        )

        val inviteRoom = RoomStateData(
            summary = RoomSummary(
                roomId = "!kotlin_club:matrix.org",
                name = "Kotlin Compose Expressive",
                topic = "Building expressive Android UIs",
                isDirect = false,
                membership = RoomMembership.INVITE,
                inviterId = leoId,
                lastMessagePreview = "Invited by Leo",
                lastEventTimestamp = now - 60_000L,
                memberCount = 42
            )
        )

        return MatrixStoreState(
            nextBatch = "demo_batch_1",
            directRoomIds = setOf("!dm_alice:matrix.org"),
            rooms = mapOf(
                "!dm_alice:matrix.org" to RoomStateData(
                    summary = RoomSummary(
                        roomId = "!dm_alice:matrix.org",
                        name = "Alice",
                        isDirect = true,
                        unreadCount = 2,
                        lastMessagePreview = dmMessages.last().body,
                        lastMessageSender = "Alice",
                        lastEventTimestamp = dmMessages.last().timestamp,
                        typingUserIds = listOf(aliceId),
                        memberCount = 2
                    ),
                    messages = dmMessages,
                    members = dmMembers
                ),
                "!secuex_design:matrix.org" to RoomStateData(
                    summary = RoomSummary(
                        roomId = "!secuex_design:matrix.org",
                        name = "Secuex M3E Design",
                        topic = "Material 3 Expressive patterns, motion & shapes",
                        canonicalAlias = "#secuex-design:matrix.org",
                        isDirect = false,
                        unreadCount = 1,
                        highlightCount = 1,
                        lastMessagePreview = designMessages.last().body,
                        lastMessageSender = "Alice",
                        lastEventTimestamp = designMessages.last().timestamp,
                        memberCount = 4
                    ),
                    messages = designMessages,
                    members = designMembers
                ),
                "!matrix_hq:matrix.org" to RoomStateData(
                    summary = RoomSummary(
                        roomId = "!matrix_hq:matrix.org",
                        name = "Matrix HQ",
                        canonicalAlias = "#matrix:matrix.org",
                        topic = "General Matrix protocol & federation chat",
                        isDirect = false,
                        unreadCount = 0,
                        lastMessagePreview = matrixHqMessages.last().body,
                        lastMessageSender = "Leo",
                        lastEventTimestamp = matrixHqMessages.last().timestamp,
                        memberCount = 128
                    ),
                    messages = matrixHqMessages,
                    members = matrixHqMembers
                ),
                "!kotlin_club:matrix.org" to inviteRoom
            )
        )
    }
}
