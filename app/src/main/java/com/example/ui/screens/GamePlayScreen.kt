package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game3d.Planet3DViewport
import com.example.model.FloatingBurst
import com.example.model.GameEconomy
import com.example.model.PlanetCatalog
import com.example.model.PlayerProgress
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.MintOnline
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.StarGold
import com.example.viewmodel.LaunchCelebration

@Composable
fun GamePlayScreen(
    progress: PlayerProgress,
    isCloudSynced: Boolean,
    digPulse: Long,
    isLaunching: Boolean,
    bursts: List<FloatingBurst>,
    nearCrystalId: Int?,
    nearRocketPad: Boolean,
    launchCelebration: LaunchCelebration?,
    onProximityChanged: (Int?, Boolean) -> Unit,
    onDig: () -> Unit,
    onFillRocket: () -> Unit,
    onLaunchRocket: () -> Unit,
    onOpenUpgradesShop: () -> Unit,
    onOpenRocketsShop: () -> Unit,
    onOpenGalaxyMap: () -> Unit,
    onDismissCelebration: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val planet = PlanetCatalog.getPlanet(progress.currentPlanetIndex)
    val nextPlanet = PlanetCatalog.planets.getOrNull(planet.index + 1)
    val backpackCapacity = GameEconomy.backpackCapacity(progress.backpackLevel)
    val backpackFraction = (progress.backpackFuel.toFloat() / backpackCapacity.toFloat()).coerceIn(0f, 1f)
    val readyToLaunch = progress.rocketFuel > 0L && !isLaunching
    val projectedAltitudeKm = GameEconomy.launchAltitudeKm(
        planetIndex = planet.index,
        rocketFuel = progress.rocketFuel,
        rocketLevel = progress.rocketLevel
    )
    val reachedDestination = PlanetCatalog.highestPlanetForAltitude(projectedAltitudeKm)
    val willAdvancePlanet = reachedDestination.index > planet.index
    val rocketFraction = if (nextPlanet != null) {
        (projectedAltitudeKm.toFloat() / nextPlanet.unlockAltitudeKm.toFloat()).coerceIn(0f, 1f)
    } else {
        if (progress.rocketFuel > 0L) 1f else 0f
    }
    val launchAltitudeScale = GameEconomy.launchAltitudeVisualScale(
        planetIndex = planet.index,
        rocketFuel = progress.rocketFuel,
        rocketLevel = progress.rocketLevel
    )
    val projectedLaunchCoins = GameEconomy.launchCoinsReward(
        planetIndex = planet.index,
        rocketFuel = progress.rocketFuel,
        rocketLevel = progress.rocketLevel,
        multiplierLevel = progress.multiplierLevel
    ) + if (willAdvancePlanet) reachedDestination.launchRewardCoins else 0L

    val zoneStatusText: String
    val zoneColor: Color
    when {
        isLaunching -> {
            zoneStatusText = "جارٍ الإطلاق!"
            zoneColor = SolarOrange
        }
        nearCrystalId != null -> {
            zoneStatusText = "منطقة ${planet.fuelNameAr}"
            zoneColor = planet.crystalColor
        }
        nearRocketPad -> {
            zoneStatusText = "منصة الصاروخ"
            zoneColor = MintOnline
        }
        else -> {
            zoneStatusText = planet.subtitleAr
            zoneColor = Color.White.copy(alpha = 0.85f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-screen 3D World + Bottom-Left Move Joystick
        Planet3DViewport(
            planetIndex = planet.index,
            backpackFraction = backpackFraction,
            rocketFraction = rocketFraction,
            rocketLevel = progress.rocketLevel,
            shovelLevel = progress.shovelLevel,
            autoDroneLevel = progress.autoDroneLevel,
            digPulse = digPulse,
            isLaunching = isLaunching,
            launchAltitudeScale = launchAltitudeScale,
            targetAltitudeKm = projectedAltitudeKm,
            bursts = bursts,
            onProximityChanged = onProximityChanged,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Fixed physical-coordinate HUD overlay inside safeDrawing insets
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // TOP-LEFT: Compact Shop & Galaxy Buttons
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudShopChip(
                            icon = Icons.Rounded.Storefront,
                            label = "الترقيات",
                            accent = CyanFuel,
                            testTag = "open_upgrades_shop_button",
                            onClick = onOpenUpgradesShop
                        )
                        HudShopChip(
                            icon = Icons.Rounded.RocketLaunch,
                            label = "الصواريخ",
                            accent = SolarOrange,
                            testTag = "open_rockets_shop_button",
                            onClick = onOpenRocketsShop
                        )
                        HudShopChip(
                            icon = Icons.Rounded.Explore,
                            label = "الكواكب",
                            accent = StarGold,
                            testTag = "open_galaxy_button",
                            onClick = onOpenGalaxyMap
                        )
                        Surface(
                            color = DeepSpaceBg.copy(alpha = 0.72f),
                            shape = CircleShape,
                            modifier = Modifier
                                .border(1.dp, CosmicOutline.copy(alpha = 0.6f), CircleShape)
                        ) {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.sign_out),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // TOP-RIGHT: Small Compact Zone & Stats Corner Pill
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        color = DeepSpaceBg.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .widthIn(max = 260.dp)
                            .border(1.dp, zoneColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isCloudSynced) MintOnline else CyanFuel)
                                )
                                Text(
                                    text = "${planet.nameAr} • $zoneStatusText",
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    color = zoneColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniCornerStat(
                                    icon = Icons.Rounded.Star,
                                    tint = StarGold,
                                    text = "${progress.coins}"
                                )
                                MiniCornerStat(
                                    icon = Icons.Rounded.Backpack,
                                    tint = planet.crystalColor,
                                    text = "${progress.backpackFuel}/$backpackCapacity"
                                )
                                MiniCornerStat(
                                    icon = Icons.Rounded.RocketLaunch,
                                    tint = SolarOrange,
                                    text = "${progress.rocketFuel} (∞)"
                                )
                            }
                            if (progress.rocketFuel > 0L) {
                                Text(
                                    text = "الارتفاع: ${GameEconomy.formatKm(projectedAltitudeKm)} • +$projectedLaunchCoins نجمة",
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = StarGold,
                                    fontWeight = FontWeight.Medium
                                )
                            } else if (nextPlanet != null) {
                                Text(
                                    text = "خزان لا نهائي • هدف ${nextPlanet.nameAr}: ${GameEconomy.formatKm(nextPlanet.unlockAltitudeKm)}",
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }

                // BOTTOM-RIGHT: Ergonomic Fill (Dig) + Unload (to Rocket) + Launch buttons
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = readyToLaunch || isLaunching,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val launchLabel = when {
                                isLaunching -> "انطلاق نحو ${GameEconomy.formatKm(projectedAltitudeKm)}…"
                                willAdvancePlanet -> "انطلق إلى ${reachedDestination.nameAr} (+$projectedLaunchCoins)"
                                else -> "إطلاق • ${GameEconomy.formatKm(projectedAltitudeKm)} (+$projectedLaunchCoins)"
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLaunchRocket()
                                },
                                enabled = readyToLaunch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SolarOrange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("launch_rocket_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = launchLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Unload Backpack -> Rocket button ("تفريغ")
                            val canUnload = nearRocketPad && progress.backpackFuel > 0L && !isLaunching
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onFillRocket()
                                },
                                enabled = !isLaunching,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canUnload) MintOnline else DeepSpaceBg.copy(alpha = 0.82f),
                                    contentColor = if (canUnload) DeepSpaceBg else Color.White
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .border(
                                        1.2.dp,
                                        if (canUnload) MintOnline else CosmicOutline,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .testTag("fill_rocket_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalGasStation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(5.dp))
                                Text(
                                    text = "تفريغ",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Fill Backpack / Dig with Shovel button ("تعبئة")
                            val canDig = nearCrystalId != null && !isLaunching
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDig()
                                },
                                enabled = !isLaunching,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canDig) planet.crystalColor else DeepSpaceBg.copy(alpha = 0.82f),
                                    contentColor = if (canDig) DeepSpaceBg else Color.White
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .border(
                                        1.2.dp,
                                        if (canDig) planet.crystalColor else CosmicOutline,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .testTag("dig_fuel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Hardware,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(5.dp))
                                Text(
                                    text = if (canDig) "تعبئة +${GameEconomy.shovelFuelPerDig(planet.index, progress.shovelLevel)}" else "تعبئة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (launchCelebration != null) {
        AlertDialog(
            onDismissRequest = onDismissCelebration,
            containerColor = CosmicCard,
            title = {
                Text(
                    text = if (launchCelebration.unlockedNewPlanet) {
                        "وصول ناجح إلى ${launchCelebration.toPlanetName}!"
                    } else {
                        "انطلاق مداري ناجح!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = StarGold
                )
            },
            text = {
                Text(
                    text = "ارتفع صاروخك من ${launchCelebration.fromPlanetName} مسافة ${GameEconomy.formatKm(launchCelebration.altitudeKm)} وحصلت على +${launchCelebration.bonusCoins} عملة نجم تم حفظها أونلاين.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissCelebration,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanFuel, contentColor = DeepSpaceBg),
                    modifier = Modifier.testTag("dismiss_celebration_button")
                ) {
                    Text("متابعة المغامرة")
                }
            }
        )
    }
}

@Composable
private fun HudShopChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = DeepSpaceBg.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MiniCornerStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = tint,
            fontWeight = FontWeight.Bold
        )
    }
}
