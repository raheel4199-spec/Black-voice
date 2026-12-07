package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Agency
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.UserProfile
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
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.UiState

@Composable
fun AgencyPortalScreen(
    myProfile: UserProfile?,
    agenciesState: UiState<List<Agency>>,
    onRegisterAgency: (name: String, desc: String, ownerName: String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText) }
            Text("Agency Management", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }

        Spacer(Modifier.height(10.dp))

        Surface(color = OnyxCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Register New Host Agency", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Agency Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (name.isNotBlank() && myProfile != null) {
                            onRegisterAgency(name, desc, myProfile.displayName)
                            name = ""
                            desc = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit Agency Registration", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Active Agencies", style = MaterialTheme.typography.titleMedium, color = IvoryText)
        Spacer(Modifier.height(8.dp))

        val list = (agenciesState as? UiState.Success)?.data.orEmpty()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { agency ->
                Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(agency.name, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                if (agency.verified) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.Verified, contentDescription = "Verified", tint = MicEmerald, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text("Owner: ${agency.ownerName} • Share: ${agency.commissionRate}%", color = ChampagneMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("${agency.totalDiamonds} 💎", color = IvoryText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerAdminPortalScreen(
    myProfile: UserProfile?,
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    if (myProfile?.isOwnerOrAdmin != true) {
        Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Access Denied", style = MaterialTheme.typography.headlineMedium, color = AlertCrimson)
            Spacer(Modifier.height(8.dp))
            Text("Only Owner BLACK and authorized Super Admins may open this portal.", color = IvoryText)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    val usersState by adminViewModel.usersState.collectAsStateWithLifecycle()
    val walletState by adminViewModel.walletRequestsState.collectAsStateWithLifecycle()
    val giftsState by adminViewModel.giftsState.collectAsStateWithLifecycle()
    val roomsState by adminViewModel.roomsState.collectAsStateWithLifecycle()
    val agenciesState by adminViewModel.agenciesState.collectAsStateWithLifecycle()
    val reportsState by adminViewModel.reportsState.collectAsStateWithLifecycle()
    val logsState by adminViewModel.auditLogsState.collectAsStateWithLifecycle()
    val banner by adminViewModel.adminBanner.collectAsStateWithLifecycle()

    var sectionTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Users", "Wallet", "Gifts & Rooms", "Agencies & Logs")

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText) }
                Column {
                    Text("BLACK Admin Portal", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                    Text("Owner & Super Admin: BLACK", style = MaterialTheme.typography.labelSmall, color = ChampagneMuted)
                }
            }
        }

        if (banner != null) {
            Spacer(Modifier.height(6.dp))
            Surface(color = OnyxElevated, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, RoyalGold), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(banner.orEmpty(), color = ChampagneGold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("OK", color = IvoryText, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = sectionTab == idx,
                    onClick = { sectionTab = idx },
                    label = { Text(label) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (sectionTab) {
            0 -> {
                var announcementText by remember { mutableStateOf("") }
                val usersCount = (usersState as? UiState.Success)?.data?.size ?: 0
                val roomsCount = (roomsState as? UiState.Success)?.data?.size ?: 0
                val pendingTx = (walletState as? UiState.Success)?.data?.count { it.status == "pending" } ?: 0

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminMetricCard("Users", "$usersCount", Modifier.weight(1f))
                            AdminMetricCard("Live Rooms", "$roomsCount", Modifier.weight(1f))
                            AdminMetricCard("Pending Queue", "$pendingTx", Modifier.weight(1f))
                        }
                    }
                    item {
                        Button(
                            onClick = { adminViewModel.seedStarterCatalog() },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                            modifier = Modifier.fillMaxWidth().testTag("seed_catalog_button")
                        ) {
                            Text("Initialize / Seed Default Gifts & Banner", fontWeight = FontWeight.Bold)
                        }
                    }
                    item {
                        Surface(color = OnyxCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Publish Global Lobby Banner", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                                OutlinedTextField(value = announcementText, onValueChange = { announcementText = it }, label = { Text("Announcement Text") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (announcementText.isNotBlank()) {
                                            adminViewModel.publishAnnouncement(announcementText)
                                            announcementText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Broadcast Banner") }
                            }
                        }
                    }
                }
            }
            1 -> {
                val users = (usersState as? UiState.Success)?.data.orEmpty()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(users, key = { it.userId }) { u ->
                        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${u.displayName} (ID:${u.numericId})", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("Role: ${u.role} • Coins: ${u.coins} • Banned: ${u.banned}", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { adminViewModel.adjustUserCoins(u.userId, 5000L, "BLACK owner gift") },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("+5000 Coins") }
                                    OutlinedButton(
                                        onClick = { adminViewModel.updateUserRoleAndBan(u.userId, if (u.role == "admin") "member" else "admin", u.banned) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text(if (u.role == "admin") "Demote" else "Make Admin", color = ChampagneGold) }
                                    OutlinedButton(
                                        onClick = { adminViewModel.updateUserRoleAndBan(u.userId, u.role, !u.banned) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text(if (u.banned) "Unban" else "Ban", color = AlertCrimson) }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val requests = (walletState as? UiState.Success)?.data.orEmpty()
                    .filter { it.txType in listOf("topup_request", "withdraw_request", "point_request") }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(requests, key = { it.id }) { tx ->
                        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${tx.txType} • ${tx.amount} • ${tx.status.uppercase()}", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("User: ${tx.userId} | ${tx.note ?: ""}", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                                if (tx.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { adminViewModel.reviewWalletRequest(tx, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MicEmerald, contentColor = ObsidianBlack)
                                        ) { Text("Approve") }
                                        OutlinedButton(onClick = { adminViewModel.reviewWalletRequest(tx, false) }) {
                                            Text("Reject", color = AlertCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                var giftName by remember { mutableStateOf("") }
                var giftCat by remember { mutableStateOf("Lucky") }
                var giftCost by remember { mutableStateOf("500") }
                val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
                val gifts = (giftsState as? UiState.Success)?.data.orEmpty()

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Surface(color = OnyxCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Create New Gift", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = giftName, onValueChange = { giftName = it }, label = { Text("Gift Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = giftCost, onValueChange = { giftCost = it.filter { c -> c.isDigit() } }, label = { Text("Coin Cost") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppCatalogDefaults.GIFT_CATEGORIES.forEach { cat ->
                                        FilterChip(selected = giftCat == cat, onClick = { giftCat = cat }, label = { Text(cat) })
                                    }
                                }
                                Button(
                                    onClick = {
                                        val cost = (giftCost.toLongOrNull() ?: 100L).coerceAtLeast(1L)
                                        if (giftName.isNotBlank()) {
                                            adminViewModel.createGift(giftName, giftCat, cost)
                                            giftName = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Add Gift (${gifts.size} active)") }
                            }
                        }
                    }
                    items(rooms, key = { it.id }) { room ->
                        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(room.title, color = IvoryText, fontWeight = FontWeight.Bold)
                                    Text("ID:${room.numericId} • ${room.seatCapacity} seats", color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { adminViewModel.closeRoom(room.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = IvoryText)
                                ) { Text("Close") }
                            }
                        }
                    }
                }
            }
            else -> {
                val agencies = (agenciesState as? UiState.Success)?.data.orEmpty()
                val reports = (reportsState as? UiState.Success)?.data.orEmpty()
                val logs = (logsState as? UiState.Success)?.data.orEmpty()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("Agencies (${agencies.size})", color = ChampagneGold, fontWeight = FontWeight.Bold) }
                    items(agencies, key = { it.id }) { agency ->
                        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(agency.name, color = IvoryText, fontWeight = FontWeight.Bold)
                                    Text("Verified: ${agency.verified} • ${agency.commissionRate}%", color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { adminViewModel.verifyAgency(agency.id, !agency.verified, agency.commissionRate) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                                ) { Text(if (agency.verified) "Revoke" else "Verify") }
                            }
                        }
                    }
                    item { Text("User Reports (${reports.size})", color = ChampagneGold, fontWeight = FontWeight.Bold) }
                    items(reports, key = { it.id }) { r ->
                        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Target: ${r.targetUid} (${r.status})", color = IvoryText)
                                    Text(r.reason, color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                if (r.status == "open") {
                                    Button(onClick = { adminViewModel.resolveReport(r.id, "resolved") }) { Text("Resolve") }
                                }
                            }
                        }
                    }
                    item { Text("Immutable Audit Logs (${logs.size})", color = ChampagneGold, fontWeight = FontWeight.Bold) }
                    items(logs.take(25), key = { it.id }) { log ->
                        Surface(color = OnyxElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(log.action, color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                Text(log.details, color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = OnyxCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldBorder), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = ChampagneGold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ChampagneMuted)
        }
    }
}
