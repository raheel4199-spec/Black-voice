package com.example.ui.social

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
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
import com.example.data.model.FriendRequest
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.ProfileVisitor
import com.example.data.model.UserProfile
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
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.Flow

@Composable
fun ProfileScreen(
    myProfile: UserProfile?,
    onOpenWallet: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenAgency: () -> Unit,
    onOpenVisitors: () -> Unit,
    onOpenDating: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onUpdateProfile: (String, String, String, String, Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && myProfile != null) {
            onUpdateProfile(
                myProfile.displayName,
                myProfile.bio,
                uri.toString(),
                myProfile.frameId,
                myProfile.hideVisitors,
                myProfile.adultConfirmed
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = OnyxCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            GoldAvatar(
                                avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                displayName = myProfile?.displayName ?: "Member",
                                size = 68.dp,
                                showOwnerCrown = myProfile?.isOwnerOrAdmin == true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = myProfile?.displayName ?: "Loading...",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = "ID: ${myProfile?.numericId ?: "---"} • ${myProfile?.role?.uppercase() ?: "MEMBER"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneMuted
                                )
                                Text(
                                    text = "Lv.${myProfile?.level ?: 1} • VIP ${myProfile?.vipLevel ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MicEmerald
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Pick Avatar", tint = RoyalGold)
                            }
                            TextButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                Text("Edit", color = ChampagneGold)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = myProfile?.bio?.ifBlank { "BLACK VOICE CHAT Member" } ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatBadge("Coins", "${myProfile?.coins ?: 0}")
                        StatBadge("Diamonds", "${myProfile?.diamonds ?: 0}")
                        StatBadge("Followers", "${myProfile?.followersCount ?: 0}")
                        StatBadge("Following", "${myProfile?.followingCount ?: 0}")
                    }
                }
            }
        }

        item {
            ProfileMenuRow("My Wallet", Icons.Default.AccountBalanceWallet, "Coins, Diamonds, Requests & Bill", onOpenWallet)
        }
        item {
            ProfileMenuRow("My Level", Icons.Default.MilitaryTech, "Wealth, Growth & Charm (1-150)", onOpenLevels)
        }
        item {
            ProfileMenuRow("VIP & Aristocracy", Icons.Default.WorkspacePremium, "VIP 1-10 Privileges & Frames", onOpenVip)
        }
        item {
            ProfileMenuRow("Agency Portal", Icons.Default.BusinessCenter, "Host Agencies & Diamond Payouts", onOpenAgency)
        }
        item {
            ProfileMenuRow("Profile Visitors", Icons.Default.Visibility, "Recent guests & incognito toggle", onOpenVisitors)
        }
        item {
            ProfileMenuRow("Social Dating (18+)", Icons.Default.Favorite, "Adult-gated social discovery", onOpenDating)
        }

        if (myProfile?.isOwnerOrAdmin == true) {
            item {
                Surface(
                    color = OnyxElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, ChampagneGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminPortal)
                        .testTag("open_black_admin_portal_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("BLACK Owner & Super Admin Portal", style = MaterialTheme.typography.titleMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("Manage users, coins, gifts, rooms, agencies & audit logs", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ChampagneGold)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, AlertCrimson),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = AlertCrimson)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = AlertCrimson)
            }
        }
    }

    if (showEditDialog && myProfile != null) {
        var name by remember(myProfile.userId) { mutableStateOf(myProfile.displayName) }
        var bio by remember(myProfile.userId) { mutableStateOf(myProfile.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = OnyxCard,
            title = { Text("Edit Profile", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, bio, myProfile.avatarUrl, myProfile.frameId, myProfile.hideVisitors, myProfile.adultConfirmed)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = ChampagneMuted) }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = ChampagneMuted)
    }
}

@Composable
private fun ProfileMenuRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ChampagneMuted)
        }
    }
}

@Composable
fun MessagesAndGroupsScreen(
    myProfile: UserProfile?,
    requestsState: UiState<List<FriendRequest>>,
    groupsState: UiState<List<PrivateGroup>>,
    discoverableUsersState: UiState<List<UserProfile>>,
    observeGroupMessages: (String) -> Flow<List<GroupMessage>>,
    onRespondFriendRequest: (String, Boolean) -> Unit,
    onSendFriendRequest: (String, String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onSendGroupMessage: (String, String, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var activeGroup by remember { mutableStateOf<PrivateGroup?>(null) }
    var newGroupName by remember { mutableStateOf("") }
    var msgDraft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(16.dp)) {
        Text("Messages & Private Groups", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        Spacer(Modifier.height(10.dp))

        if (activeGroup != null) {
            val grp = activeGroup!!
            val messages by observeGroupMessages(grp.id).collectAsStateWithLifecycle(initialValue = emptyList())
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeGroup = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
                }
                Text(grp.name, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages, key = { it.id }) { m ->
                    Surface(color = OnyxCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text(m.senderName, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(m.content, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = msgDraft, onValueChange = { msgDraft = it }, placeholder = { Text("Message group...") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (msgDraft.isNotBlank() && myProfile != null) {
                            onSendGroupMessage(grp.id, myProfile.displayName, msgDraft)
                            msgDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        } else {
            TabRow(selectedTabIndex = tab, containerColor = OnyxCard, contentColor = ChampagneGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Private Groups") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Friend Requests") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Directory") })
            }
            Spacer(Modifier.height(10.dp))
            when (tab) {
                0 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newGroupName, onValueChange = { newGroupName = it }, label = { Text("New Group Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (newGroupName.isNotBlank()) {
                                    onCreateGroup(newGroupName, emptyList())
                                    newGroupName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = "Create Group")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups, key = { it.id }) { g ->
                            Surface(
                                color = OnyxCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldBorder),
                                modifier = Modifier.fillMaxWidth().clickable { activeGroup = g }
                            ) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(g.name, color = IvoryText, style = MaterialTheme.typography.titleMedium)
                                    Text("${g.memberUids.size} members", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val reqs = (requestsState as? UiState.Success)?.data.orEmpty()
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reqs, key = { it.id }) { req ->
                            Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(req.fromName, color = IvoryText, fontWeight = FontWeight.Bold)
                                        Text("Status: ${req.status}", color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (req.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(onClick = { onRespondFriendRequest(req.id, true) }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)) { Text("Accept") }
                                            OutlinedButton(onClick = { onRespondFriendRequest(req.id, false) }) { Text("Decline", color = ChampagneMuted) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val users = (discoverableUsersState as? UiState.Success)?.data.orEmpty()
                        .filter { it.userId != myProfile?.userId }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(users, key = { it.userId }) { u ->
                            Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GoldAvatar(u.avatarUrl, u.displayName, size = 40.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(u.displayName, color = IvoryText, fontWeight = FontWeight.Bold)
                                            Text("ID:${u.numericId} • Lv.${u.level}", color = ChampagneMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    IconButton(onClick = { if (myProfile != null) onSendFriendRequest(u.userId, myProfile.displayName) }) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = ChampagneGold)
                                    }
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
fun VisitorsScreen(
    myProfile: UserProfile?,
    visitorsState: UiState<List<ProfileVisitor>>,
    onToggleHideVisitors: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText) }
            Text("Profile Visitors", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Incognito Mode (Hide Visitors)", color = IvoryText)
                Switch(checked = myProfile?.hideVisitors == true, onCheckedChange = onToggleHideVisitors)
            }
        }
        Spacer(Modifier.height(12.dp))
        val visitors = (visitorsState as? UiState.Success)?.data.orEmpty()
        if (visitors.isEmpty()) {
            Text("No recent profile visitors recorded.", color = ChampagneMuted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visitors, key = { it.id }) { v ->
                    Surface(color = OnyxCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(v.visitorName, color = IvoryText, fontWeight = FontWeight.SemiBold)
                            Text("Visited profile", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DatingScreen(
    myProfile: UserProfile?,
    discoverableUsersState: UiState<List<UserProfile>>,
    onConfirmAdult: () -> Unit,
    onVisitProfile: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onReportUser: (String, String) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText) }
            Text("Social Discovery (18+)", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        Spacer(Modifier.height(10.dp))

        if (myProfile?.adultConfirmed != true) {
            Surface(color = OnyxCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RoyalGold), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("18+ Age Verification Required", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text(
                        text = "BLACK VOICE CHAT Social Dating is strictly for adults aged 18+. No precise GPS location is collected or shared.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                    Button(
                        onClick = onConfirmAdult,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("I Confirm I am 18+ Years Old", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val candidates = (discoverableUsersState as? UiState.Success)?.data.orEmpty()
                .filter { it.userId != myProfile.userId && !it.banned }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(candidates, key = { it.userId }) { user ->
                    Surface(color = OnyxCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GoldAvatar(user.avatarUrl, user.displayName, size = 50.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                                    Text(user.bio.ifBlank { "Lv.${user.level} Member" }, style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onVisitProfile(user.userId)
                                        onSendFriendRequest(user.userId)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Like & Connect") }
                                OutlinedButton(onClick = { onReportUser(user.userId, "Reported in Social Discovery") }) {
                                    Text("Report", color = AlertCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
