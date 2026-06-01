package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    // User Profile Actions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profiles LIMIT 1")
    suspend fun getProfile(): UserProfileEntity?

    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun getProfileFlow(): Flow<UserProfileEntity?>

    // Discovered Friends / Peers Actions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeer(peer: PeerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeers(peers: List<PeerEntity>)

    @Query("SELECT * FROM peers")
    fun getAllPeersFlow(): Flow<List<PeerEntity>>

    @Query("SELECT * FROM peers")
    suspend fun getAllPeers(): List<PeerEntity>

    @Query("SELECT * FROM peers WHERE isSavedContact = 1")
    fun getSavedContactsFlow(): Flow<List<PeerEntity>>

    @Query("SELECT * FROM peers WHERE peerId = :peerId")
    suspend fun getPeerById(peerId: String): PeerEntity?

    @Query("UPDATE peers SET isOnline = :isOnline WHERE peerId = :peerId")
    suspend fun updatePeerStatus(peerId: String, isOnline: Boolean)

    @Query("UPDATE peers SET isSavedContact = :isSaved WHERE peerId = :peerId")
    suspend fun updatePeerSavedStatus(peerId: String, isSaved: Boolean)

    @Query("UPDATE peers SET distanceMeters = :distance WHERE peerId = :peerId")
    suspend fun updatePeerDistance(peerId: String, distance: Float)

    @Query("DELETE FROM peers WHERE peerId = :peerId")
    suspend fun deletePeer(peerId: String)

    // Chat Rooms / Sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity)

    @Query("SELECT * FROM chat_sessions ORDER BY lastMessageTime DESC")
    fun getAllSessionsFlow(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE sessionId = :sessionId")
    suspend fun getSessionById(sessionId: String): ChatSessionEntity?

    @Query("UPDATE chat_sessions SET lastMessageText = :text, lastMessageTime = :time WHERE sessionId = :sessionId")
    suspend fun updateSessionLastMessage(sessionId: String, text: String, time: Long)

    // Message Logs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesForSessionFlow(sessionId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessagesForSession(sessionId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE deliveryStatus = 'QUEUED' AND sessionId = :sessionId")
    suspend fun getQueuedMessagesForSession(sessionId: String): List<MessageEntity>

    @Query("UPDATE messages SET deliveryStatus = :status WHERE messageId = :msgId")
    suspend fun updateMessageDeliveryStatus(msgId: Int, status: String)
}
