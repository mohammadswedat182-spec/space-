package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameEconomy
import com.example.model.PlanetCatalog
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.MintOnline
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.StarGold

@Composable
fun UpgradesScreen(
    progress: PlayerProgress,
    onBuyUpgrade: (UpgradeType) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val planet = PlanetCatalog.getPlanet(progress.currentPlanetIndex)

    Surface(
        color = NebulaSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .border(1.dp, CosmicOutline, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "متجر الترقيات",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "طوّر المجرفة والشنطة ومعززات الإنترنت السحابية",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = CosmicCard,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, StarGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "عملات النجوم",
                            tint = StarGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${progress.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = StarGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_upgrades_shop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق متجر الترقيات",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    val cur = GameEconomy.shovelFuelPerDig(planet.index, progress.shovelLevel)
                    val next = GameEconomy.shovelFuelPerDig(planet.index, progress.shovelLevel + 1)
                    UpgradeShopCard(
                        icon = Icons.Rounded.Hardware,
                        accent = CyanFuel,
                        title = "المجرفة • ${GameEconomy.shovelTierName(progress.shovelLevel)}",
                        level = progress.shovelLevel,
                        maxLevel = GameEconomy.MAX_SHOVEL_LEVEL,
                        statLine = "الحفر: +$cur ← +$next وقود",
                        cost = GameEconomy.upgradeCost(UpgradeType.SHOVEL, progress.shovelLevel),
                        coins = progress.coins,
                        isOnlineBadge = false,
                        testTag = "upgrade_shovel_button",
                        onBuy = { onBuyUpgrade(UpgradeType.SHOVEL) }
                    )
                }

                item {
                    val cur = GameEconomy.backpackCapacity(progress.backpackLevel)
                    val next = GameEconomy.backpackCapacity(progress.backpackLevel + 1)
                    UpgradeShopCard(
                        icon = Icons.Rounded.Backpack,
                        accent = Color(0xFF7DF9FF),
                        title = "الشنطة • ${GameEconomy.backpackTierName(progress.backpackLevel)}",
                        level = progress.backpackLevel,
                        maxLevel = GameEconomy.MAX_BACKPACK_LEVEL,
                        statLine = "السعة: $cur ← $next وقود",
                        cost = GameEconomy.upgradeCost(UpgradeType.BACKPACK, progress.backpackLevel),
                        coins = progress.coins,
                        isOnlineBadge = false,
                        testTag = "upgrade_backpack_button",
                        onBuy = { onBuyUpgrade(UpgradeType.BACKPACK) }
                    )
                }

                item {
                    val curRate = GameEconomy.autoDroneFuelPerTick(planet.index, progress.autoDroneLevel)
                    val nextRate = GameEconomy.autoDroneFuelPerTick(planet.index, progress.autoDroneLevel + 1)
                    UpgradeShopCard(
                        icon = Icons.Rounded.SmartToy,
                        accent = MintOnline,
                        title = "حفّار الدرون السحابي",
                        level = progress.autoDroneLevel,
                        maxLevel = GameEconomy.MAX_ONLINE_UPGRADE_LEVEL,
                        statLine = "تعدين تلقائي أونلاين: +$curRate ← +$nextRate وقود",
                        cost = GameEconomy.upgradeCost(UpgradeType.ONLINE_DRONE, progress.autoDroneLevel),
                        coins = progress.coins,
                        isOnlineBadge = true,
                        testTag = "upgrade_drone_button",
                        onBuy = { onBuyUpgrade(UpgradeType.ONLINE_DRONE) }
                    )
                }

                item {
                    val curMult = "%.2fx".format(GameEconomy.coinMultiplierFactor(progress.multiplierLevel))
                    val nextMult = "%.2fx".format(GameEconomy.coinMultiplierFactor(progress.multiplierLevel + 1))
                    UpgradeShopCard(
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StarGold,
                        title = "مضاعف النجوم المتصل",
                        level = progress.multiplierLevel,
                        maxLevel = GameEconomy.MAX_ONLINE_UPGRADE_LEVEL,
                        statLine = "مضاعف أرباح الإطلاق والتفريغ: $curMult ← $nextMult",
                        cost = GameEconomy.upgradeCost(UpgradeType.ONLINE_MULTIPLIER, progress.multiplierLevel),
                        coins = progress.coins,
                        isOnlineBadge = true,
                        testTag = "upgrade_multiplier_button",
                        onBuy = { onBuyUpgrade(UpgradeType.ONLINE_MULTIPLIER) }
                    )
                }

                item {
                    val curCrit = GameEconomy.criticalChancePercent(progress.magnetLevel)
                    val nextCrit = GameEconomy.criticalChancePercent(progress.magnetLevel + 1)
                    UpgradeShopCard(
                        icon = Icons.Rounded.Bolt,
                        accent = Color(0xFFE0AAFF),
                        title = "مغناطيس البلورات الكوني",
                        level = progress.magnetLevel,
                        maxLevel = GameEconomy.MAX_ONLINE_UPGRADE_LEVEL,
                        statLine = "فرصة ضربة ذهبية 3x: $curCrit% ← $nextCrit%",
                        cost = GameEconomy.upgradeCost(UpgradeType.ONLINE_MAGNET, progress.magnetLevel),
                        coins = progress.coins,
                        isOnlineBadge = true,
                        testTag = "upgrade_magnet_button",
                        onBuy = { onBuyUpgrade(UpgradeType.ONLINE_MAGNET) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UpgradeShopCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    level: Int,
    maxLevel: Int,
    statLine: String,
    cost: Long,
    coins: Long,
    isOnlineBadge: Boolean,
    testTag: String,
    onBuy: () -> Unit
) {
    val isMaxed = level >= maxLevel
    val canAfford = !isMaxed && coins >= cost

    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicCard),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$title (م$level/$maxLevel)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isOnlineBadge) {
                        Icon(
                            imageVector = Icons.Rounded.CloudQueue,
                            contentDescription = "أونلاين",
                            tint = MintOnline,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = statLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onBuy,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) accent else CosmicOutline,
                    contentColor = DeepSpaceBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(
                    text = if (isMaxed) "مكتمل" else "$cost نجمة",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
