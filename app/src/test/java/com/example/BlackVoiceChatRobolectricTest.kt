package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.ui.auth.AuthScreen
import com.example.ui.home.HomeLobbyScreen
import com.example.ui.theme.BlackVoiceChatTheme
import com.example.ui.wallet.WalletScreen
import com.example.viewmodel.UiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BlackVoiceChatRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authScreenDisplaysBlackVoiceChatBrandingAndGoogleSignIn() {
        composeRule.setContent {
            BlackVoiceChatTheme {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeRule.onNodeWithText("BLACK VOICE CHAT").assertIsDisplayed()
        composeRule.onNodeWithText("Live party,\nhave fun online!").assertIsDisplayed()
        composeRule.onNodeWithText("Recently").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_sign_in_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Phone Login").assertIsDisplayed()
        composeRule.onNodeWithTag("country_selector_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_submit_login_button").assertIsDisplayed()
    }

    @Test
    fun lobbyAndWalletScreensRenderCoreControls() {
        val blackOwner = UserProfile(
            id = "u_black",
            userId = "u_black",
            displayName = "BLACK",
            numericId = "4197350",
            coins = 1000000L,
            diamonds = 50000L,
            role = "owner"
        )
        val sampleRoom = VoiceRoom(
            id = "room_1",
            numericId = "4197350",
            title = "BLACK Royal Lounge",
            ownerUid = "u_black",
            ownerName = "BLACK",
            seatCapacity = 15L,
            onlineCount = 12L
        )

        composeRule.setContent {
            BlackVoiceChatTheme {
                HomeLobbyScreen(
                    myProfile = blackOwner,
                    roomsState = UiState.Success(listOf(sampleRoom)),
                    announcementsState = UiState.Success(emptyList()),
                    onOpenRoom = {},
                    onCreateRoom = { _, _, _, _, _, _, _ -> },
                    onOpenWallet = {}
                )
            }
        }
        composeRule.onNodeWithText("BLACK Royal Lounge").assertIsDisplayed()
        composeRule.onNodeWithText("15 Mic").assertIsDisplayed()
        composeRule.onNodeWithTag("create_room_button").assertIsDisplayed()
    }

    @Test
    fun walletScreenDisplaysCoinsAndDiamondsTabs() {
        val profile = UserProfile(userId = "u1", displayName = "Member", coins = 3L, diamonds = 0L)
        composeRule.setContent {
            BlackVoiceChatTheme {
                WalletScreen(
                    myProfile = profile,
                    historyState = UiState.Success(emptyList()),
                    onSubmitRequest = { _, _, _, _ -> },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("My Wallet").assertIsDisplayed()
        composeRule.onNodeWithTag("wallet_tab_Coins").assertIsDisplayed()
        composeRule.onNodeWithTag("wallet_tab_Diamonds").assertIsDisplayed()
        composeRule.onNodeWithTag("topup_pack_pack_1").assertIsDisplayed()
    }
}
