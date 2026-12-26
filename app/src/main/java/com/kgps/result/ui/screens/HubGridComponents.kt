package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary

data class HubGridModuleItem(
    val title: String,
    val subtitle: String,
    val badgeText: String? = null,
    val icon: ImageVector,
    val accent: Color,
    val softBg: Color,
    val enabled: Boolean = true,
    val testTag: String,
    val onClick: () -> Unit
)

data class HubBottomTabSpec(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val weight: Float = 1f,
    val testTag: String
)

/**
 * Large 2-column grid centered vertically on screen while remaining scrollable
 * on shorter displays with clearance above the bottom sub-tab bar.
 */
@Composable
fun HubThumbZoneTwoColGrid(
    headerTitle: String,
    headerSubtitle: String,
    accentColor: Color,
    items: List<HubGridModuleItem>,
    showPrintPermissionBanner: Boolean = false,
    bottomPaddingDp: Int = 64,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = bottomPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            if (showPrintPermissionBanner) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AmberNotice,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "বর্তমানে আপনার অ্যাকাউন্টে PDF ও প্রিন্ট অনুমতি সীমিত আছে।",
                            fontSize = 11.sp,
                            color = SlateText
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 26.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSubtitle,
                        fontSize = 11.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val featuredFullWidthItem = if (items.size % 2 == 1 && items.isNotEmpty()) {
                items.maxByOrNull { it.title.length }
            } else {
                null
            }
            val pairedItems = if (featuredFullWidthItem != null) {
                items.filterNot { it === featuredFullWidthItem }
            } else {
                items
            }

            pairedItems.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        HubLargeGridCard(
                            item = item,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (featuredFullWidthItem != null) {
                HubWideGridCard(
                    item = featuredFullWidthItem,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HubLargeGridCard(
    item: HubGridModuleItem,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (item.enabled) 1f else 0.56f
    val cardSurface = lerp(
        MaterialTheme.colorScheme.surface,
        item.softBg,
        if (AppThemeState.isDark) 0.42f else 0.52f
    )
    val cardBorder = item.accent.copy(
        alpha = if (AppThemeState.isDark) 0.24f else 0.16f
    )
    val iconBorder = item.accent.copy(
        alpha = (if (AppThemeState.isDark) 0.30f else 0.20f) * contentAlpha
    )
    val badgeBg = item.accent.copy(
        alpha = if (AppThemeState.isDark) 0.18f else 0.10f
    )
    Surface(
        onClick = item.onClick,
        color = cardSurface,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 122.dp)
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            if (!item.enabled) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "সীমিত",
                    tint = AmberNotice,
                    modifier = Modifier
                        .size(15.dp)
                        .align(Alignment.TopEnd)
                )
            } else if (item.badgeText != null) {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = item.badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = item.accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = item.softBg.copy(alpha = contentAlpha),
                    border = BorderStroke(1.dp, iconBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.accent.copy(alpha = contentAlpha),
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        color = SlateText.copy(alpha = contentAlpha),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        fontSize = 10.5.sp,
                        lineHeight = 13.5.sp,
                        color = SlateMuted.copy(alpha = contentAlpha),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HubWideGridCard(
    item: HubGridModuleItem,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (item.enabled) 1f else 0.56f
    val cardSurface = lerp(
        MaterialTheme.colorScheme.surface,
        item.softBg,
        if (AppThemeState.isDark) 0.42f else 0.52f
    )
    val cardBorder = item.accent.copy(
        alpha = if (AppThemeState.isDark) 0.24f else 0.16f
    )
    val iconBorder = item.accent.copy(
        alpha = (if (AppThemeState.isDark) 0.30f else 0.20f) * contentAlpha
    )
    val badgeBg = item.accent.copy(
        alpha = if (AppThemeState.isDark) 0.18f else 0.10f
    )
    Surface(
        onClick = item.onClick,
        color = cardSurface,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 82.dp)
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = item.softBg.copy(alpha = contentAlpha),
                border = BorderStroke(1.dp, iconBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = SlateText.copy(alpha = contentAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = SlateMuted.copy(alpha = contentAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!item.enabled) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "সীমিত",
                    tint = AmberNotice,
                    modifier = Modifier.size(16.dp)
                )
            } else if (item.badgeText != null) {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = item.badgeText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = item.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Slim bottom sub-tab strip that auto-hides on downward scroll.
 */
@Composable
fun HubCompactBottomSubTabBar(
    tabs: List<HubBottomTabSpec>,
    selectedIndex: Int,
    visible: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(180)) { it } + fadeIn(tween(160)),
        exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(130)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSurfaceVariant.copy(alpha = 0.45f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = selectedIndex == tab.index
                        Surface(
                            onClick = { onSelectTab(tab.index) },
                            color = if (selected) TealContainer else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)) else null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(tab.weight)
                                .heightIn(min = 38.dp)
                                .minimumInteractiveComponentSize()
                                .testTag(tab.testTag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .padding(horizontal = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) TealDark else SlateMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) TealDark else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
