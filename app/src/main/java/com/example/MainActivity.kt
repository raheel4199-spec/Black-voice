package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.GoogleSignInHelper
import com.example.data.model.VoiceRoom
import com.example.ui.admin.AgencyPortalScreen
import com.example.ui.admin.OwnerAdminPortalScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.home.HomeLobbyScreen
import com.example.ui.room.VoiceRoomScreen
import com.example.ui.social.DatingScreen
import com.example.ui.social.MessagesAndGroupsScreen
import com.example.ui.social.ProfileScreen
import com.example.ui.social.VisitorsScreen
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BlackVoiceChatTheme
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MicEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.wallet.LevelsAndVipScreen
import com.example.ui.wallet.WalletScreen
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.RoomViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlackVoiceChatTheme {
                AppContent()
            }
        }
    }
}

private enum class RootTab { ROOMS, MESSAGES, PROFILE, ADMIN }

private sealed interface AppRoute {
    data object MainTabs : AppRoute
    data class LiveRoom(val roomId: String) : AppRoute
    data object Wallet : AppRoute
    data class LevelsVip(val vipInitial: Boolean) : AppRoute
    data object Agency : AppRoute
    data object Visitors : AppRoute
    data object Dating : AppRoute
    data object AdminPortal : AppRoute
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedRoot(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedRoot(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = MainViewModel.factory(context, currentUserId)
    )
    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val roomsState by mainViewModel.liveRoomsState.collectAsStateWithLifecycle()
    val announcementsState by mainViewModel.announcementsState.collectAsStateWithLifecycle()
    val walletHistoryState by mainViewModel.walletHistoryState.collectAsStateWithLifecycle()
    val agenciesState by mainViewModel.agenciesState.collectAsStateWithLifecycle()
    val discoverableUsersState by mainViewModel.discoverableUsersState.collectAsStateWithLifecycle()
    val friendRequestsState by mainViewModel.friendRequestsState.collectAsStateWithLifecycle()
    val groupsState by mainViewModel.privateGroupsState.collectAsStateWithLifecycle()
    val visitorsState by mainViewModel.visitorsState.collectAsStateWithLifecycle()
    val recentRoomIds by mainViewModel.recentRoomIds.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val allRooms = (roomsState as? UiState.Success)?.data.orEmpty()

    if (myProfile?.banned == true) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Account Suspended", style = MaterialTheme.typography.headlineMedium, color = AlertCrimson)
                Text("Your account has been suspended by BLACK Administration.", color = IvoryText)
                Button(
                    onClick = { GoogleSignInHelper.signOut(credentialManager, scope) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) { Text("Sign Out") }
            }
        }
        return
    }

    var currentTab by remember { mutableStateOf(RootTab.ROOMS) }
    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.MainTabs) }
    var activeRoomId by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearBanner()
        }
    }

    val openRoom: (VoiceRoom) -> Unit = { room ->
        mainViewModel.markRoomVisited(room.id)
        activeRoomId = room.id
        currentRoute = AppRoute.LiveRoom(room.id)
    }

    if (currentRoute != AppRoute.MainTabs) {
        BackHandler {
            currentRoute = AppRoute.MainTabs
        }
    }

    when (val route = currentRoute) {
        is AppRoute.LiveRoom -> {
            val roomVm: RoomViewModel = viewModel(
                key = "${currentUserId}_${route.roomId}",
                factory = RoomViewModel.factory(context, route.roomId, currentUserId)
            )
            VoiceRoomScreen(
                roomViewModel = roomVm,
                myProfile = myProfile,
                allRooms = allRooms,
                recentRoomIds = recentRoomIds,
                onSwitchRoom = openRoom,
                onPlayGameRound = { g, entry, won -> mainViewModel.playVirtualGame(g, entry, won) },
                onReportUser = { targetUid, reason -> mainViewModel.submitReport(targetUid, reason) },
                onOpenWallet = { currentRoute = AppRoute.Wallet },
                onOpenMessages = {
                    currentTab = RootTab.MESSAGES
                    currentRoute = AppRoute.MainTabs
                },
                onMinimizeRoom = { currentRoute = AppRoute.MainTabs },
                onExitRoom = {
                    activeRoomId = null
                    currentRoute = AppRoute.MainTabs
                }
            )
        }
        is AppRoute.Wallet -> {
            Scaffold(
                containerColor = ObsidianBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    WalletScreen(
                        myProfile = myProfile,
                        historyState = walletHistoryState,
                        onSubmitRequest = { type, amt, method, note ->
                            mainViewModel.submitWalletRequest(type, amt, method, note)
                        },
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.LevelsVip -> {
            Scaffold(containerColor = ObsidianBlack) { padding ->
                Box(Modifier.padding(padding)) {
                    LevelsAndVipScreen(
                        myProfile = myProfile,
                        initialVipTab = route.vipInitial,
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.Agency -> {
            Scaffold(
                containerColor = ObsidianBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    AgencyPortalScreen(
                        myProfile = myProfile,
                        agenciesState = agenciesState,
                        onRegisterAgency = { name, desc, owner ->
                            mainViewModel.registerAgency(name, desc, owner)
                        },
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.Visitors -> {
            Scaffold(containerColor = ObsidianBlack) { padding ->
                Box(Modifier.padding(padding)) {
                    VisitorsScreen(
                        myProfile = myProfile,
                        visitorsState = visitorsState,
                        onToggleHideVisitors = { hide ->
                            if (myProfile != null) {
                                mainViewModel.updateProfile(
                                    myProfile.displayName,
                                    myProfile.bio,
                                    myProfile.avatarUrl,
                                    myProfile.frameId,
                                    hide,
                                    myProfile.adultConfirmed
                                )
                            }
                        },
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.Dating -> {
            Scaffold(
                containerColor = ObsidianBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    DatingScreen(
                        myProfile = myProfile,
                        discoverableUsersState = discoverableUsersState,
                        onConfirmAdult = {
                            if (myProfile != null) {
                                mainViewModel.updateProfile(
                                    myProfile.displayName,
                                    myProfile.bio,
                                    myProfile.avatarUrl,
                                    myProfile.frameId,
                                    myProfile.hideVisitors,
                                    true
                                )
                            }
                        },
                        onVisitProfile = { targetUid ->
                            if (myProfile != null && !myProfile.hideVisitors) {
                                mainViewModel.recordVisit(targetUid, myProfile.displayName)
                            }
                        },
                        onSendFriendRequest = { targetUid ->
                            if (myProfile != null) {
                                mainViewModel.sendFriendRequest(targetUid, myProfile.displayName)
                            }
                        },
                        onReportUser = { targetUid, reason ->
                            mainViewModel.submitReport(targetUid, reason)
                        },
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.AdminPortal -> {
            val adminVm: AdminViewModel = viewModel(
                key = "${currentUserId}_admin",
                factory = AdminViewModel.factory(context, currentUserId)
            )
            Scaffold(containerColor = ObsidianBlack) { padding ->
                Box(Modifier.padding(padding)) {
                    OwnerAdminPortalScreen(
                        myProfile = myProfile,
                        adminViewModel = adminVm,
                        onBack = { currentRoute = AppRoute.MainTabs }
                    )
                }
            }
        }
        is AppRoute.MainTabs -> {
            val showAdminTab = myProfile?.isOwnerOrAdmin == true
            val tabs = if (showAdminTab) {
                listOf(RootTab.ROOMS, RootTab.MESSAGES, RootTab.PROFILE, RootTab.ADMIN)
            } else {
                listOf(RootTab.ROOMS, RootTab.MESSAGES, RootTab.PROFILE)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
                val useRail = maxWidth >= 600.dp
                Scaffold(
                    containerColor = ObsidianBlack,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            Column {
                                MinimizedRoomBar(
                                    activeRoomId = activeRoomId,
                                    rooms = allRooms,
                                    onReopen = { id -> currentRoute = AppRoute.LiveRoom(id) },
                                    onClose = { activeRoomId = null }
                                )
                                NavigationBar(containerColor = CharcoalSurface) {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        val (label, icon) = tabMeta(tab)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab == RootTab.ADMIN) {
                                                    currentRoute = AppRoute.AdminPortal
                                                } else {
                                                    currentTab = tab
                                                }
                                            },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ChampagneGold,
                                                selectedTextColor = ChampagneGold,
                                                unselectedIconColor = ChampagneMuted,
                                                unselectedTextColor = ChampagneMuted,
                                                indicatorColor = OnyxElevated
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        if (useRail) {
                            NavigationRail(containerColor = CharcoalSurface) {
                                tabs.forEach { tab ->
                                    val (label, icon) = tabMeta(tab)
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = {
                                            if (tab == RootTab.ADMIN) {
                                                currentRoute = AppRoute.AdminPortal
                                            } else {
                                                currentTab = tab
                                            }
                                        },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            if (useRail) {
                                MinimizedRoomBar(
                                    activeRoomId = activeRoomId,
                                    rooms = allRooms,
                                    onReopen = { id -> currentRoute = AppRoute.LiveRoom(id) },
                                    onClose = { activeRoomId = null }
                                )
                            }
                            when (currentTab) {
                                RootTab.ROOMS -> HomeLobbyScreen(
                                    myProfile = myProfile,
                                    roomsState = roomsState,
                                    announcementsState = announcementsState,
                                    onOpenRoom = openRoom,
                                    onCreateRoom = { title, topic, cat, flag, cap, locked, pwd ->
                                        mainViewModel.createRoom(
                                            title = title,
                                            topic = topic,
                                            category = cat,
                                            countryFlag = flag,
                                            seatCapacity = cap,
                                            locked = locked,
                                            passwordCode = pwd,
                                            ownerName = myProfile?.displayName ?: "BLACK Host",
                                            ownerAvatar = myProfile?.avatarUrl.orEmpty(),
                                            onCreated = { newId ->
                                                activeRoomId = newId
                                                currentRoute = AppRoute.LiveRoom(newId)
                                            }
                                        )
                                    },
                                    onOpenWallet = { currentRoute = AppRoute.Wallet }
                                )
                                RootTab.MESSAGES -> MessagesAndGroupsScreen(
                                    myProfile = myProfile,
                                    requestsState = friendRequestsState,
                                    groupsState = groupsState,
                                    discoverableUsersState = discoverableUsersState,
                                    observeGroupMessages = { gid -> mainViewModel.observeGroupMessages(gid) },
                                    onRespondFriendRequest = { id, accept -> mainViewModel.respondFriendRequest(id, accept) },
                                    onSendFriendRequest = { toUid, fromName -> mainViewModel.sendFriendRequest(toUid, fromName) },
                                    onCreateGroup = { name, members -> mainViewModel.createPrivateGroup(name, members) },
                                    onSendGroupMessage = { gid, sender, content -> mainViewModel.sendGroupMessage(gid, sender, content) }
                                )
                                RootTab.PROFILE, RootTab.ADMIN -> ProfileScreen(
                                    myProfile = myProfile,
                                    onOpenWallet = { currentRoute = AppRoute.Wallet },
                                    onOpenLevels = { currentRoute = AppRoute.LevelsVip(false) },
                                    onOpenVip = { currentRoute = AppRoute.LevelsVip(true) },
                                    onOpenAgency = { currentRoute = AppRoute.Agency },
                                    onOpenVisitors = { currentRoute = AppRoute.Visitors },
                                    onOpenDating = { currentRoute = AppRoute.Dating },
                                    onOpenAdminPortal = { currentRoute = AppRoute.AdminPortal },
                                    onUpdateProfile = { name, bio, avatar, frame, hide, adult ->
                                        mainViewModel.updateProfile(name, bio, avatar, frame, hide, adult)
                                    },
                                    onSignOut = {
                                        activeRoomId = null
                                        GoogleSignInHelper.signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimizedRoomBar(
    activeRoomId: String?,
    rooms: List<VoiceRoom>,
    onReopen: (String) -> Unit,
    onClose: () -> Unit
) {
    val room = rooms.firstOrNull { it.id == activeRoomId } ?: return
    Surface(
        color = OnyxElevated,
        border = BorderStroke(1.dp, GoldBorder),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReopen(room.id) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MicEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Active Room: ${room.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close mini bar", tint = ChampagneMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun tabMeta(tab: RootTab): Pair<String, androidx.compose.ui.graphics.vector.ImageVector> = when (tab) {
    RootTab.ROOMS -> "Rooms" to Icons.Default.Home
    RootTab.MESSAGES -> "Messages" to Icons.Default.Mail
    RootTab.PROFILE -> "Profile" to Icons.Default.Person
    RootTab.ADMIN -> "BLACK" to Icons.Default.AdminPanelSettings
}
