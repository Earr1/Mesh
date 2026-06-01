package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.ChatDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.*

class ChatRepository(private val context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.chatDao()

    companion object {
        const val MAX_CONNECT_RANGE = 70.0f // 70 meters / 200 feet
    }

    // Flows
    fun getProfileFlow(): Flow<UserProfileEntity?> = dao.getProfileFlow()
    fun getAllPeersFlow(): Flow<List<PeerEntity>> = dao.getAllPeersFlow()
    fun getSavedContactsFlow(): Flow<List<PeerEntity>> = dao.getSavedContactsFlow()
    fun getAllSessionsFlow(): Flow<List<ChatSessionEntity>> = dao.getAllSessionsFlow()
    fun getMessagesFlow(sessionId: String): Flow<List<MessageEntity>> = dao.getMessagesForSessionFlow(sessionId)

    suspend fun getProfile(): UserProfileEntity? = dao.getProfile()

    // Initialize the profile and populate default nodes if empty
    suspend fun initDatabase(username: String) {
        val currentProfile = dao.getProfile()
        if (currentProfile == null) {
            val userId = "me_" + UUID.randomUUID().toString().take(6)
            dao.insertProfile(UserProfileEntity(userId, username, System.currentTimeMillis()))
            populateDefaultPeers()
            setupDefaultRooms()
        } else {
            // Update the display name
            dao.insertProfile(currentProfile.copy(displayName = username))
        }
    }

    private suspend fun populateDefaultPeers() {
        if (dao.getAllPeers().isEmpty()) {
            val testPeers = listOf(
                PeerEntity(
                    peerId = "alice",
                    displayName = "Alice",
                    connectionType = "BLUETOOTH",
                    isOnline = true,
                    isSavedContact = true,
                    distanceMeters = 30f, // 30m is within 70m -> direct connection
                    angleDegree = 30f,
                    lastSeenTimestamp = System.currentTimeMillis()
                ),
                PeerEntity(
                    peerId = "bob",
                    displayName = "Bob",
                    connectionType = "WI_FI",
                    isOnline = true,
                    isSavedContact = true,
                    distanceMeters = 80f, // 80m from us. Bob-Alice is ~50m -> Alice can repeat to Bob!
                    angleDegree = 40f,
                    lastSeenTimestamp = System.currentTimeMillis()
                ),
                PeerEntity(
                    peerId = "charlie",
                    displayName = "Charlie",
                    connectionType = "BLUETOOTH",
                    isOnline = true,
                    isSavedContact = true,
                    distanceMeters = 135f, // 135m from us. Charlie-Bob is ~55m -> Bob can repeat to Charlie!
                    angleDegree = 50f,
                    lastSeenTimestamp = System.currentTimeMillis()
                ),
                PeerEntity(
                    peerId = "diana",
                    displayName = "Diana",
                    connectionType = "WI_FI",
                    isOnline = false, // starts offline to test offline queueing
                    isSavedContact = false,
                    distanceMeters = 50f, // 50m from us but offline
                    angleDegree = 280f,
                    lastSeenTimestamp = System.currentTimeMillis()
                )
            )
            dao.insertPeers(testPeers)
        }
    }

    private suspend fun setupDefaultRooms() {
        if (dao.getSessionById("nearby_public_room") == null) {
            dao.insertSession(
                ChatSessionEntity(
                    sessionId = "nearby_public_room",
                    roomName = "Nearby Public Room",
                    lastMessageText = "Welcome to the offline chat room! Send messages here to anyone nearby.",
                    lastMessageTime = System.currentTimeMillis(),
                    isOnlineRoom = false,
                    isPublicNearbyRoom = true
                )
            )
        }
        if (dao.getSessionById("global_wifi_room") == null) {
            dao.insertSession(
                ChatSessionEntity(
                    sessionId = "global_wifi_room",
                    roomName = "Global Wi-Fi Room",
                    lastMessageText = "Connected to standard Wi-Fi. Chat with users worldwide!",
                    lastMessageTime = System.currentTimeMillis(),
                    isOnlineRoom = true,
                    isPublicNearbyRoom = false
                )
            )
        }
    }

    // Mathematical calculations for coordinates
    // Convert Polar (distance, angle) to Cartesian (x, y)
    private fun getCartesianCoords(dist: Float, angleDeg: Float): Pair<Float, Float> {
        val rad = Math.toRadians(angleDeg.toDouble())
        val x = dist * cos(rad).toFloat()
        val y = dist * sin(rad).toFloat()
        return Pair(x, y)
    }

    // Distance between any two nodes
    fun calculateDistanceBetween(p1: PeerEntity, p2: PeerEntity): Float {
        val (x1, y1) = getCartesianCoords(p1.distanceMeters, p1.angleDegree)
        val (x2, y2) = getCartesianCoords(p2.distanceMeters, p2.angleDegree)
        return sqrt((x1 - x2).pow(2) + (y1 - y2).pow(2))
    }

    // Distance from Me (0, 0) to a Peer
    fun calculateDistanceFromMe(p: PeerEntity): Float {
        return p.distanceMeters
    }

    // Finding path with Breadth-First Search (BFS)
    // Returns list of PeerEntity representing hops, or empty if target is unreachable
    suspend fun findMeshPathTo(targetPeerId: String): List<PeerEntity> {
        val target = dao.getPeerById(targetPeerId) ?: return emptyList()
        if (!target.isOnline) return emptyList()

        // If target is closer than 70 meters directly, it's 1-hop (direct)
        if (target.distanceMeters <= MAX_CONNECT_RANGE) {
            return listOf(target)
        }

        val allPeers = dao.getAllPeers().filter { it.isOnline }
        
        // Map of peerId -> parent peer in path
        val parentMap = mutableMapOf<String, PeerEntity>()
        val queue = ArrayDeque<PeerEntity>()
        val visited = mutableSetOf<String>()

        // Find which peers Me can reach directly (distance <= 70m)
        val directPeers = allPeers.filter { it.distanceMeters <= MAX_CONNECT_RANGE }
        for (peer in directPeers) {
            queue.add(peer)
            visited.add(peer.peerId)
        }

        var found = false
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current.peerId == targetPeerId) {
                found = true
                break
            }

            // Find neighbors of 'current' (peers within 70m of 'current' that aren't visited yet)
            for (neighbor in allPeers) {
                if (neighbor.peerId !in visited) {
                    val dist = calculateDistanceBetween(current, neighbor)
                    if (dist <= MAX_CONNECT_RANGE) {
                        visited.add(neighbor.peerId)
                        parentMap[neighbor.peerId] = current
                        queue.add(neighbor)
                    }
                }
            }
        }

        if (!found && !visited.contains(targetPeerId)) {
            // Target is unreachable
            return emptyList()
        }

        // Reconstruct path
        val path = mutableListOf<PeerEntity>()
        var curr: PeerEntity? = allPeers.find { it.peerId == targetPeerId }
        while (curr != null) {
            path.add(0, curr)
            curr = parentMap[curr.peerId]
        }
        return path
    }

    // Send logic showing daisy chained messaging and queuing
    suspend fun sendMessage(
        sessionId: String,
        text: String,
        isAttachment: Boolean = false,
        fileName: String? = null,
        fileSize: Long = 0L,
        isSimulatedIncoming: Boolean = false
    ) {
        val profile = dao.getProfile()
        val senderId = if (isSimulatedIncoming) sessionId else (profile?.userId ?: "me")
        val senderName = if (isSimulatedIncoming) {
            val peer = dao.getPeerById(sessionId)
            peer?.displayName ?: "Friend"
        } else {
            profile?.displayName ?: "Me"
        }

        val isOnlineRoom = sessionId == "global_wifi_room"
        val isPublicNearbyRoom = sessionId == "nearby_public_room"

        // Create ChatSession if it doesn't exist
        var session = dao.getSessionById(sessionId)
        if (session == null) {
            val isOnline = isOnlineRoom
            val isPublic = isPublicNearbyRoom
            val name = if (isPublic) "Nearby Room" else if (isOnline) "Global Room" else {
                val peer = dao.getPeerById(sessionId)
                peer?.displayName ?: "Chat"
            }
            session = ChatSessionEntity(
                sessionId = sessionId,
                roomName = name,
                lastMessageText = text,
                lastMessageTime = System.currentTimeMillis(),
                isOnlineRoom = isOnline,
                isPublicNearbyRoom = isPublic
            )
            dao.insertSession(session)
        } else {
            dao.insertSession(
                session.copy(
                    lastMessageText = if (isAttachment) "Sent a file: $fileName" else text,
                    lastMessageTime = System.currentTimeMillis()
                )
            )
        }

        if (isOnlineRoom || isPublicNearbyRoom) {
            // Public room, standard flow
            val msg = MessageEntity(
                sessionId = sessionId,
                senderId = senderId,
                senderName = senderName,
                textPayload = text,
                timestamp = System.currentTimeMillis(),
                isAttachment = isAttachment,
                fileName = fileName,
                fileSize = fileSize,
                deliveryStatus = "DELIVERED",
                isHop = false,
                hopCount = 0,
                hopPath = null
            )
            dao.insertMessage(msg)

            if (!isSimulatedIncoming && isOnlineRoom) {
                // Simulate quick global bot replies
                delay(1200)
                simulateGlobalReply()
            }
            return
        }

        // Direct Private peer messaging
        val peer = dao.getPeerById(sessionId)
        if (peer == null) return

        // Compute if they are connected or if we have a path
        val path = findMeshPathTo(sessionId)
        val isOnline = peer.isOnline

        val deliveryStatus = when {
            isSimulatedIncoming -> "DELIVERED"
            path.isNotEmpty() -> "HOPPING" // will transition to DELIVERED soon
            else -> "QUEUED" // recipient offline or too far with no pathway nodes
        }

        val isHop = path.size > 1
        val hopCount = if (path.isNotEmpty()) path.size - 1 else 0
        val hopPath = if (isHop) {
            path.dropLast(1).joinToString(" → ") { it.displayName }
        } else null

        val localMsg = MessageEntity(
            sessionId = sessionId,
            senderId = senderId,
            senderName = senderName,
            textPayload = text,
            timestamp = System.currentTimeMillis(),
            isAttachment = isAttachment,
            fileName = fileName,
            fileSize = fileSize,
            deliveryStatus = deliveryStatus,
            isHop = isHop,
            hopCount = hopCount,
            hopPath = hopPath
        )

        val insertedId = dao.insertMessage(localMsg).toInt()

        if (!isSimulatedIncoming) {
            if (deliveryStatus == "HOPPING") {
                // Simulate step-by-step daisy-chain hops with small delays so users can watch it!
                for (i in 0 until path.size) {
                    delay(800) // 800ms per hop
                }
                // Mark delivered
                dao.updateMessageDeliveryStatus(insertedId, "DELIVERED")
                // Trigger auto response from peer
                delay(1000)
                simulatePeerReply(peer, text)
            } else if (deliveryStatus == "QUEUED") {
                // Keep queued. We'll check again if the path opens up later.
            } else {
                // Direct delivery
                delay(500)
                dao.updateMessageDeliveryStatus(insertedId, "DELIVERED")
                delay(1000)
                simulatePeerReply(peer, text)
            }
        }
    }

    // Try transmitting queued messages if a path is opened
    suspend fun checkAndDeliverQueuedMessages(sessionId: String) {
        val path = findMeshPathTo(sessionId)
        if (path.isNotEmpty()) {
            val queued = dao.getQueuedMessagesForSession(sessionId)
            for (msg in queued) {
                // Update message from queued to hopping or delivered
                val isHop = path.size > 1
                val hopCount = path.size - 1
                val hopPath = if (isHop) {
                    path.dropLast(1).joinToString(" → ") { it.displayName }
                } else null

                // Perform simulated hop transmission
                for (i in 0 until path.size) {
                    delay(500)
                }

                // Update database
                dao.insertMessage(
                    msg.copy(
                        deliveryStatus = "DELIVERED",
                        isHop = isHop,
                        hopCount = hopCount,
                        hopPath = hopPath
                    )
                )

                // Trigger automated reply
                delay(800)
                val peer = dao.getPeerById(sessionId)
                if (peer != null) {
                    simulatePeerReply(peer, msg.textPayload)
                }
            }
        }
    }

    private suspend fun simulateGlobalReply() {
        val replies = listOf(
            "Hi there! This is Charlie chatting from the other side of town.",
            "Wow, does this work without a cellular tower or internet?",
            "Yes! The people nearby are helping route my files safely.",
            "Glad to be connected! Standard Wi-Fi is so fast."
        )
        val testNames = listOf("Alex", "Jordan", "Sam", "Taylor")
        val randomIdx = (0..3).random()
        
        sendMessage(
            sessionId = "global_wifi_room",
            text = replies[randomIdx],
            isSimulatedIncoming = true
        )
    }

    private suspend fun simulatePeerReply(peer: PeerEntity, originalMsg: String) {
        val response = when {
            originalMsg.contains("hello", true) || originalMsg.contains("hi", true) -> {
                "Hey! Got your message through the Mesh nearby!"
            }
            originalMsg.contains("file", true) || originalMsg.contains("photo", true) -> {
                "Awesome file! It arrived perfectly with zero signal errors."
            }
            originalMsg.contains("how", true) -> {
                "I am doing great! Mesh networking is amazing."
            }
            else -> {
                "Replying back! Got your message: \"$originalMsg\"."
            }
        }

        // Insert as incoming message
        sendMessage(
            sessionId = peer.peerId,
            text = response,
            isSimulatedIncoming = true
        )
    }

    // Peer management API
    suspend fun addNewPeer(name: String, distance: Float, type: String) {
        val peerId = "peer_" + UUID.randomUUID().toString().take(6)
        val angle = (1..359).random().toFloat()
        val entity = PeerEntity(
            peerId = peerId,
            displayName = name,
            connectionType = type,
            isOnline = true,
            isSavedContact = true,
            distanceMeters = distance,
            angleDegree = angle,
            lastSeenTimestamp = System.currentTimeMillis()
        )
        dao.insertPeer(entity)

        // Make a chat session
        dao.insertSession(
            ChatSessionEntity(
                sessionId = peerId,
                roomName = name,
                lastMessageText = "Added as a friend nearby.",
                lastMessageTime = System.currentTimeMillis(),
                isOnlineRoom = false,
                isPublicNearbyRoom = false
            )
        )
    }

    suspend fun setPeerOnline(peerId: String, online: Boolean) {
        dao.updatePeerStatus(peerId, online)
        if (online) {
            // Try delivering messages that were waiting
            checkAndDeliverQueuedMessages(peerId)
        }
    }

    suspend fun setPeerDistance(peerId: String, distance: Float) {
        dao.updatePeerDistance(peerId, distance)
        // If moved closer, try delivering queued files
        if (distance <= MAX_CONNECT_RANGE) {
            checkAndDeliverQueuedMessages(peerId)
        }
    }

    suspend fun saveContact(peerId: String, saved: Boolean) {
        dao.updatePeerSavedStatus(peerId, saved)
    }

    suspend fun removePeer(peerId: String) {
        dao.deletePeer(peerId)
    }
}
