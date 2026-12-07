package com.example.ui.room

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MicSeat
import com.example.data.model.RoomMessage
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.ui.components.ErrorStateBox
import com.example.ui.components.GoldAvatar
import com.example.ui.components.LoadingStateBox
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MicEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxCard
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SeatBadgeBlue
import com.example.viewmodel.RoomViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

private enum class RoomOverlay {
    NONE, CHAT_INPUT, GIFTS, EMOJIS, MEMBERS, SETTINGS, MORE_DRAWER, GAMES
}

@Composable
fun VoiceRoomScreen(
    roomViewModel: RoomViewModel,
    myProfile: UserProfile?,
    allRooms: List<VoiceRoom>,
    recentRoomIds: List<String>,
    onSwitchRoom: (VoiceRoom) -> Unit,
    onPlayGameRound: (String, Long, Long) -> Unit,
    onReportUser: (String, String) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenMessages: () -> Unit,
    onMinimizeRoom: () -> Unit,
    onExitRoom: () -> Unit
) {
    val context = LocalContext.current
    val roomState by roomViewModel.roomState.collectAsStateWithLifecycle()
    val seatsState by roomViewModel.seatsState.collectAsStateWithLifecycle()
    val membersState by roomViewModel.membersState.collectAsStateWithLifecycle()
    val messagesState by roomViewModel.messagesState.collectAsStateWithLifecycle()
    val giftsState by roomViewModel.giftsState.collectAsStateWithLifecycle()
    val audioState by roomViewModel.audioState.collectAsStateWithLifecycle()
    val giftBurst by roomViewModel.activeGiftBurst.collectAsStateWithLifecycle()
    val roomNotice by roomViewModel.roomNotice.collectAsStateWithLifecycle()

    var activeOverlay by remember { mutableStateOf(RoomOverlay.NONE) }
    var chatFilterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Chat, 2=Gift
    var seatsCompact by remember { mutableStateOf(false) }
    var ambientMusicOn by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        roomViewModel.onRecordAudioPermissionChanged(granted, permanentlyDenied = !granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        roomViewModel.onRecordAudioPermissionChanged(granted)
        if (!granted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(myProfile?.userId) {
        if (myProfile != null) {
            val roomOwnerUid = (roomState as? UiState.Success)?.data?.ownerUid
            roomViewModel.joinRoomPresence(
                displayName = myProfile.displayName,
                avatarUrl = myProfile.avatarUrl,
                isOwner = myProfile.userId == roomOwnerUid
            )
        }
    }

    LaunchedEffect(giftBurst?.id) {
        if (giftBurst != null) {
            delay(3200L)
            roomViewModel.dismissGiftBurst()
        }
    }

    LaunchedEffect(roomNotice) {
        if (roomNotice != null) {
            delay(3200L)
            roomViewModel.clearNotice()
        }
    }

    DisposableEffect(Unit) {
        onDispose { }
    }

    BackHandler(enabled = activeOverlay != RoomOverlay.NONE) {
        activeOverlay = RoomOverlay.NONE
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1412), Color(0xFF0E1B18), ObsidianBlack)
                )
            )
    ) {
        // Subtle Black & Gold Palace Arch Backdrop Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val spirePath = Path().apply {
                moveTo(w * 0.15f, h * 0.55f)
                lineTo(w * 0.25f, h * 0.22f)
                lineTo(w * 0.35f, h * 0.55f)
                moveTo(w * 0.42f, h * 0.55f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.58f, h * 0.55f)
                moveTo(w * 0.65f, h * 0.55f)
                lineTo(w * 0.75f, h * 0.24f)
                lineTo(w * 0.85f, h * 0.55f)
            }
            drawPath(spirePath, color = RoyalGold.copy(alpha = 0.06f))
            drawCircle(
                color = RoyalGold.copy(alpha = 0.05f),
                radius = w * 0.42f,
                center = Offset(w * 0.5f, h * 0.28f)
            )
        }

        when (val rState = roomState) {
            is UiState.Loading -> LoadingStateBox("Entering voice lounge...")
            is UiState.Error -> ErrorStateBox(rState.message)
            is UiState.Success -> {
                val room = rState.data
                if (room == null) {
                    ErrorStateBox("Voice room no longer exists.")
                } else {
                    val seats = (seatsState as? UiState.Success)?.data.orEmpty()
                        .filter { it.seatNumber <= room.seatCapacity }
                    val members = (membersState as? UiState.Success)?.data.orEmpty()
                    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
                    val gifts = (giftsState as? UiState.Success)?.data.orEmpty()
                    val isManager = myProfile?.isOwnerOrAdmin == true ||
                        room.ownerUid == myProfile?.userId ||
                        room.managerUids.contains(myProfile?.userId)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        // 1. Top Room Bar (matching screenshots)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = Color(0x55000000),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, GoldBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GoldAvatar(room.ownerAvatar, room.ownerName, size = 36.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = room.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = IvoryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "ID:${room.numericId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneMuted
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = OnyxElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, RoyalGold)
                                ) {
                                    Text(
                                        text = "VIP ${myProfile?.vipLevel ?: 0}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join ${room.title} (ID:${room.numericId}) on BLACK VOICE CHAT!")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Room"))
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share Room", tint = IvoryText, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { activeOverlay = RoomOverlay.MEMBERS },
                                    modifier = Modifier.testTag("room_members_button")
                                ) {
                                    Icon(Icons.Default.Badge, contentDescription = "Room Members", tint = IvoryText, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = {
                                        roomViewModel.shutdownAudio()
                                        onExitRoom()
                                    },
                                    modifier = Modifier.testTag("room_exit_button")
                                ) {
                                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Leave Room", tint = IvoryText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // 2. Sub-bar (Trophy, PK, Music, Live RTC Truth Pill, Mini Host + Online Count)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = Color(0x66000000), shape = RoundedCornerShape(50)) {
                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${room.trophyCount}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    }
                                }
                                Surface(color = Color(0x66000000), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "PK ${room.pkPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = if (ambientMusicOn) RoyalGold else Color(0x66000000),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clickable { ambientMusicOn = !ambientMusicOn }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Music Toggle",
                                        tint = if (ambientMusicOn) ObsidianBlack else IvoryText,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                                Surface(
                                    color = if (audioState.isLocalMicLive) MicEmerald.copy(alpha = 0.22f) else Color(0x66000000),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (audioState.isLocalMicLive) MicEmerald else GoldBorder
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            if (!audioState.hasRecordAudioPermission) {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                        .testTag("webrtc_status_pill")
                                ) {
                                    Text(
                                        text = audioState.audioStatusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (audioState.isLocalMicLive) MicEmerald else ChampagneGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { activeOverlay = RoomOverlay.MEMBERS }
                            ) {
                                GoldAvatar(room.ownerAvatar, room.ownerName, size = 28.dp, showOwnerCrown = true)
                                Surface(color = Color(0x66000000), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "${members.size.coerceAtLeast(1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // 3. Configurable Mic Seat Grid (4..50 seats)
                        val columns = when {
                            room.seatCapacity <= 4L -> 4
                            room.seatCapacity == 9L -> 3
                            room.seatCapacity in listOf(6L, 8L, 12L, 16L) -> 4
                            else -> 5
                        }
                        val gridMaxHeight = if (seatsCompact) 140.dp else 255.dp

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = gridMaxHeight)
                                .testTag("mic_seat_grid")
                        ) {
                            items(seats, key = { it.id }) { seat ->
                                MicSeatTile(
                                    seat = seat,
                                    isMe = seat.occupantUid == myProfile?.userId,
                                    onClick = {
                                        if (myProfile != null) {
                                            roomViewModel.takeOrManageSeat(
                                                seat = seat,
                                                userName = myProfile.displayName,
                                                avatarUrl = myProfile.avatarUrl,
                                                isRoomManager = isManager
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        // Collapse / Expand seats chevron
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                color = Color(0x55000000),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clickable { seatsCompact = !seatsCompact }
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (seatsCompact) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Toggle seat grid size",
                                    tint = IvoryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).size(18.dp)
                                )
                            }
                        }

                        // 4. All | Chat | Gift tabs & Room Feed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            listOf("All", "Chat", "Gift").forEachIndexed { idx, label ->
                                val active = chatFilterTab == idx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { chatFilterTab = idx }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) IvoryText else ChampagneMuted
                                    )
                                    if (active) {
                                        Box(Modifier.width(18.dp).height(2.5.dp).background(ChampagneGold))
                                    }
                                }
                            }
                        }

                        val filteredMessages = remember(messages, chatFilterTab) {
                            when (chatFilterTab) {
                                1 -> messages.filter { it.messageType == "text" || it.messageType == "emoji" }
                                2 -> messages.filter { it.messageType == "gift" }
                                else -> messages
                            }
                        }
                        val listState = rememberLazyListState()
                        LaunchedEffect(filteredMessages.size) {
                            if (filteredMessages.isNotEmpty()) {
                                listState.animateScrollToItem(filteredMessages.lastIndex)
                            }
                        }

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(filteredMessages, key = { it.id }) { msg ->
                                RoomMessageBubble(msg)
                            }
                        }

                        if (roomNotice != null) {
                            Surface(
                                color = OnyxElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoyalGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = roomNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Inline Chat Input when active
                        if (activeOverlay == RoomOverlay.CHAT_INPUT) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(OnyxCard)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = chatDraft,
                                    onValueChange = { chatDraft = it },
                                    placeholder = { Text("Say something...", color = ChampagneMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RoyalGold,
                                        unfocusedBorderColor = GoldBorder,
                                        focusedTextColor = IvoryText,
                                        unfocusedTextColor = IvoryText
                                    ),
                                    modifier = Modifier.weight(1f).testTag("room_chat_input")
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (myProfile != null && chatDraft.isNotBlank()) {
                                            roomViewModel.sendTextChat(myProfile.displayName, myProfile.level, chatDraft)
                                            chatDraft = ""
                                            activeOverlay = RoomOverlay.NONE
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.testTag("room_chat_send_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                                }
                            }
                        }

                        // 5. Bottom Control Dock (7-button matching screenshot)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xAA070709))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockCircleButton(
                                icon = Icons.Default.ChatBubbleOutline,
                                desc = "Chat",
                                tag = "dock_chat_button",
                                onClick = {
                                    activeOverlay = if (activeOverlay == RoomOverlay.CHAT_INPUT) RoomOverlay.NONE else RoomOverlay.CHAT_INPUT
                                }
                            )
                            DockCircleButton(
                                icon = if (audioState.speakerEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                desc = "Speaker",
                                activeTint = if (audioState.speakerEnabled) ChampagneGold else ChampagneMuted,
                                tag = "dock_speaker_button",
                                onClick = { roomViewModel.toggleSpeaker() }
                            )
                            DockCircleButton(
                                icon = Icons.Default.MailOutline,
                                desc = "Inbox",
                                tag = "dock_inbox_button",
                                onClick = onOpenMessages
                            )

                            // Centered Luxury Gift Button
                            Surface(
                                color = RoyalGold,
                                shape = CircleShape,
                                border = BorderStroke(2.dp, ChampagneGold),
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable {
                                        activeOverlay = if (activeOverlay == RoomOverlay.GIFTS) RoomOverlay.NONE else RoomOverlay.GIFTS
                                    }
                                    .testTag("dock_gift_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = "Gifts",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            DockCircleButton(
                                icon = if (audioState.isLocalMicLive) Icons.Default.Mic else Icons.Default.MicOff,
                                desc = "Microphone",
                                activeTint = when {
                                    audioState.isLocalMicLive -> MicEmerald
                                    audioState.isSeated -> AlertCrimson
                                    else -> IvoryText
                                },
                                tag = "dock_mic_button",
                                onClick = {
                                    if (!audioState.hasRecordAudioPermission) {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        roomViewModel.toggleMyMicMute()
                                    }
                                }
                            )
                            DockCircleButton(
                                icon = Icons.Default.SentimentSatisfiedAlt,
                                desc = "Emojis",
                                tag = "dock_emoji_button",
                                onClick = {
                                    activeOverlay = if (activeOverlay == RoomOverlay.EMOJIS) RoomOverlay.NONE else RoomOverlay.EMOJIS
                                }
                            )
                            DockCircleButton(
                                icon = Icons.Default.GridView,
                                desc = "More",
                                tag = "dock_more_button",
                                onClick = {
                                    activeOverlay = if (activeOverlay == RoomOverlay.MORE_DRAWER) RoomOverlay.NONE else RoomOverlay.MORE_DRAWER
                                }
                            )
                        }
                    }

                    // Bottom Sheet Overlays
                    Box(modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                        when (activeOverlay) {
                            RoomOverlay.GIFTS -> GiftPanelSheet(
                                room = room,
                                gifts = gifts,
                                seatedSpeakers = seats.filter { it.occupantUid.isNotBlank() },
                                userCoins = myProfile?.coins ?: 0L,
                                onSendGift = { gift, qty, tUid, tName, seatNum ->
                                    if (myProfile != null) {
                                        roomViewModel.sendGift(
                                            senderName = myProfile.displayName,
                                            senderLevel = myProfile.level,
                                            gift = gift,
                                            quantity = qty,
                                            targetUid = tUid,
                                            targetName = tName,
                                            targetSeatNumber = seatNum
                                        )
                                    }
                                },
                                onOpenWallet = onOpenWallet,
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            RoomOverlay.EMOJIS -> EmojiPanelSheet(
                                onSelectEmoji = { key ->
                                    if (myProfile != null) {
                                        roomViewModel.sendEmojiReaction(myProfile.displayName, myProfile.level, key)
                                    }
                                    activeOverlay = RoomOverlay.NONE
                                },
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            RoomOverlay.MEMBERS -> MemberListAndSeatSheet(
                                room = room,
                                seats = seats,
                                members = members,
                                isManager = isManager,
                                onToggleSeatLock = { roomViewModel.toggleSeatLock(it) },
                                onAdminMuteSeat = { roomViewModel.adminMuteSeat(it) },
                                onKickSeat = { roomViewModel.kickFromSeat(it) },
                                onApproveMicRequest = { member, seatNum ->
                                    roomViewModel.approveMicRequest(member, seatNum)
                                },
                                onReportMember = { member ->
                                    onReportUser(member.userId, "Reported in room ${room.numericId}")
                                },
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            RoomOverlay.SETTINGS -> RoomSettingsSheet(
                                room = room,
                                currentSeatCount = seats.size,
                                onSave = { title, topic, bg, locked, pwd, cap ->
                                    roomViewModel.updateRoomSettings(title, topic, bg, locked, pwd, cap, seats.size)
                                },
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            RoomOverlay.MORE_DRAWER -> RoomMoreAndDrawerSheet(
                                allRooms = allRooms,
                                recentRoomIds = recentRoomIds,
                                isManager = isManager,
                                onSwitchRoom = { target ->
                                    activeOverlay = RoomOverlay.NONE
                                    onSwitchRoom(target)
                                },
                                onOpenGames = { activeOverlay = RoomOverlay.GAMES },
                                onOpenSettings = { activeOverlay = RoomOverlay.SETTINGS },
                                onMinimize = {
                                    activeOverlay = RoomOverlay.NONE
                                    onMinimizeRoom()
                                },
                                onExitRoom = {
                                    activeOverlay = RoomOverlay.NONE
                                    roomViewModel.shutdownAudio()
                                    onExitRoom()
                                },
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            RoomOverlay.GAMES -> LuckyGamesSheet(
                                userCoins = myProfile?.coins ?: 0L,
                                onPlayRound = onPlayGameRound,
                                onClose = { activeOverlay = RoomOverlay.NONE }
                            )
                            else -> Unit
                        }
                    }

                    // Gift Animation Stage Overlay
                    AnimatedVisibility(
                        visible = giftBurst != null,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        giftBurst?.let { burst ->
                            Surface(
                                color = Color(0xDD14110B),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(2.dp, ChampagneGold),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.CardGiftcard, contentDescription = "Gift Burst", tint = ChampagneGold, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "${burst.senderName} -> ${burst.targetName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${burst.giftName} x${burst.quantity}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = IvoryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicSeatTile(
    seat: MicSeat,
    isMe: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "speakPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(animation = tween(700), repeatMode = RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val occupied = seat.occupantUid.isNotBlank()
    val isSpeaking = occupied && seat.speaking && !seat.selfMuted && !seat.mutedByAdmin

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("mic_seat_${seat.seatNumber}")
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            if (occupied) {
                GoldAvatar(
                    avatarUrl = seat.occupantAvatar,
                    displayName = seat.occupantName,
                    size = 52.dp,
                    borderColor = when {
                        isSpeaking -> MicEmerald.copy(alpha = pulseAlpha)
                        isMe -> ChampagneGold
                        else -> GoldBorder
                    },
                    speaking = isSpeaking
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color(0x55121417))
                        .border(1.2.dp, GoldBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (seat.locked) Icons.Default.Lock else Icons.Default.Weekend,
                        contentDescription = if (seat.locked) "Locked Seat" else "Empty Seat",
                        tint = ChampagneGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (occupied && (seat.selfMuted || seat.mutedByAdmin)) {
                Surface(
                    color = AlertCrimson,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MicOff,
                        contentDescription = "Muted",
                        tint = IvoryText,
                        modifier = Modifier.padding(3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (occupied) {
                Surface(color = SeatBadgeBlue, shape = CircleShape) {
                    Text(
                        text = "${seat.seatNumber}",
                        fontSize = 9.sp,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(3.dp))
                Text(
                    text = seat.occupantName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "${seat.seatNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold.copy(alpha = 0.8f)
                )
            }
        }
        if (occupied || seat.giftHeat > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = ChampagneMuted, modifier = Modifier.size(10.dp))
                Spacer(Modifier.width(2.dp))
                Text("${seat.giftHeat}", fontSize = 10.sp, color = ChampagneMuted)
            }
        }
    }
}

@Composable
private fun RoomMessageBubble(msg: RoomMessage) {
    Surface(
        color = Color(0x66000000),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (msg.messageType != "system") {
                Surface(color = RoyalGold, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "Lv.${msg.senderLevel}",
                        fontSize = 10.sp,
                        color = ObsidianBlack,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            val displayText = when (msg.messageType) {
                "system" -> msg.content
                "gift" -> "🎁 ${msg.content}"
                "emoji" -> "${msg.senderName}: ${msg.content}"
                else -> "${msg.senderName}: ${msg.content}"
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = when (msg.messageType) {
                    "gift" -> ChampagneGold
                    "system" -> MicEmerald
                    else -> IvoryText
                }
            )
        }
    }
}

@Composable
private fun DockCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    activeTint: Color = IvoryText,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0x661C1C22),
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = activeTint,
            modifier = Modifier.padding(12.dp)
        )
    }
}
