package com.semyqofu.secuex.matrix

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixSyncParserTest {

    private val myUserId = "@me:matrix.org"

    @Test
    fun parsesJoinedRoomMessagesRepliesReactionsAndEdits() {
        val syncJson = JsonParser.parseString(
            """
            {
              "next_batch": "s100_1",
              "account_data": {
                "events": [
                  {
                    "type": "m.direct",
                    "content": {
                      "@alice:matrix.org": ["!dm1:matrix.org"]
                    }
                  }
                ]
              },
              "rooms": {
                "join": {
                  "!dm1:matrix.org": {
                    "state": {
                      "events": [
                        {
                          "type": "m.room.member",
                          "state_key": "@alice:matrix.org",
                          "content": {"membership": "join", "displayname": "Alice"}
                        },
                        {
                          "type": "m.room.member",
                          "state_key": "@me:matrix.org",
                          "content": {"membership": "join", "displayname": "Me"}
                        }
                      ]
                    },
                    "timeline": {
                      "prev_batch": "t_prev_1",
                      "events": [
                        {
                          "event_id": "${'$'}e1",
                          "type": "m.room.message",
                          "sender": "@alice:matrix.org",
                          "origin_server_ts": 1000,
                          "content": {"msgtype": "m.text", "body": "Hello world"}
                        },
                        {
                          "event_id": "${'$'}e2",
                          "type": "m.room.message",
                          "sender": "@me:matrix.org",
                          "origin_server_ts": 2000,
                          "content": {
                            "msgtype": "m.text",
                            "body": "> <@alice:matrix.org> Hello world\n\nHi Alice!",
                            "m.relates_to": {"m.in_reply_to": {"event_id": "${'$'}e1"}}
                          }
                        },
                        {
                          "event_id": "${'$'}react1",
                          "type": "m.reaction",
                          "sender": "@alice:matrix.org",
                          "origin_server_ts": 2500,
                          "content": {
                            "m.relates_to": {
                              "rel_type": "m.annotation",
                              "event_id": "${'$'}e2",
                              "key": "🔥"
                            }
                          }
                        },
                        {
                          "event_id": "${'$'}edit1",
                          "type": "m.room.message",
                          "sender": "@alice:matrix.org",
                          "origin_server_ts": 3000,
                          "content": {
                            "msgtype": "m.text",
                            "body": "* Hello Matrix!",
                            "m.new_content": {"msgtype": "m.text", "body": "Hello Matrix!"},
                            "m.relates_to": {"rel_type": "m.replace", "event_id": "${'$'}e1"}
                          }
                        }
                      ]
                    },
                    "unread_notifications": {
                      "notification_count": 1,
                      "highlight_count": 0
                    },
                    "ephemeral": {
                      "events": [
                        {
                          "type": "m.typing",
                          "content": {"user_ids": ["@alice:matrix.org", "@me:matrix.org"]}
                        }
                      ]
                    }
                  }
                },
                "invite": {
                  "!inv1:matrix.org": {
                    "invite_state": {
                      "events": [
                        {
                          "type": "m.room.name",
                          "content": {"name": "Kotlin Lounge"}
                        },
                        {
                          "type": "m.room.member",
                          "state_key": "@me:matrix.org",
                          "sender": "@bob:matrix.org",
                          "content": {"membership": "invite"}
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()
        ).asJsonObject

        val state = MatrixSyncParser.applySyncResponse(MatrixStoreState(), syncJson, myUserId)
        assertEquals("s100_1", state.nextBatch)
        assertEquals(2, state.rooms.size)

        val dmRoom = state.rooms["!dm1:matrix.org"]!!
        assertEquals("Alice", dmRoom.summary.name)
        assertTrue(dmRoom.summary.isDirect)
        assertEquals(1, dmRoom.summary.unreadCount)
        assertEquals(listOf("@alice:matrix.org"), dmRoom.summary.typingUserIds)
        assertEquals(2, dmRoom.messages.size)

        val firstMsg = dmRoom.messages[0]
        assertEquals("Hello Matrix!", firstMsg.body)
        assertTrue(firstMsg.isEdited)

        val secondMsg = dmRoom.messages[1]
        assertEquals("Hi Alice!", secondMsg.body)
        assertEquals("${'$'}e1", secondMsg.replyToEventId)
        assertEquals("Alice", secondMsg.replyToSenderName)
        assertEquals(1, secondMsg.reactions.size)
        assertEquals("🔥", secondMsg.reactions[0].emoji)
        assertFalse(secondMsg.reactions[0].reactedByMe)

        val inviteRoom = state.rooms["!inv1:matrix.org"]!!
        assertEquals(RoomMembership.INVITE, inviteRoom.summary.membership)
        assertEquals("Kotlin Lounge", inviteRoom.summary.name)
    }

    @Test
    fun resolvesMxcUrlsForAuthenticatedAndLegacyEndpoints() {
        val authUrl = MxcUrlResolver.toDownloadUrlJvm(
            mxcUrl = "mxc://matrix.org/abc123",
            homeserverUrl = "https://matrix-client.matrix.org/",
            useAuthenticatedEndpoint = true
        )
        assertEquals(
            "https://matrix-client.matrix.org/_matrix/client/v1/media/download/matrix.org/abc123",
            authUrl
        )

        val legacyUrl = MxcUrlResolver.toDownloadUrlJvm(
            mxcUrl = "mxc://matrix.org/abc123",
            homeserverUrl = "https://matrix.org",
            useAuthenticatedEndpoint = false
        )
        assertEquals(
            "https://matrix.org/_matrix/media/v3/download/matrix.org/abc123",
            legacyUrl
        )
    }

    @Test
    fun replacesOptimisticMessageByTxnIdAndPreservesStableKey() {
        val initial = MatrixStoreState(
            rooms = mapOf(
                "!room1:matrix.org" to RoomStateData(
                    summary = RoomSummary(roomId = "!room1:matrix.org", name = "Room"),
                    messages = listOf(
                        TimelineMessage(
                            eventId = "local_txn_abc",
                            roomId = "!room1:matrix.org",
                            senderId = myUserId,
                            senderName = "Me",
                            timestamp = 1000L,
                            body = "Instant message",
                            deliveryStatus = DeliveryStatus.SENDING,
                            localTxnId = "txn_abc"
                        )
                    )
                )
            )
        )

        val syncJson = JsonParser.parseString(
            """
            {
              "next_batch": "s200",
              "rooms": {
                "join": {
                  "!room1:matrix.org": {
                    "timeline": {
                      "events": [
                        {
                          "event_id": "${'$'}server_ev_1",
                          "type": "m.room.message",
                          "sender": "@me:matrix.org",
                          "origin_server_ts": 1050,
                          "content": {"msgtype": "m.text", "body": "Instant message"},
                          "unsigned": {"transaction_id": "txn_abc"}
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()
        ).asJsonObject

        val updated = MatrixSyncParser.applySyncResponse(initial, syncJson, myUserId)
        val msgs = updated.rooms["!room1:matrix.org"]!!.messages
        assertEquals(1, msgs.size)
        assertEquals("${'$'}server_ev_1", msgs[0].eventId)
        assertEquals("txn_abc", msgs[0].localTxnId)
        assertEquals(DeliveryStatus.SENT, msgs[0].deliveryStatus)
    }
}
