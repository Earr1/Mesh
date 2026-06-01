package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeshMessengerApp(viewModel: ChatViewModel) {
    val profile by viewModel.profileFlow.collectAsState(null)
    val allPeers by viewModel.allPeersFlow.collectAsState(emptyList())
    val savedContacts by viewModel.savedContactsFlow.collectAsState(emptyList())
    val sessions by viewModel.sessionsFlow.collectAsState(emptyList())
    val activeSessionId by viewModel.activeSessionId.collectAsState(null)
    val activePath by viewModel.activePath.collectAsState(emptyList())

    val context = LocalContext.current
    var currentMainTab by remember { mutableIntStateOf(0) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    // If a session is open, display E2E Private Chat layout
    if (activeSessionId != null) {
        val currentSession = sessions.find { it.sessionId == activeSessionId }
        val peer = allPeers.find { it.peerId == activeSessionId }

        ChatScreen(
            viewModel = viewModel,
            sessionId = activeSessionId!!,
            roomName = currentSession?.roomName ?: peer?.displayName ?: "Chat",
            peer = peer,
            activePath = activePath,
            onBack = { viewModel.selectSession(null) }
        )
    } else {
        // App Dashboard
        Scaffold(
            topBar = {
                LargeTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Mesh",
                                fontWeight = FontWeight.Bold,
                                color = LuxuryGold,
                                fontSize = 24.sp
                            )
                            Text(
                                text = "No Internet Chat",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Edit Profile", tint = LuxuryGold)
                        }
                    },
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = DarkBg,
                        titleContentColor = CreatureWhiteText()
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = CardBg,
                    tonalElevation = 8.dp
                ) {
                    val tabs = listOf(
                        Triple(0, "Nearby Map", Icons.Default.Radar),
                        Triple(1, "Friends List", Icons.Default.People),
                        Triple(2, "Chatrooms", Icons.Default.Chat),
                        Triple(3, "Settings", Icons.Default.Settings)
                    )
                    tabs.forEach { (index, title, icon) ->
                        NavigationBarItem(
                            selected = currentMainTab == index,
                            onClick = { currentMainTab = index },
                            icon = { Icon(icon, contentDescription = title) },
                            label = { Text(title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DarkBg,
                                selectedTextColor = LuxuryGold,
                                indicatorColor = LuxuryGold,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            },
            containerColor = DarkBg
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentMainTab) {
                    0 -> RadarScreen(viewModel = viewModel, allPeers = allPeers)
                    1 -> FriendsListScreen(
                        viewModel = viewModel,
                        allPeers = allPeers,
                        onAddFriendClick = { showAddFriendDialog = true }
                    )
                    2 -> ChatRoomsScreen(viewModel = viewModel, sessions = sessions)
                    3 -> SettingsScreen(viewModel = viewModel, profile = profile)
                }
            }
        }
    }

    // Modal dialogue handlers
    if (showAddFriendDialog) {
        AddFriendDialog(
            onDismiss = { showAddFriendDialog = false },
            onConfirm = { name, dist, type ->
                viewModel.addCustomPeer(name, dist, type)
                showAddFriendDialog = false
                Toast.makeText(context, "Added $name nearby!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showEditProfileDialog) {
        var tempName by remember { mutableStateOf(profile?.displayName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = CardBg,
            title = { Text("Your Profile", color = LuxuryGold, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Change your display name as visible nearby.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CreamWhite,
                            unfocusedTextColor = CreamWhite,
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = BorderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempName.isNotBlank()) {
                        viewModel.setupProfile(tempName)
                        showEditProfileDialog = false
                    }
                }) {
                    Text("SAVE", color = LuxuryGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("CANCEL", color = TextMuted)
                }
            }
        )
    }
}

// Simple English colors helper
@Composable
fun CreatureWhiteText() = CreamWhite

@Composable
fun RadarScreen(viewModel: ChatViewModel, allPeers: List<PeerEntity>) {
    var selectedPeerForSimulator by remember { mutableStateOf<PeerEntity?>(null) }
    
    // Auto sync selected peer state changes
    val syncedPeer = allPeers.find { it.peerId == selectedPeerForSimulator?.peerId }
    if (syncedPeer != null && syncedPeer != selectedPeerForSimulator) {
        selectedPeerForSimulator = syncedPeer
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Simple header description box
        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = LuxuryGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Interactive Local Map",
                        fontWeight = FontWeight.Bold,
                        color = LuxuryGold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Phones connect directly under 70 meters. If far away, they daisy-chain to jump messages through friends!",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large Custom Radar Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            RadarCanvas(
                allPeers = allPeers,
                selectedPeer = selectedPeerForSimulator,
                onPeerClick = { peer ->
                    selectedPeerForSimulator = peer
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Dynamic Interactive Simulator Widget
        if (selectedPeerForSimulator != null) {
            val peer = selectedPeerForSimulator!!
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderBorderState(peer.isOnline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Simulate Connection: ${peer.displayName}",
                                fontWeight = FontWeight.Bold,
                                color = LuxuryGold,
                                fontSize = 14.sp
                            )
                            val directTag = if (peer.distanceMeters <= 70.0f) "In direct 70m range" else "Needs daisy chaining"
                            Text(
                                text = "Currently: ${peer.distanceMeters.toInt()} meters away • $directTag",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                        
                        // Online / Offline hardware switch
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = if (peer.isOnline) "Active" else "Off", fontSize = 11.sp, color = if (peer.isOnline) WifiGreen else SignalAlert)
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = peer.isOnline,
                                onCheckedChange = { isOnline ->
                                    viewModel.togglePeerOnline(peer.peerId, isOnline)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = WifiGreen,
                                    checkedTrackColor = WifiGreen.copy(alpha = 0.4f),
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = BorderColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Distance slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Far", fontSize = 10.sp, color = TextMuted)
                        Slider(
                            value = peer.distanceMeters,
                            onValueChange = { newDist ->
                                viewModel.updatePeerDistance(peer.peerId, newDist)
                            },
                            valueRange = 5f..150f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = LuxuryGold,
                                activeTrackColor = LuxuryGold,
                                inactiveTrackColor = BorderColor
                            )
                        )
                        Text("Near", fontSize = 10.sp, color = TextMuted)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { viewModel.selectSession(peer.peerId) },
                            enabled = peer.isOnline,
                            colors = ButtonDefaults.textButtonColors(contentColor = LuxuryGold)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Private Chat", fontSize = 11.sp)
                        }

                        TextButton(
                            onClick = { selectedPeerForSimulator = null },
                            colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)
                        ) {
                            Text("Close Panel", fontSize = 11.sp)
                        }
                    }
                }
            }
        } else {
            // Hint indicator
            Text(
                text = "Tap a friend's node on the map to control their distance & test connection limits!",
                color = TextMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

// Border color indicating connection health
@Composable
fun BorderBorderState(isOnline: Boolean): androidx.compose.foundation.BorderStroke {
    val color = if (isOnline) LuxuryGold.copy(alpha = 0.4f) else BorderColor
    return androidx.compose.foundation.BorderStroke(1.dp, color)
}

@Composable
fun RadarCanvas(
    allPeers: List<PeerEntity>,
    selectedPeer: PeerEntity?,
    onPeerClick: (PeerEntity) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(allPeers) {
                detectTapGestures { offset ->
                    // Detect item click on canvas based on proximity to node coordinate
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val maxRadius = size.width.coerceAtMost(size.height) / 2.2f

                    var clicked: PeerEntity? = null
                    var closestDist = Float.MAX_VALUE

                    for (peer in allPeers) {
                        val rad = Math.toRadians(peer.angleDegree.toDouble())
                        // Convert meters (0..150) to canvas scale
                        val fraction = (peer.distanceMeters / 150.0f).coerceIn(0.0f, 1.0f)
                        val r = fraction * maxRadius
                        val px = centerX + r * cos(rad).toFloat()
                        val py = centerY - r * sin(rad).toFloat()

                        val dist = (offset.x - px).pow(2) + (offset.y - py).pow(2)
                        if (dist < 400f * 400f && dist < closestDist) { // 20dp hit radius
                            closestDist = dist
                            clicked = peer
                        }
                    }

                    if (clicked != null) {
                        onPeerClick(clicked)
                    }
                }
            }
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val maxRadius = size.width.coerceAtMost(size.height) / 2.2f

        // Draw radial concentric grids
        val circles = listOf(
            Triple(0.25f, "35m", BorderColor.copy(alpha = 0.3f)),
            Triple(0.50f, "70m - Range Limit", LuxuryGold.copy(alpha = 0.3f)), // Direct link boundary
            Triple(1.00f, "150m Max", BorderColor.copy(alpha = 0.3f))
        )

        circles.forEach { (fraction, label, color) ->
            val radius = fraction * maxRadius
            drawCircle(
                color = color,
                radius = radius,
                style = Stroke(width = if (fraction == 0.5f) 2f else 1f)
            )
        }

        // Draw radar crosshairs
        drawLine(
            color = BorderColor.copy(alpha = 0.2f),
            start = Offset(centerX - maxRadius, centerY),
            end = Offset(centerX + maxRadius, centerY),
            strokeWidth = 1f
        )
        drawLine(
            color = BorderColor.copy(alpha = 0.2f),
            start = Offset(centerX, centerY - maxRadius),
            end = Offset(centerX, centerY + maxRadius),
            strokeWidth = 1f
        )

        // Draw Me (Center point)
        drawCircle(
            color = PureGold,
            radius = 8.dp.toPx(),
            center = Offset(centerX, centerY)
        )
        drawCircle(
            color = PureGold.copy(alpha = 0.2f),
            radius = 16.dp.toPx(),
            center = Offset(centerX, centerY)
        )

        // Draw connections / Daisy Chains
        // We will trace active chains
        // For simple visualization, draw direct lines from Me to direct peers under 70m
        // And draw path extensions from direct peers to peers outside 70m but near them
        allPeers.forEach { peer ->
            if (peer.isOnline) {
                val rad = Math.toRadians(peer.angleDegree.toDouble())
                val fraction = (peer.distanceMeters / 150.0f).coerceIn(0.0f, 1.0f)
                val r = fraction * maxRadius
                val px = centerX + r * cos(rad).toFloat()
                val py = centerY - r * sin(rad).toFloat()

                // Direct Line for range under 70m
                if (peer.distanceMeters <= 70f) {
                    drawLine(
                        color = WifiGreen.copy(alpha = 0.5f),
                        start = Offset(centerX, centerY),
                        end = Offset(px, py),
                        strokeWidth = 2f
                    )
                } else {
                    // Try to find if hops chain it to something else
                    // For demo, if Alice carries Bob (dist Bob-Alice <= 70m), draw line Bob -> Alice
                    val nearbyCarriers = allPeers.filter { it.peerId != peer.peerId && it.isOnline && it.distanceMeters <= 70f }
                    for (carrier in nearbyCarriers) {
                        // calculate real distance between carrier and peer
                        val crad = Math.toRadians(carrier.angleDegree.toDouble())
                        val cf = (carrier.distanceMeters / 150.0f).coerceIn(0.0f, 1.0f) * maxRadius
                        val cx = centerX + cf * cos(crad).toFloat()
                        val cy = centerY - cf * sin(crad).toFloat()

                        val distSq = (px - cx).pow(2) + (py - cy).pow(2)
                        // Canvas scale factor map: meter space -> canvas space
                        // px per meter = maxRadius / 150f
                        val limitPx = 70f * (maxRadius / 150f)
                        if (distSq <= limitPx * limitPx) {
                            // Link exists! Draw hop line in blue indicating relay
                            drawLine(
                                color = BluetoothBlue.copy(alpha = 0.5f),
                                start = Offset(cx, cy),
                                end = Offset(px, py),
                                strokeWidth = 2f
                            )
                        }
                    }
                }
            }
        }

        // Draw Peer Nodes
        allPeers.forEach { peer ->
            val rad = Math.toRadians(peer.angleDegree.toDouble())
            val fraction = (peer.distanceMeters / 150.0f).coerceIn(0.0f, 1.0f)
            val r = fraction * maxRadius
            val px = centerX + r * cos(rad).toFloat()
            val py = centerY - r * sin(rad).toFloat()

            // Calculate status color
            val nodeColor = when {
                !peer.isOnline -> SignalAlert.copy(alpha = 0.6f)
                peer.distanceMeters <= 70f -> WifiGreen
                else -> {
                    // Is bridged?
                    val reachable = allPeers.any {
                        it.isOnline && it.distanceMeters <= 70f &&
                        sqrt((px - (centerX + (it.distanceMeters / 150 * maxRadius) * cos(Math.toRadians(it.angleDegree.toDouble()))).toFloat()).pow(2) +
                        (py - (centerY - (it.distanceMeters / 150 * maxRadius) * sin(Math.toRadians(it.angleDegree.toDouble()))).toFloat()).pow(2)) <= 70f * (maxRadius / 150f)
                    }
                    if (reachable) BluetoothBlue else TextMuted
                }
            }

            // Draw shadow ring if selected
            if (peer.peerId == selectedPeer?.peerId) {
                drawCircle(
                    color = LuxuryGold,
                    radius = 9.dp.toPx(),
                    center = Offset(px, py),
                    style = Stroke(width = 2f)
                )
            }

            // Core node dot
            drawCircle(
                color = nodeColor,
                radius = 6.dp.toPx(),
                center = Offset(px, py)
            )

            // Draw simple acronym text
            // Skip text drawings on Canvas directly to avoid complex layout bounds,
            // or simply draw a small indicator. We rely on clicks & UI stats.
        }
    }
}

@Composable
fun FriendsListScreen(
    viewModel: ChatViewModel,
    allPeers: List<PeerEntity>,
    onAddFriendClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FRIENDS DISCOVERED NEARBY",
                color = LuxuryGold,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
            Button(
                onClick = onAddFriendClick,
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp), tint = DarkBg)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Test Friend", fontSize = 10.sp, color = DarkBg, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (allPeers.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CellTower, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No friends detected within range", color = TextLight, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(allPeers) { peer ->
                    FriendItem(peer = peer, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun FriendItem(peer: PeerEntity, viewModel: ChatViewModel) {
    val isDirect = peer.distanceMeters <= 70.0f
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.selectSession(peer.peerId) },
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderBorderState(peer.isOnline && isDirect),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status Icon with color badge
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(ContentBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (peer.connectionType == "BLUETOOTH") Icons.Default.Bluetooth else Icons.Default.Wifi,
                        contentDescription = "Contact Type",
                        tint = if (peer.isOnline) LuxuryGold else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(if (peer.isOnline) WifiGreen else SignalAlert, CircleShape)
                        .border(2.dp, CardBg, CircleShape)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = peer.displayName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamWhite
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (peer.isSavedContact) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Save Contact",
                        tint = if (peer.isSavedContact) LuxuryGold else TextMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { viewModel.starPeer(peer.peerId, !peer.isSavedContact) }
                    )
                }
                
                Text(
                    text = "${peer.distanceMeters.toInt()} meters away • " + if (isDirect) "Direct link" else "Needs daisy chaining",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                // Delete button
                IconButton(onClick = { viewModel.deletePeer(peer.peerId) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Contact", tint = SignalAlert, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ChatRoomsScreen(viewModel: ChatViewModel, sessions: List<ChatSessionEntity>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "ACTIVE CHATROOMS",
            color = LuxuryGold,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(sessions) { session ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectSession(session.sessionId) },
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(if (session.isOnlineRoom) WifiGreen.copy(alpha = 0.2f) else LuxuryGold.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (session.isOnlineRoom) Icons.Default.Public else Icons.Default.Tag,
                                contentDescription = null,
                                tint = if (session.isOnlineRoom) WifiGreen else LuxuryGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = session.roomName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = CreamWhite
                                )
                                Text(
                                    text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(session.lastMessageTime)),
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = session.lastMessageText,
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: ChatViewModel, profile: UserProfileEntity?) {
    var editName by remember { mutableStateOf("") }
    LaunchedEffect(profile) {
        if (profile != null) {
            editName = profile.displayName
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "PROFILE SETTINGS",
            color = LuxuryGold,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.sp
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Your Display Nickname",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = CreamWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CreamWhite,
                            unfocusedTextColor = CreamWhite,
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = BorderColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (editName.isNotBlank()) {
                                viewModel.setupProfile(editName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        Text("SAVE", color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Text(
            text = "SYSTEM PERMISSIONS VERIFICATION",
            color = LuxuryGold,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val items = listOf(
                    Triple("Bluetooth & Wi-Fi", "For discovering, link building, and sending documents near you.", Icons.Default.Bluetooth),
                    Triple("Storage & Files", "For selecting and caching documents safely on the device.", Icons.Default.FolderOpen),
                    Triple("Location Services", "Mandatory system requirement to probe hardware signals.", Icons.Default.LocationOn),
                    Triple("Camera & Recorder", "To snap quick profile files and capture logs.", Icons.Default.CameraAlt)
                )

                items.forEach { (title, subtitle, icon) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamWhite)
                            Text(subtitle, fontSize = 11.sp, color = TextMuted)
                        }
                        Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = WifiGreen, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    sessionId: String,
    roomName: String,
    peer: PeerEntity?,
    activePath: List<PeerEntity>,
    onBack: () -> Unit
) {
    val messages by viewModel.messages.collectAsState(emptyList())
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var textInput by remember { mutableStateOf("") }
    var showSendFileDialog by remember { mutableStateOf(false) }
    var showSafetyCodeDialog by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()

    // Scroll to latest message on message additions
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    // Auto-update pathing metrics regularly
    LaunchedEffect(peer?.distanceMeters, peer?.isOnline) {
        if (peer != null) {
            viewModel.updateActiveMeshPath(peer.peerId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(roomName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CreamWhite)
                            if (peer != null) {
                                val stateLabel = when {
                                    !peer.isOnline -> "Offline"
                                    activePath.isNotEmpty() -> "${peer.distanceMeters.toInt()}m away • Safe channel"
                                    else -> "${peer.distanceMeters.toInt()}m away • No connection path"
                                }
                                Text(stateLabel, fontSize = 10.sp, color = if (peer.isOnline && activePath.isNotEmpty()) WifiGreen else TextMuted)
                            } else {
                                val isOnlineGroup = sessionId == "global_wifi_room"
                                Text(
                                    text = if (isOnlineGroup) "Standard Wi-Fi mode" else "Offline Broadcast Mode",
                                    fontSize = 10.sp,
                                    color = if (isOnlineGroup) WifiGreen else LuxuryGold
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = LuxuryGold)
                    }
                },
                actions = {
                    if (peer != null) {
                        IconButton(onClick = { showSafetyCodeDialog = true }) {
                            Icon(Icons.Default.Lock, contentDescription = "Check Safety Code", tint = LuxuryGold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardBg)
            )
        },
        bottomBar = {
            Column(modifier = Modifier.background(CardBg)) {
                // Bottom message input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .background(DarkBg, RoundedCornerShape(24.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSendFileDialog = true }) {
                        Icon(Icons.Default.AttachFile, contentDescription = "Attach File", tint = LuxuryGold)
                    }

                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input"),
                        placeholder = { Text("Write a message...", color = TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = CreamWhite,
                            unfocusedTextColor = CreamWhite,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = LuxuryGold
                        )
                    )

                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendMessage(textInput)
                                textInput = ""
                            }
                        },
                        modifier = Modifier.testTag("send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = LuxuryGold)
                    }
                }
            }
        },
        containerColor = DarkBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mesh pathing indicators for private chats
            if (peer != null) {
                MeshPathHeader(peer = peer, activePath = activePath)
            }

            // Message list
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.height(10.dp)) }
                items(messages) { message ->
                    MessageBubble(message = message)
                }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }

    if (showSafetyCodeDialog && peer != null) {
        val fingerHash = peer.peerId.hashCode().absoluteValue.toString().take(6)
        AlertDialog(
            onDismissRequest = { showSafetyCodeDialog = false },
            containerColor = CardBg,
            title = { Text("CHECK SAFETY CODE", color = LuxuryGold, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "To make sure your messages are 100% private, check if this safety code matches the one on ${peer.displayName}'s screen.",
                        color = TextLight,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ContentBg, RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "MESH - $fingerHash - SAFE",
                            color = LuxuryGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSafetyCodeDialog = false }) {
                    Text("OKAY, MATCHED", color = LuxuryGold)
                }
            }
        )
    }

    if (showSendFileDialog) {
        AlertDialog(
            onDismissRequest = { showSendFileDialog = false },
            containerColor = CardBg,
            title = { Text("SEND A FILE", color = LuxuryGold, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a test file to send to your friend nearby using Bluetooth or Wi-Fi.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )

                    val testFiles = listOf(
                        Pair("Passport_Photo.png", 1800000L),
                        Pair("Home_Address.pdf", 430000L),
                        Pair("Private_Key_Backup.key", 512L)
                    )

                    testFiles.forEach { (name, size) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ContentBg, RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.sendMessage(
                                        text = "[FILE ATTACHMENT]",
                                        isAttachment = true,
                                        fileName = name,
                                        fileSize = size
                                    )
                                    showSendFileDialog = false
                                    Toast.makeText(context, "Transmitted $name!", Toast.LENGTH_SHORT).show()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = LuxuryGold)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(name, fontSize = 13.sp, color = CreamWhite, fontWeight = FontWeight.Bold)
                                val sizeText = if (size > 1000000L) "${size / 1000000L} MB" else "${size / 1024L} KB"
                                Text(sizeText, fontSize = 11.sp, color = TextMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSendFileDialog = false }) {
                    Text("CANCEL", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun MeshPathHeader(peer: PeerEntity, activePath: List<PeerEntity>) {
    val isDirect = peer.distanceMeters <= 70f
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(8.dp),
        border = BorderBorderState(peer.isOnline && activePath.isNotEmpty())
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MESH LINK PATH",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LuxuryGold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = if (peer.isOnline && activePath.isNotEmpty()) "LINK ESTABLISHED" else "SEVERED PATHWAY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (peer.isOnline && activePath.isNotEmpty()) WifiGreen else SignalAlert
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!peer.isOnline) {
                Text("This friend is offline. Messages you write will queue up here and deliver the moment they turn on their radio.", color = TextMuted, fontSize = 11.sp, lineHeight = 14.sp)
            } else if (activePath.isEmpty()) {
                Text("This friend is out of your direct 70m signal reach (${peer.distanceMeters.toInt()}m), and there are no nearby friends in between to repeat the message. We will deliver the moment they walk closer or another friend hops in.", color = TextMuted, fontSize = 11.sp, lineHeight = 14.sp)
            } else {
                // Render the hop nodes
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(LuxuryGold, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Me", fontSize = 10.sp, color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                    
                    activePath.forEach { hop ->
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = "Hops",
                            tint = LuxuryGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .background(if (hop.peerId == peer.peerId) WifiGreen else BluetoothBlue, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(hop.displayName, fontSize = 10.sp, color = DarkBg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                val explanation = if (isDirect) {
                    "Direct 1-hop path active under 70m!"
                } else {
                    "Daisy Chain Active! Messages hop through ${activePath.dropLast(1).joinToString(" and ") { it.displayName }}."
                }
                Text(explanation, color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun MessageBubble(message: MessageEntity) {
    val isMe = message.senderId == "me" || message.senderId.startsWith("me_")
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isMe) LuxuryGold.copy(alpha = 0.15f) else CardBg
            ),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 2.dp,
                bottomEnd = if (isMe) 2.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 280.dp),
            border = BorderBorderState(isMe)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (!isMe) {
                    Text(
                        text = message.senderName,
                        fontWeight = FontWeight.Bold,
                        color = LuxuryGold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                if (message.isAttachment) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ContentBg, RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.InsertDriveFile, contentDescription = "File Type", tint = LuxuryGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(message.fileName ?: "Document", fontSize = 12.sp, color = CreamWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sizeKb = message.fileSize / 1024L
                            Text("${sizeKb} KB", fontSize = 10.sp, color = TextMuted)
                        }
                    }
                } else {
                    Text(
                        text = message.textPayload,
                        color = CreamWhite,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp)),
                        color = TextMuted,
                        fontSize = 9.sp
                    )

                    if (isMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        val status = message.deliveryStatus
                        when (status) {
                            "QUEUED" -> {
                                Icon(Icons.Default.AccessTime, contentDescription = "Queued Offline", tint = TextMuted, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Queued", color = TextMuted, fontSize = 8.sp)
                            }
                            "HOPPING" -> {
                                Icon(Icons.Default.Autorenew, contentDescription = "Hopping", tint = BluetoothBlue, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Hopping...", color = BluetoothBlue, fontSize = 8.sp)
                            }
                            else -> {
                                Icon(Icons.Default.DoneAll, contentDescription = "Delivered", tint = LuxuryGold, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddFriendDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, distance: Float, type: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var distance by remember { mutableFloatStateOf(45.0f) }
    var connectionType by remember { mutableStateOf("BLUETOOTH") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text("ADD A TEST FRIEND", color = LuxuryGold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This adds a test friend nearby so you can simulate sending offline messages (these will queue up if out of range) or try daisy chain hopping.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Friend's Name", color = LuxuryGold) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CreamWhite,
                        unfocusedTextColor = CreamWhite,
                        focusedBorderColor = LuxuryGold,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text("Starting Distance: ${distance.toInt()} meters", color = CreamWhite, fontSize = 12.sp)
                    Slider(
                        value = distance,
                        onValueChange = { distance = it },
                        valueRange = 5f..150f,
                        colors = SliderDefaults.colors(
                            thumbColor = LuxuryGold,
                            activeTrackColor = LuxuryGold,
                            inactiveTrackColor = BorderColor
                        )
                    )
                }

                Column {
                    Text("Radio Type:", color = CreamWhite, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { connectionType = "BLUETOOTH" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (connectionType == "BLUETOOTH") BluetoothBlue else ContentBg
                            ),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bluetooth", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { connectionType = "WI_FI" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (connectionType == "WI_FI") WifiGreen else ContentBg
                            ),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Wi-Fi", fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, distance, connectionType)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("ADD FRIEND", color = DarkBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextMuted)
            }
        }
    )
}
