package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ChatRepository(application)

    // UI States
    val profileFlow = repository.getProfileFlow()
    val allPeersFlow = repository.getAllPeersFlow()
    val savedContactsFlow = repository.getSavedContactsFlow()
    val sessionsFlow = repository.getAllSessionsFlow()

    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _activePath = MutableStateFlow<List<PeerEntity>>(emptyList())
    val activePath: StateFlow<List<PeerEntity>> = _activePath.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // Setup default profile if absent
            repository.initDatabase("New User")
        }

        // Keep observing current session path in background
        viewModelScope.launch(Dispatchers.IO) {
            _activeSessionId.collectLatest { sId ->
                if (sId != null && sId != "global_wifi_room" && sId != "nearby_public_room") {
                    updateActiveMeshPath(sId)
                } else {
                    _activePath.value = emptyList()
                }
            }
        }
    }

    fun setupProfile(username: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.initDatabase(username)
        }
    }

    fun selectSession(sessionId: String?) {
        _activeSessionId.value = sessionId
        if (sessionId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                // Collect messages for this session
                repository.getMessagesFlow(sessionId).collectLatest { list ->
                    _messages.value = list
                }
            }
        }
    }

    fun sendMessage(text: String, isAttachment: Boolean = false, fileName: String? = null, fileSize: Long = 0L) {
        val sId = _activeSessionId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.sendMessage(sId, text, isAttachment, fileName, fileSize)
            updateActiveMeshPath(sId)
        }
    }

    fun updateActiveMeshPath(peerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = repository.findMeshPathTo(peerId)
            _activePath.value = path
        }
    }

    fun togglePeerOnline(peerId: String, isOnline: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPeerOnline(peerId, isOnline)
            val active = _activeSessionId.value
            if (active == peerId) {
                updateActiveMeshPath(peerId)
            }
        }
    }

    fun updatePeerDistance(peerId: String, distance: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPeerDistance(peerId, distance)
            val active = _activeSessionId.value
            if (active == peerId) {
                updateActiveMeshPath(peerId)
            }
        }
    }

    fun deletePeer(peerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removePeer(peerId)
            if (_activeSessionId.value == peerId) {
                _activeSessionId.value = null
            }
        }
    }

    fun starPeer(peerId: String, isStarred: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveContact(peerId, isStarred)
        }
    }

    fun addCustomPeer(name: String, distance: Float, connectionType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addNewPeer(name, distance, connectionType)
        }
    }
}
