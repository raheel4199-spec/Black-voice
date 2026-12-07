package com.example.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCatalogDefaults
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MicEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxCard
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.UiState

@Composable
fun WalletScreen(
    myProfile: UserProfile?,
    historyState: UiState<List<WalletTransaction>>,
    onSubmitRequest: (txType: String, amount: Long, method: String, note: String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Coins, 1 = Diamonds
    var showBillDialog by remember { mutableStateOf(false) }
    var showPointRequestDialog by remember { mutableStateOf(false) }
    var withdrawAmountInput by remember { mutableStateOf("") }
    var withdrawPayoutInfo by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(16.dp)
    ) {
        // Header matching My Wallet screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
            }
            Text("My Wallet", style = MaterialTheme.typography.titleLarge, color = IvoryText)
            TextButton(onClick = { showBillDialog = true }, modifier = Modifier.testTag("wallet_bill_button")) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Bill", color = ChampagneGold)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Segmented Coins | Diamonds Toggle
        Surface(
            color = OnyxElevated,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("Coins", "Diamonds").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        color = if (active) IvoryText else OnyxElevated,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                            .testTag("wallet_tab_$label")
                    ) {
                        Text(
                            text = label,
                            color = if (active) ObsidianBlack else ChampagneMuted,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (selectedTab == 0) {
            // Coins Hero Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(OnyxCard, DeepBronzeGold.copy(alpha = 0.45f))))
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("My Coins total", style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${myProfile?.coins ?: 0}.0",
                            style = MaterialTheme.typography.displaySmall,
                            color = IvoryText
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Crown Coin",
                        tint = ChampagneGold,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Top-Up Request Grid (Admin-reviewed in this build)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(AppCatalogDefaults.RECHARGE_PACKAGES, key = { it.id }) { pack ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OnyxCard),
                        border = BorderStroke(1.dp, GoldBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clickable {
                                onSubmitRequest(
                                    "topup_request",
                                    pack.coins,
                                    "Package ${pack.priceUsd}",
                                    "User requested ${pack.coins} coins (${pack.priceUsd}) pending BLACK Admin verification"
                                )
                            }
                            .testTag("topup_pack_${pack.id}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${pack.coins}", style = MaterialTheme.typography.titleMedium, color = IvoryText, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${pack.baseCoins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneMuted,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(OnyxElevated)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pack.priceUsd, color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OnyxCard),
                        border = BorderStroke(1.dp, RoyalGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clickable { showPointRequestDialog = true }
                            .testTag("wallet_request_points_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = ChampagneGold)
                            Spacer(Modifier.height(6.dp))
                            Text("Request Admin Points", color = ChampagneGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            // Diamonds & Withdrawal Request
            Surface(
                color = OnyxCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Diamond, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("My Diamonds: ${myProfile?.diamonds ?: 0}", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                    }
                    Text(
                        text = "Diamonds earned from room gifts can be submitted for BLACK Owner withdrawal review. Minimum: 1,000 Diamonds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneMuted
                    )
                    OutlinedTextField(
                        value = withdrawAmountInput,
                        onValueChange = { withdrawAmountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Diamonds Amount") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = withdrawPayoutInfo,
                        onValueChange = { withdrawPayoutInfo = it },
                        label = { Text("Payout Method / Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val amt = withdrawAmountInput.toLongOrNull() ?: 0L
                            val available = myProfile?.diamonds ?: 0L
                            if (amt in 1000L..available) {
                                onSubmitRequest("withdraw_request", amt, "Manual Payout", withdrawPayoutInfo.ifBlank { "Standard withdrawal" })
                                withdrawAmountInput = ""
                                withdrawPayoutInfo = ""
                            }
                        },
                        enabled = (withdrawAmountInput.toLongOrNull() ?: 0L) in 1000L..(myProfile?.diamonds ?: 0L),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Withdrawal Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPointRequestDialog) {
        var amountText by remember { mutableStateOf("5000") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPointRequestDialog = false },
            containerColor = OnyxCard,
            title = { Text("Request Points from BLACK Admin", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("User-to-user transfers are disabled. Only BLACK / Super Admin can approve and credit points.", style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter { c -> c.isDigit() } }, label = { Text("Coins Requested") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Note / Reason") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = (amountText.toLongOrNull() ?: 0L).coerceAtLeast(1L)
                        onSubmitRequest("point_request", amt, "Admin Review", reason.ifBlank { "Member point request" })
                        showPointRequestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showPointRequestDialog = false }) { Text("Cancel", color = ChampagneMuted) }
            }
        )
    }

    if (showBillDialog) {
        AlertDialog(
            onDismissRequest = { showBillDialog = false },
            containerColor = OnyxCard,
            title = { Text("Wallet Ledger (Bill)", color = ChampagneGold) },
            text = {
                val items = (historyState as? UiState.Success)?.data.orEmpty()
                if (items.isEmpty()) {
                    Text("No transactions recorded yet.", color = ChampagneMuted)
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.id }) { tx ->
                            Surface(color = OnyxElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tx.txType.uppercase(), color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "${tx.amount} • ${tx.status}",
                                            color = if (tx.status == "completed") MicEmerald else ChampagneMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (!tx.note.isNullOrBlank()) {
                                        Text(tx.note.orEmpty(), color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBillDialog = false }) { Text("Close", color = ChampagneGold) }
            }
        )
    }
}

@Composable
fun LevelsAndVipScreen(
    myProfile: UserProfile?,
    initialVipTab: Boolean = false,
    onBack: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(if (initialVipTab) 1 else 0) }
    var levelCategory by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
            }
            Text("Levels & VIP", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }

        TabRow(selectedTabIndex = modeTab, containerColor = OnyxCard, contentColor = ChampagneGold) {
            Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("My Level (1-150)") })
            Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("VIP & Aristocracy") })
        }

        Spacer(Modifier.height(14.dp))

        if (modeTab == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Wealth", "Growth", "Charm").forEachIndexed { idx, label ->
                    OutlinedButton(
                        onClick = { levelCategory = idx },
                        border = BorderStroke(1.dp, if (levelCategory == idx) RoyalGold else GoldBorder)
                    ) {
                        Text(label, color = if (levelCategory == idx) ChampagneGold else ChampagneMuted)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val curLvl = (myProfile?.level ?: 1L).coerceIn(1L, 150L)
            Surface(color = OnyxCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, GoldBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Level: Lv.$curLvl / 150", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    LinearProgressIndicator(
                        progress = { (curLvl / 150f).coerceIn(0.02f, 1f) },
                        color = RoyalGold,
                        trackColor = OnyxElevated,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Text("XP: ${myProfile?.xp ?: 0} • Earn XP via active voice room seating, hosting, and gifts.", style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(10, 30, 60, 90, 120, 150)) { tier ->
                    Surface(color = OnyxElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tier Lv.$tier", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (curLvl >= tier) "Unlocked" else "Locked",
                                color = if (curLvl >= tier) MicEmerald else ChampagneMuted
                            )
                        }
                    }
                }
            }
        } else {
            val myVip = myProfile?.vipLevel ?: 0L
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items((1..10).toList()) { vipTier ->
                    Surface(
                        color = OnyxCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (myVip >= vipTier) RoyalGold else GoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("VIP $vipTier • Royal Crest", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                                Text("Entrance Halo, Aristocracy Emojis & Seat Priority", style = MaterialTheme.typography.bodyMedium, color = ChampagneMuted)
                            }
                            Text(
                                text = if (myVip >= vipTier) "Active" else "Tier $vipTier",
                                color = if (myVip >= vipTier) MicEmerald else IvoryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
