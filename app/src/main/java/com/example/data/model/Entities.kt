package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey
    val userId: String,
    val displayName: String,
    val registeredAt: Long
)

@Entity(tableName = "peers")
data class PeerEntity(
    @PrimaryKey
    val peerId: String,
    val displayName: String,
    val connectionType: String, // "BLUETOOTH" or "WI_FI"
    val isOnline: Boolean,
    val isSavedContact: Boolean,
    val distanceMeters: Float, // distance to simulate 0-200 meters (within or beyond 70 meters/200 feet)
    val angleDegree: Float,    // angle on the radar (0 to 360) for visual placement
    val lastSeenTimestamp: Long
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey
    val sessionId: String, // peerId, publicRoomId, or onlineRoomId
    val roomName: String,
    val lastMessageText: String,
    val lastMessageTime: Long,
    val isOnlineRoom: Boolean,
    val isPublicNearbyRoom: Boolean
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true)
    val messageId: Int = 0,
    val sessionId: String,
    val senderId: String,
    val senderName: String,
    val textPayload: String,
    val timestamp: Long,
    val isAttachment: Boolean,
    val fileName: String? = null,
    val fileSize: Long = 0L,
    val deliveryStatus: String, // "QUEUED", "DELIVERED", "HOPPING"
    val isHop: Boolean = false,
    val hopCount: Int = 0,
    val hopPath: String? = null // Comma-separated list of jump points, e.g. "Bobby, Claire"
)
