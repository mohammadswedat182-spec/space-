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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RocketLaunch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameEconomy
import com.example.model.PlanetCatalog
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.MintOnline
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.StarGold

private data class RocketTierSpec(
    val requiredLevel: Int,
    val nameAr: String,
    val destinationAr: String,
    val accent: Color
)

private val rocketCatalog = listOf(
    RocketTierSpec(1, "كبسولة الأردن الأولى", "قاعدة الانطلاق في الأردن", CyanFuel),
    RocketTierSpec(2, "صاروخ القمر المطور", "قوة دفع أكبر للوصول إلى 100,000 كم", Color(0xFFD9E2F5)),
    RocketTierSpec(4, "مركبة المريخ النفاثة", "قوة دفع عالية للوصول إلى 500,000 كم", Color(0xFFFF6B4A)),
    RocketTierSpec(6, "مدمرة عواصف المشتري", "تختصر الطريق نحو 2,000,000 كم", Color(0xFFF4A261)),
    RocketTierSpec(9, "طراد حلقات زحل", "انطلاق فائق نحو 6,000,000 كم", StarGold),
    RocketTierSpec(12, "سفينة نبتون النجمية", "أعلى قوة دفع نحو 15,000,000 كم", Color(0xFF48BFE3))
)

@Composable
fun RocketsShopScreen(
    progress: PlayerProgress,
    onUpgradeRocket: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMaxed = progress.rocketLevel >= GameEconomy.MAX_ROCKET_LEVEL
    val nextCost = GameEconomy.upgradeCost(UpgradeType.ROCKET, progress.rocketLevel)
    val canAfford = !isMaxed && progress.coins >= nextCost
    val nextUnlockPlanet = PlanetCatalog.planets.firstOrNull { it.minRocketLevel > progress.rocketLevel }

    Surface(
        color = NebulaSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .border(1.dp, SolarOrange.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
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
                        text = "متجر الصواريخ",
                        style = MaterialTheme.typography.titleLarge,
                        color = SolarOrange
                    )
                    Text(
                        text = "مستوى صاروخك الحالي: ${progress.rocketLevel} / ${GameEconomy.MAX_ROCKET_LEVEL} • ${GameEconomy.rocketTierName(progress.rocketLevel)}",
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
                    modifier = Modifier.testTag("close_rockets_shop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق متجر الصواريخ",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Primary Rocket Upgrade Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicCardElevated),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, SolarOrange.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(SolarOrange.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = SolarOrange,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMaxed) "الأسطول النجمي مكتمل!" else "تطوير الصاروخ إلى المستوى ${progress.rocketLevel + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isMaxed) {
                                "أقصى قوة دفع: ${"%.1fx".format(GameEconomy.rocketThrustMultiplier(progress.rocketLevel))}"
                            } else {
                                "يزيد قوة الارتفاع من ${"%.2fx".format(GameEconomy.rocketThrustMultiplier(progress.rocketLevel))} إلى ${"%.2fx".format(GameEconomy.rocketThrustMultiplier(progress.rocketLevel + 1))}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onUpgradeRocket,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) SolarOrange else CosmicOutline,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upgrade_rocket_button")
                    ) {
                        Text(
                            text = if (isMaxed) "أقصى حد" else "تطوير • $nextCost",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Rocket Fleet Catalog
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rocketCatalog, key = { it.requiredLevel }) { tier ->
                    val unlocked = progress.rocketLevel >= tier.requiredLevel
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (unlocked) CosmicCard else CosmicCard.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (unlocked) tier.accent.copy(alpha = 0.5f) else CosmicOutline.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = if (unlocked) tier.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tier.nameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${tier.destinationAr} • يتطلب مستوى ${tier.requiredLevel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (unlocked) {
                                Surface(
                                    color = MintOnline.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MintOnline,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "مفتوح",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MintOnline
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "مستوى ${tier.requiredLevel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
