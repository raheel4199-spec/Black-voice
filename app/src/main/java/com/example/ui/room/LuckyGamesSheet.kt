package com.example.ui.room

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxCard
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import java.security.SecureRandom

private data class VirtualMiniGame(
    val id: String,
    val title: String,
    val entryCost: Long,
    val maxMultiplier: Int,
    val hot: Boolean,
    val icon: ImageVector
)

private val VIRTUAL_GAMES = listOf(
    VirtualMiniGame("ferris", "Ferris Wheel", 50, 5, false, Icons.Default.Star),
    VirtualMiniGame("ludo", "Ludo", 100, 4, false, Icons.Default.Casino),
    VirtualMiniGame("roulette", "Roulette", 100, 8, true, Icons.Default.Casino),
    VirtualMiniGame("yummy", "Yummy", 50, 5, false, Icons.Default.SportsEsports),
    VirtualMiniGame("cleopatra", "CleopatraSlot", 150, 10, true, Icons.Default.Star),
    VirtualMiniGame("lucky77", "Lucky77", 100, 7, true, Icons.Default.Star),
    VirtualMiniGame("football", "BountyFootball", 100, 6, true, Icons.Default.SportsSoccer),
    VirtualMiniGame("mahjong", "MahjongSlots", 200, 8, true, Icons.Default.Casino),
    VirtualMiniGame("fishing", "FishingStar", 100, 6, true, Icons.Default.SportsEsports),
    VirtualMiniGame("greedy", "GreedyPro", 100, 6, true, Icons.Default.Casino),
    VirtualMiniGame("pirate", "PirateKing", 150, 8, true, Icons.Default.Star),
    VirtualMiniGame("fruit77", "Fruit77", 50, 5, false, Icons.Default.Star)
)

@Composable
fun LuckyGamesSheet(
    userCoins: Long,
    onPlayRound: (gameName: String, entryPoints: Long, resultPoints: Long) -> Unit,
    onClose: () -> Unit
) {
    var showRulesDialog by remember { mutableStateOf(false) }
    var lastResultText by remember { mutableStateOf<String?>(null) }
    val rng = remember { SecureRandom() }

    Surface(
        color = OnyxCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Game",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChampagneGold
                    )
                    IconButton(onClick = { showRulesDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Odds & Rules",
                            tint = IvoryText
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Virtual Coins: $userCoins", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ChampagneMuted)
                    }
                }
            }

            Text(
                text = "Entertainment Mini-Games • Virtual Points Only (No Cash Payout)",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneMuted
            )

            if (lastResultText != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = OnyxElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lastResultText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneGold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(340.dp)
            ) {
                items(VIRTUAL_GAMES, key = { it.id }) { game ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                if (userCoins < game.entryCost) {
                                    lastResultText = "Need ${game.entryCost} virtual coins to play ${game.title}."
                                } else {
                                    val roll = rng.nextInt(100)
                                    val mult = when {
                                        roll < 5 -> game.maxMultiplier
                                        roll < 25 -> 2
                                        roll < 50 -> 1
                                        else -> 0
                                    }
                                    val won = game.entryCost * mult
                                    lastResultText = if (won > 0) {
                                        "${game.title}: Rolled ${mult}x ($won virtual pts)"
                                    } else {
                                        "${game.title}: Entry ${game.entryCost} coins — Better luck next spin!"
                                    }
                                    onPlayRound(game.title, game.entryCost, won)
                                }
                            }
                            .testTag("game_tile_${game.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .background(
                                    Brush.linearGradient(listOf(DeepBronzeGold, OnyxElevated)),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = game.icon,
                                contentDescription = game.title,
                                tint = ChampagneGold,
                                modifier = Modifier.size(30.dp)
                            )
                            if (game.hot) {
                                Surface(
                                    color = RoyalGold,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)
                                ) {
                                    Text(
                                        text = "HOT!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBlack,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${game.entryCost} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }
            }
        }
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = OnyxCard,
            title = { Text("Virtual Game Probability & Rules", color = ChampagneGold) },
            text = {
                Text(
                    text = "• Virtual coins only: outcomes have zero real-world monetary value and cannot be cashed out.\n" +
                        "• Odds per round (SecureRandom):\n" +
                        "  - 5% Top Multiplier (4x–10x virtual points)\n" +
                        "  - 20% 2x virtual points\n" +
                        "  - 25% 1x virtual points\n" +
                        "  - 50% 0x (entry spent)\n" +
                        "• All rounds are logged to your My Wallet -> Bill ledger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
            },
            confirmButton = {
                Button(
                    onClick = { showRulesDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) {
                    Text("Understood")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRulesDialog = false }) { Text("Close", color = ChampagneMuted) }
            }
        )
    }
}
