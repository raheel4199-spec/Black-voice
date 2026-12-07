package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.Agency
import com.example.data.model.AuditLog
import com.example.data.model.GiftItem
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.WalletTransaction
import com.example.data.repository.AdminAndAgencyRepository
import com.example.data.repository.RoomAndGiftRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    val currentUserId: String,
    private val adminRepo: AdminAndAgencyRepository,
    private val roomRepo: RoomAndGiftRepository
) : ViewModel() {

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        adminRepo.observeAllUsersForAdmin()
            .toUiStateFlow(viewModelScope, "Failed to load users")

    val walletRequestsState: StateFlow<UiState<List<WalletTransaction>>> =
        adminRepo.observeAllWalletRequestsForAdmin()
            .toUiStateFlow(viewModelScope, "Failed to load wallet requests")

    val giftsState: StateFlow<UiState<List<GiftItem>>> =
        roomRepo.observeActiveGifts()
            .toUiStateFlow(viewModelScope, "Failed to load gifts")

    val roomsState: StateFlow<UiState<List<VoiceRoom>>> =
        roomRepo.observeLiveRooms()
            .toUiStateFlow(viewModelScope, "Failed to load rooms")

    val agenciesState: StateFlow<UiState<List<Agency>>> =
        adminRepo.observeAgencies()
            .toUiStateFlow(viewModelScope, "Failed to load agencies")

    val reportsState: StateFlow<UiState<List<ReportItem>>> =
        adminRepo.observeAllReportsForAdmin()
            .toUiStateFlow(viewModelScope, "Failed to load reports")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        adminRepo.observeAuditLogs()
            .toUiStateFlow(viewModelScope, "Failed to load audit logs")

    private val _adminBanner = MutableStateFlow<String?>(null)
    val adminBanner: StateFlow<String?> = _adminBanner.asStateFlow()

    fun clearBanner() {
        _adminBanner.value = null
    }

    fun seedStarterCatalog() {
        viewModelScope.launch {
            adminRepo.adminSeedCatalogIfEmpty()
                .onSuccess { _adminBanner.value = "Starter gifts & BLACK announcement ready" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Seed failed" }
        }
    }

    fun updateUserRoleAndBan(targetUid: String, role: String, banned: Boolean) {
        viewModelScope.launch {
            adminRepo.adminUpdateUserRoleAndBan(targetUid, role, banned)
                .onSuccess { _adminBanner.value = "Updated user role=$role, banned=$banned" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun adjustUserCoins(targetUid: String, delta: Long, reason: String) {
        viewModelScope.launch {
            adminRepo.adminAdjustUserCoins(targetUid, delta, reason)
                .onSuccess { _adminBanner.value = "Adjusted coins by $delta" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun reviewWalletRequest(tx: WalletTransaction, approve: Boolean) {
        viewModelScope.launch {
            adminRepo.adminReviewWalletRequest(tx, approve)
                .onSuccess { _adminBanner.value = if (approve) "Request approved" else "Request rejected" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Review failed" }
        }
    }

    fun createGift(name: String, category: String, coinCost: Long) {
        viewModelScope.launch {
            adminRepo.adminCreateGift(name, category, coinCost)
                .onSuccess { _adminBanner.value = "Gift '$name' added to live catalog" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Gift creation failed" }
        }
    }

    fun verifyAgency(agencyId: String, verified: Boolean, commissionRate: Long) {
        viewModelScope.launch {
            adminRepo.adminVerifyAgency(agencyId, verified, commissionRate)
                .onSuccess { _adminBanner.value = "Agency updated" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun closeRoom(roomId: String) {
        viewModelScope.launch {
            adminRepo.adminCloseRoom(roomId)
                .onSuccess { _adminBanner.value = "Room closed by BLACK Super Admin" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed to close room" }
        }
    }

    fun publishAnnouncement(text: String) {
        viewModelScope.launch {
            adminRepo.adminPublishAnnouncement(text)
                .onSuccess { _adminBanner.value = "Global announcement published" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Publish failed" }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            adminRepo.adminResolveReport(reportId, status)
                .onSuccess { _adminBanner.value = "Report marked $status" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    companion object {
        fun factory(context: Context, currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
                AdminViewModel(
                    currentUserId = currentUserId,
                    adminRepo = AdminAndAgencyRepository(db),
                    roomRepo = RoomAndGiftRepository(db)
                )
            }
        }
    }
}
