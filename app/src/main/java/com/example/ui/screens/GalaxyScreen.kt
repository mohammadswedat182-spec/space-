package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameEconomy
import com.example.model.LeaderboardEntry
import com.example.model.PlanetCatalog
import com.example.model.PlanetConfig
import com.example.model.PlayerProgress
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.MintOnline
import com.example.ui.theme.StarGold
import com.example.viewmodel.UiState

@Composable
fun GalaxyScreen(
    progress: PlayerProgress,
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onTravelToPlanet: (Int) -> Unit,
    onRenameCommander: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Surface(
        color = com.example.ui.theme.NebulaSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .border(1.dp, CosmicOutline, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "خريطة الكواكب والرواد",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "القائد: ${progress.commanderName} • الإطلاقات: ${progress.totalLaunches}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showRenameDialog = true },
                    modifier = Modifier.testTag("edit_commander_name_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل اسم القائد",
                        tint = CyanFuel
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_galaxy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق الخريطة",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    label = { Text("خريطة الكواكب") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanFuel.copy(alpha = 0.2f),
                        selectedLabelColor = CyanFuel
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("subtab_planet_map")
                )
                FilterChip(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    label = { Text("لوحة الرواد أونلاين") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StarGold.copy(alpha = 0.2f),
                        selectedLabelColor = StarGold
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("subtab_leaderboard")
                )
            }

            if (selectedSubTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(PlanetCatalog.planets, key = { it.index }) { planet ->
                        PlanetMapCard(
                            planet = planet,
                            isCurrent = planet.index == progress.currentPlanetIndex,
                            isUnlocked = planet.index <= progress.highestPlanetIndex,
                            rocketLevel = progress.rocketLevel,
                            onTravel = { onTravelToPlanet(planet.index) }
                        )
                    }
                }
            } else {
                when (leaderboardState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyanFuel)
                        }
                    }
                    is UiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicCard),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = leaderboardState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        val entries = leaderboardState.data
                        if (entries.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicCard),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = StarGold,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "كن أول رائد فضاء يتصدر القائمة!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(entries, key = { _, item -> item.userId }) { rank, entry ->
                                    LeaderboardRowCard(
                                        rank = rank + 1,
                                        entry = entry,
                                        isCurrentUser = entry.userId == currentUserId
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var nameInput by remember(progress.commanderName) { mutableStateOf(progress.commanderName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = CosmicCard,
            title = { Text("تعديل اسم القائد", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 30) nameInput = it },
                    label = { Text("اسمك في لوحة الرواد") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commander_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameCommander(nameInput)
                        showRenameDialog = false
                    },
                    enabled = nameInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanFuel, contentColor = DeepSpaceBg),
                    modifier = Modifier.testTag("save_commander_name_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun PlanetMapCard(
    planet: PlanetConfig,
    isCurrent: Boolean,
    isUnlocked: Boolean,
    rocketLevel: Int,
    onTravel: () -> Unit
) {
    val borderColor = when {
        isCurrent -> CyanFuel
        isUnlocked -> planet.accentPlanetColor.copy(alpha = 0.55f)
        else -> CosmicOutline.copy(alpha = 0.4f)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) CosmicCardElevated else CosmicCard
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(planet.accentPlanetColor.copy(alpha = if (isUnlocked) 0.25f else 0.1f))
                    .border(2.dp, planet.accentPlanetColor.copy(alpha = if (isUnlocked) 0.9f else 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Rounded.Public else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isUnlocked) planet.accentPlanetColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = planet.nameAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${planet.subtitleAr} • الوقود: ${planet.fuelNameAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (planet.unlockAltitudeKm == 0L) {
                        "نقطة الانطلاق الأولى"
                    } else {
                        "الارتفاع المطلوب للوصول: ${GameEconomy.formatKm(planet.unlockAltitudeKm)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUnlocked) MintOnline else StarGold
                )
            }

            when {
                isCurrent -> {
                    Surface(
                        color = CyanFuel.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = CyanFuel,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "هنا الآن",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanFuel
                            )
                        }
                    }
                }
                isUnlocked -> {
                    Button(
                        onClick = onTravel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = planet.accentPlanetColor,
                            contentColor = DeepSpaceBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("travel_planet_${planet.index}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlightTakeoff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("انتقال", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Text(
                        text = "مغلق",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val planet = PlanetCatalog.getPlanet(entry.highestPlanetIndex)
    val rankColor = when (rank) {
        1 -> StarGold
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFE09F67)
        else -> CyanFuel
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) CosmicCardElevated else CosmicCard
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isCurrentUser) 1.5.dp else 1.dp,
                color = if (isCurrentUser) MintOnline else CosmicOutline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(rankColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleMedium,
                    color = rankColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentUser) "${entry.commanderName} (أنت)" else entry.commanderName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "أبعد كوكب: ${planet.nameAr} • صاروخ م${entry.rocketLevel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.totalLaunches} إطلاق",
                    style = MaterialTheme.typography.labelLarge,
                    color = StarGold
                )
                Text(
                    text = "${entry.totalFuelCollected} وقود",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanFuel
                )
            }
        }
    }
}
