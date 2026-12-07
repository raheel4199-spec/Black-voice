package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.Agency
import com.example.data.model.Announcement
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.FriendRequest
import com.example.data.model.GroupMessage
import com.example.data.model.PrivateGroup
import com.example.data.model.ProfileVisitor
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.WalletTransaction
import com.example.data.repository.AdminAndAgencyRepository
import com.example.data.repository.AuthAndProfileRepository
import com.example.data.repository.RoomAndGiftRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    val currentUserId: String,
    private val authRepo: AuthAndProfileRepository,
    private val roomRepo: RoomAndGiftRepository,
    private val adminRepo: AdminAndAgencyRepository
) : ViewModel() {

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        authRepo.observeMyProfile(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load profile")

    val liveRoomsState: StateFlow<UiState<List<VoiceRoom>>> =
        roomRepo.observeLiveRooms()
            .toUiStateFlow(viewModelScope, "Failed to load voice rooms")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        authRepo.observeAnnouncements()
            .toUiStateFlow(viewModelScope, "Failed to load announcements")

    val discoverableUsersState: StateFlow<UiState<List<UserProfile>>> =
        authRepo.observeDiscoverableUsers()
            .toUiStateFlow(viewModelScope, "Failed to load members")

    val walletHistoryState: StateFlow<UiState<List<WalletTransaction>>> =
        authRepo.observeMyWalletTransactions(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load wallet ledger")

    val agenciesState: StateFlow<UiState<List<Agency>>> =
        adminRepo.observeAgencies()
            .toUiStateFlow(viewModelScope, "Failed to load agencies")

    val friendRequestsState: StateFlow<UiState<List<FriendRequest>>> =
        authRepo.observeIncomingFriendRequests(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load friend requests")

    val privateGroupsState: StateFlow<UiState<List<PrivateGroup>>> =
        authRepo.observeMyGroups(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load groups")

    val visitorsState: StateFlow<UiState<List<ProfileVisitor>>> =
        authRepo.observeVisitors(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load profile visitors")

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _recentRoomIds = MutableStateFlow<List<String>>(emptyList())
    val recentRoomIds: StateFlow<List<String>> = _recentRoomIds.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                val res = authRepo.ensureProfileInitialized(user)
                res.onSuccess { profile ->
                    val isBlackOwner = (user.isEmailVerified && user.email == AppCatalogDefaults.SUPER_ADMIN_EMAIL) ||
                        profile.isOwnerOrAdmin
                    if (isBlackOwner) {
                        adminRepo.adminSeedCatalogIfEmpty()
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Profile sync failed"
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun markRoomVisited(roomId: String) {
        _recentRoomIds.value = (listOf(roomId) + _recentRoomIds.value).distinct().take(12)
    }

    fun createRoom(
        title: String,
        topic: String,
        category: String,
        countryFlag: String,
        seatCapacity: Int,
        locked: Boolean,
        passwordCode: String,
        ownerName: String,
        ownerAvatar: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            roomRepo.createRoom(
                title = title,
                topic = topic,
                category = category,
                countryFlag = countryFlag,
                seatCapacity = seatCapacity,
                locked = locked,
                passwordCode = passwordCode,
                ownerName = ownerName,
                ownerAvatar = ownerAvatar
            ).onSuccess { roomId ->
                markRoomVisited(roomId)
                onCreated(roomId)
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not create room"
            }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarUrl: String,
        frameId: String,
        hideVisitors: Boolean,
        adultConfirmed: Boolean
    ) {
        viewModelScope.launch {
            authRepo.updateProfile(displayName, bio, avatarUrl, frameId, hideVisitors, adultConfirmed)
                .onSuccess { _statusBanner.value = "Profile updated" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun submitWalletRequest(txType: String, amount: Long, paymentMethod: String, note: String) {
        viewModelScope.launch {
            authRepo.submitWalletOrPointRequest(txType, amount, paymentMethod, note)
                .onSuccess { _statusBanner.value = "Request submitted for BLACK Admin review" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Request failed" }
        }
    }

    fun registerAgency(name: String, description: String, ownerName: String) {
        viewModelScope.launch {
            adminRepo.registerAgency(name, description, ownerName)
                .onSuccess { _statusBanner.value = "Agency registered (awaiting BLACK verification)" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Agency registration failed" }
        }
    }

    fun sendFriendRequest(toUid: String, fromName: String) {
        viewModelScope.launch {
            authRepo.sendFriendRequest(toUid, fromName)
                .onSuccess { _statusBanner.value = "Friend request sent" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to send request" }
        }
    }

    fun respondFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            authRepo.respondFriendRequest(requestId, accept)
                .onSuccess { _statusBanner.value = if (accept) "Friend request accepted" else "Declined" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun createPrivateGroup(name: String, memberUids: List<String>) {
        viewModelScope.launch {
            authRepo.createPrivateGroup(name, memberUids)
                .onSuccess { _statusBanner.value = "Private group created" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Group creation failed" }
        }
    }

    fun observeGroupMessages(groupId: String) =
        authRepo.observeGroupMessages(groupId)

    fun sendGroupMessage(groupId: String, senderName: String, content: String) {
        viewModelScope.launch {
            authRepo.sendGroupMessage(groupId, senderName, content)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Message failed" }
        }
    }

    fun recordVisit(targetUid: String, visitorName: String) {
        viewModelScope.launch {
            authRepo.recordProfileVisit(targetUid, visitorName)
        }
    }

    fun submitReport(targetUid: String, reason: String) {
        viewModelScope.launch {
            authRepo.submitReport(targetUid, reason)
                .onSuccess { _statusBanner.value = "Report submitted to BLACK moderation team" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Report failed" }
        }
    }

    fun playVirtualGame(gameName: String, entryPoints: Long, wonPoints: Long) {
        viewModelScope.launch {
            authRepo.playVirtualGame(gameName, entryPoints, wonPoints)
                .onSuccess {
                    _statusBanner.value = if (wonPoints > 0) {
                        "$gameName round complete! Virtual result: +$wonPoints pts logged"
                    } else {
                        "$gameName round complete"
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Insufficient virtual coins" }
        }
    }

    companion object {
        fun factory(context: Context, currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                MainViewModel(
                    currentUserId = currentUserId,
                    authRepo = AuthAndProfileRepository(db),
                    roomRepo = RoomAndGiftRepository(db),
                    adminRepo = AdminAndAgencyRepository(db)
                )
            }
        }
    }
}
