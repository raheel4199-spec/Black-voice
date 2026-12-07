package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.ui.components.CoinPill
import com.example.ui.components.ErrorStateBox
import com.example.ui.components.GoldAvatar
import com.example.ui.components.LoadingStateBox
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MicEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxCard
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.UiState

private val LOBBY_TABS = listOf("Popular", "Follow", "Country", "Recommended", "Agency", "Events")

@Composable
fun HomeLobbyScreen(
    myProfile: UserProfile?,
    roomsState: UiState<List<VoiceRoom>>,
    announcementsState: UiState<List<Announcement>>,
    onOpenRoom: (VoiceRoom) -> Unit,
    onCreateRoom: (
        title: String,
        topic: String,
        category: String,
        countryFlag: String,
        seatCapacity: Int,
        locked: Boolean,
        passwordCode: String
    ) -> Unit,
    onOpenWallet: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("Popular") }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var passwordPromptRoom by remember { mutableStateOf<VoiceRoom?>(null) }
    var passwordAttempt by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.black_voice_chat_emblem),
                    contentDescription = "BLACK VOICE CHAT Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "BLACK VOICE CHAT",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Owner: BLACK • VIP Voice Lounge",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoinPill(
                    coins = myProfile?.coins ?: 0L,
                    modifier = Modifier
                        .clickable { onOpenWallet() }
                        .testTag("lobby_wallet_pill")
                )
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("create_room_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Room", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Room", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Room Title, ID, or Host...", color = ChampagneMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoyalGold) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalGold,
                unfocusedBorderColor = GoldBorder,
                focusedContainerColor = OnyxCard,
                unfocusedContainerColor = OnyxCard,
                focusedTextColor = IvoryText,
                unfocusedTextColor = IvoryText
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("lobby_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Global Announcement Banner
        if (announcementsState is UiState.Success && announcementsState.data.isNotEmpty()) {
            val latest = announcementsState.data.first()
            Surface(
                color = OnyxElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = "Announcement", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = latest.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LOBBY_TABS.forEach { tab ->
                val selected = tab == selectedTab
                FilterChip(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    label = { Text(tab, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = OnyxCard,
                        labelColor = ChampagneMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = GoldBorder
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Live Rooms List
        when (roomsState) {
            is UiState.Loading -> LoadingStateBox("Connecting to live voice rooms...")
            is UiState.Error -> ErrorStateBox(roomsState.message)
            is UiState.Success -> {
                val filtered = roomsState.data.filter { room ->
                    val matchesTab = selectedTab == "Popular" || selectedTab == "Recommended" ||
                        room.category.equals(selectedTab, ignoreCase = true)
                    val q = searchQuery.trim()
                    val matchesQuery = q.isBlank() ||
                        room.title.contains(q, ignoreCase = true) ||
                        room.numericId.contains(q, ignoreCase = true) ||
                        room.ownerName.contains(q, ignoreCase = true)
                    matchesTab && matchesQuery
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No live rooms in $selectedTab yet", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            Spacer(Modifier.height(6.dp))
                            Text("Tap '+ Room' above to host a BLACK VOICE CHAT lounge with 4 to 50 mic seats.", style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { room ->
                            VoiceRoomCard(
                                room = room,
                                onClick = {
                                    if (room.locked && room.ownerUid != myProfile?.userId && !room.passwordCode.isBlank()) {
                                        passwordAttempt = ""
                                        passwordError = null
                                        passwordPromptRoom = room
                                    } else {
                                        onOpenRoom(room)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, topic, category, flag, cap, locked, pwd ->
                showCreateDialog = false
                onCreateRoom(title, topic, category, flag, cap, locked, pwd)
            }
        )
    }

    passwordPromptRoom?.let { lockedRoom ->
        AlertDialog(
            onDismissRequest = { passwordPromptRoom = null },
            containerColor = OnyxCard,
            title = { Text("Enter Room Password", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Room '${lockedRoom.title}' is locked.", color = IvoryText)
                    OutlinedTextField(
                        value = passwordAttempt,
                        onValueChange = { passwordAttempt = it },
                        label = { Text("Room Code") },
                        singleLine = true
                    )
                    if (passwordError != null) {
                        Text(passwordError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passwordAttempt == lockedRoom.passwordCode) {
                            passwordPromptRoom = null
                            onOpenRoom(lockedRoom)
                        } else {
                            passwordError = "Incorrect password"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) {
                    Text("Join Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordPromptRoom = null }) { Text("Cancel", color = ChampagneMuted) }
            }
        )
    }
}

@Composable
private fun VoiceRoomCard(room: VoiceRoom, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("room_card_${room.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = OnyxCard),
        border = BorderStroke(1.dp, GoldBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoldAvatar(
                avatarUrl = room.ownerAvatar,
                displayName = room.ownerName,
                size = 64.dp,
                showOwnerCrown = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (room.locked) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = ChampagneGold, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = room.topic.ifBlank { "Host: ${room.ownerName} • ID:${room.numericId}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChampagneMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = OnyxElevated, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GoldBorder)) {
                        Text(
                            text = "${room.countryFlag} ${room.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = OnyxElevated, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "${room.seatCapacity} Mic",
                            style = MaterialTheme.typography.labelSmall,
                            color = MicEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = ChampagneMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${room.onlineCount}", style = MaterialTheme.typography.labelSmall, color = IvoryText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${room.trophyCount}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        topic: String,
        category: String,
        countryFlag: String,
        seatCapacity: Int,
        locked: Boolean,
        passwordCode: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Popular") }
    var countryFlag by remember { mutableStateOf("PK") }
    var seatCapacity by remember { mutableIntStateOf(15) }
    var locked by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OnyxCard,
        title = { Text("Host Voice Room", color = ChampagneGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Room Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_room_title_input")
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Announcement / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category & Country Flag", style = MaterialTheme.typography.labelMedium, color = ChampagneMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Popular", "Country", "Agency", "Events").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("PK", "SA", "TR", "AE", "EG", "US").forEach { fl ->
                        FilterChip(
                            selected = countryFlag == fl,
                            onClick = { countryFlag = fl },
                            label = { Text(fl) }
                        )
                    }
                }
                Text("Mic Seat Capacity (4 to 50)", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppCatalogDefaults.ALLOWED_SEAT_CAPACITIES.forEach { cap ->
                        FilterChip(
                            selected = seatCapacity == cap,
                            onClick = { seatCapacity = cap },
                            label = { Text("$cap") }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Lock with Password", color = IvoryText)
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
                if (locked) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(12) },
                        label = { Text("Room Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title.ifBlank { "BLACK Royal Lounge" },
                        topic,
                        category,
                        countryFlag,
                        seatCapacity,
                        locked,
                        password
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                modifier = Modifier.testTag("confirm_create_room_button")
            ) {
                Text("Go Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ChampagneMuted) }
        }
    )
}
