package com.example.ui.room

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.GiftItem
import com.example.data.model.MicSeat
import com.example.data.model.RoomMember
import com.example.data.model.VoiceRoom
import com.example.ui.components.GoldAvatar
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

@Composable
fun GiftPanelSheet(
    room: VoiceRoom,
    gifts: List<GiftItem>,
    seatedSpeakers: List<MicSeat>,
    userCoins: Long,
    onSendGift: (gift: GiftItem, qty: Int, targetUid: String, targetName: String, seatNum: Int?) -> Unit,
    onOpenWallet: () -> Unit,
    onClose: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Lucky") }
    var selectedQty by remember { mutableIntStateOf(1) }
    var selectedGiftId by remember { mutableStateOf<String?>(null) }
    var sendAllOnline by remember { mutableStateOf(false) }
    var selectedTargetSeat by remember { mutableStateOf<MicSeat?>(seatedSpeakers.firstOrNull()) }

    val visibleGifts = remember(gifts, selectedCategory) {
        val catMatches = gifts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        catMatches.ifEmpty { gifts }
    }
    val chosenGift = visibleGifts.firstOrNull { it.id == selectedGiftId } ?: visibleGifts.firstOrNull()

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top Recipient Selector Bar (matching screenshot 1 & 5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    if (seatedSpeakers.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GoldAvatar(
                                avatarUrl = room.ownerAvatar,
                                displayName = room.ownerName,
                                size = 38.dp,
                                showOwnerCrown = true
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Host: ${room.ownerName}", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        }
                    } else {
                        seatedSpeakers.forEach { seat ->
                            val isSelected = !sendAllOnline && selectedTargetSeat?.seatNumber == seat.seatNumber
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        sendAllOnline = false
                                        selectedTargetSeat = seat
                                    }
                                    .padding(4.dp)
                            ) {
                                GoldAvatar(
                                    avatarUrl = seat.occupantAvatar,
                                    displayName = seat.occupantName,
                                    size = 36.dp,
                                    borderColor = if (isSelected) ChampagneGold else GoldBorder
                                )
                                Text(
                                    text = "#${seat.seatNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ChampagneGold else ChampagneMuted
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = sendAllOnline,
                        onClick = { sendAllOnline = !sendAllOnline },
                        label = { Text("All online", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold,
                            selectedLabelColor = ObsidianBlack
                        )
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted)
                    }
                }
            }

            // Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppCatalogDefaults.GIFT_CATEGORIES.forEach { cat ->
                    val active = cat == selectedCategory
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { selectedCategory = cat }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) ChampagneGold else ChampagneMuted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                        if (active) {
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.dp)
                                    .background(RoyalGold)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (visibleGifts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active gifts yet. Owner BLACK can seed or add gifts in the Admin Portal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(210.dp)
                ) {
                    items(visibleGifts, key = { it.id }) { gift ->
                        val isPicked = chosenGift?.id == gift.id
                        Surface(
                            color = if (isPicked) OnyxElevated else ObsidianBlack,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isPicked) 1.5.dp else 1.dp,
                                color = if (isPicked) ChampagneGold else GoldBorder.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .clickable { selectedGiftId = gift.id }
                                .testTag("gift_item_${gift.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = gift.name,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = gift.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.MonetizationOn,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "${gift.coinCost}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Coin + Combo Quantities + Send Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenWallet() }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$userCoins", style = MaterialTheme.typography.labelMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.ChevronRight, contentDescription = "Wallet", tint = ChampagneMuted, modifier = Modifier.size(16.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    AppCatalogDefaults.GIFT_QUANTITIES.forEach { qty ->
                        val active = qty == selectedQty
                        Surface(
                            color = if (active) RoyalGold else OnyxElevated,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { selectedQty = qty }
                        ) {
                            Text(
                                text = "$qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ObsidianBlack else IvoryText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val gift = chosenGift ?: return@Button
                        val targetUid = if (sendAllOnline) room.ownerUid else (selectedTargetSeat?.occupantUid ?: room.ownerUid)
                        val targetName = if (sendAllOnline) "All Online" else (selectedTargetSeat?.occupantName ?: room.ownerName)
                        val seatNum = if (sendAllOnline) null else selectedTargetSeat?.seatNumber?.toInt()
                        onSendGift(gift, selectedQty, targetUid, targetName, seatNum)
                    },
                    enabled = chosenGift != null,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("send_gift_button")
                ) {
                    Text("Send", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EmojiPanelSheet(
    onSelectEmoji: (String) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val activeCategory = if (tab == 0) "General" else "Aristocracy"
    val emojis = remember(activeCategory) {
        AppCatalogDefaults.EMOJIS.filter { it.category == activeCategory }
    }

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    listOf("General", "Aristocracy").forEachIndexed { idx, label ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { tab = idx }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (tab == idx) MicEmerald else ChampagneMuted
                            )
                            if (tab == idx) {
                                Spacer(Modifier.height(3.dp))
                                Box(Modifier.width(36.dp).height(2.dp).background(MicEmerald))
                            }
                        }
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(220.dp)
            ) {
                items(emojis, key = { it.key }) { item ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectEmoji(item.key) }
                            .padding(vertical = 6.dp)
                            .testTag("emoji_item_${item.key}")
                    ) {
                        Text(text = item.glyph, fontSize = 26.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MemberListAndSeatSheet(
    room: VoiceRoom,
    seats: List<MicSeat>,
    members: List<RoomMember>,
    isManager: Boolean,
    onToggleSeatLock: (MicSeat) -> Unit,
    onAdminMuteSeat: (MicSeat) -> Unit,
    onKickSeat: (MicSeat) -> Unit,
    onApproveMicRequest: (RoomMember, Int) -> Unit,
    onReportMember: (RoomMember) -> Unit,
    onClose: () -> Unit
) {
    val micRequests = members.filter { it.micRequested }
    val firstFreeSeat = seats.firstOrNull { it.occupantUid.isBlank() && !it.locked }?.seatNumber?.toInt()

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Room Members (${members.size}) & Seats", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted)
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(320.dp)
            ) {
                if (isManager && micRequests.isNotEmpty()) {
                    item {
                        Text("Mic Queue (${micRequests.size})", style = MaterialTheme.typography.labelMedium, color = MicEmerald)
                    }
                    items(micRequests, key = { "req_${it.userId}" }) { reqMember ->
                        Surface(
                            color = OnyxElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MicEmerald)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(reqMember.displayName, color = IvoryText, fontWeight = FontWeight.SemiBold)
                                Button(
                                    enabled = firstFreeSeat != null,
                                    onClick = { if (firstFreeSeat != null) onApproveMicRequest(reqMember, firstFreeSeat) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(if (firstFreeSeat != null) "Seat #$firstFreeSeat" else "Full")
                                }
                            }
                        }
                    }
                }

                if (isManager) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Seat Moderation (1..${room.seatCapacity})", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    }
                    items(seats.filter { it.seatNumber <= room.seatCapacity }, key = { it.id }) { seat ->
                        Surface(color = OnyxElevated, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${seat.seatNumber}: " + seat.occupantName.ifBlank { if (seat.locked) "Locked" else "Open" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryText
                                )
                                Row {
                                    IconButton(onClick = { onToggleSeatLock(seat) }) {
                                        Icon(
                                            imageVector = if (seat.locked) Icons.Default.LockOpen else Icons.Default.Lock,
                                            contentDescription = "Lock/Unlock Seat",
                                            tint = ChampagneGold
                                        )
                                    }
                                    if (seat.occupantUid.isNotBlank()) {
                                        IconButton(onClick = { onAdminMuteSeat(seat) }) {
                                            Icon(
                                                imageVector = if (seat.mutedByAdmin) Icons.Default.VolumeUp else Icons.Default.MicOff,
                                                contentDescription = "Mute/Unmute",
                                                tint = if (seat.mutedByAdmin) MicEmerald else AlertCrimson
                                            )
                                        }
                                        IconButton(onClick = { onKickSeat(seat) }) {
                                            Icon(Icons.Default.PersonRemove, contentDescription = "Remove from seat", tint = AlertCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Online Listeners", style = MaterialTheme.typography.labelMedium, color = ChampagneMuted)
                }
                items(members, key = { it.userId }) { member ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GoldAvatar(member.avatarUrl, member.displayName, size = 34.dp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(member.displayName, color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                                Text(member.role.uppercase(), color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (member.userId != room.ownerUid) {
                            OutlinedButton(
                                onClick = { onReportMember(member) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("Report", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomSettingsSheet(
    room: VoiceRoom,
    currentSeatCount: Int,
    onSave: (title: String, topic: String, bgKey: String, locked: Boolean, pwd: String, seatCapacity: Int) -> Unit,
    onClose: () -> Unit
) {
    var title by remember(room.id) { mutableStateOf(room.title) }
    var topic by remember(room.id) { mutableStateOf(room.topic) }
    var locked by remember(room.id) { mutableStateOf(room.locked) }
    var password by remember(room.id) { mutableStateOf(room.passwordCode) }
    var seatCapacity by remember(room.id) { mutableIntStateOf(room.seatCapacity.toInt()) }

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Room Settings", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted) }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Room Notice") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Mic Seat Layout (4 to 50)", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppCatalogDefaults.ALLOWED_SEAT_CAPACITIES.forEach { cap ->
                    FilterChip(
                        selected = seatCapacity == cap,
                        onClick = { seatCapacity = cap },
                        label = { Text("$cap") }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Room Password Lock", color = IvoryText)
                Switch(checked = locked, onCheckedChange = { locked = it })
            }
            if (locked) {
                OutlinedTextField(value = password, onValueChange = { password = it.take(12) }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Button(
                onClick = {
                    onSave(title, topic, room.backgroundKey, locked, password, seatCapacity)
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Settings ($currentSeatCount -> $seatCapacity seats)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RoomMoreAndDrawerSheet(
    allRooms: List<VoiceRoom>,
    recentRoomIds: List<String>,
    isManager: Boolean,
    onSwitchRoom: (VoiceRoom) -> Unit,
    onOpenGames: () -> Unit,
    onOpenSettings: () -> Unit,
    onMinimize: () -> Unit,
    onExitRoom: () -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val shownRooms = remember(tab, allRooms, recentRoomIds) {
        if (tab == 0) allRooms else allRooms.filter { it.id in recentRoomIds }
    }

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Room Options & Switcher", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenGames, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Games", color = IvoryText)
                }
                if (isManager) {
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Settings", color = IvoryText)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onMinimize, modifier = Modifier.weight(1f)) {
                    Text("Minimize", color = ChampagneGold)
                }
                Button(
                    onClick = onExitRoom,
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = IvoryText),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Exit Room")
                }
            }

            TabRow(selectedTabIndex = tab, containerColor = OnyxElevated, contentColor = ChampagneGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Discover") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History") })
            }

            LazyColumn(modifier = Modifier.height(170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shownRooms, key = { it.id }) { item ->
                    Surface(
                        color = OnyxElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSwitchRoom(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GoldAvatar(item.ownerAvatar, item.ownerName, size = 32.dp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(item.title, color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                                    Text("ID:${item.numericId} • ${item.seatCapacity} seats", color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text("Join", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
