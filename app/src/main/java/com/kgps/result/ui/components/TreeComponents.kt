package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

/**
 * Expandable Material 3 Tree Group Card with animated chevron, optional badge,
 * and indented vertical tree branch rail for children.
 */
@Composable
fun TreeGroupCard(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = TealPrimary,
    badgeContainerColor: Color = TealSoft,
    icon: ImageVector? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    headerTestTag: String? = null,
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "tree_chevron_rotation"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) TealPrimary.copy(alpha = 0.45f) else SlateOutline
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            val headerMod = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                .clickable(onClick = onToggle)
                .background(if (expanded) TealSoft.copy(alpha = 0.45f) else Color.Transparent)
                .padding(horizontal = 10.dp, vertical = 7.dp)

            Row(
                modifier = headerMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Surface(
                        color = if (expanded) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) TealDark else SlateMuted,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = badgeContainerColor,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }

                if (headerTrailing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = headerTrailing
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "গুটিয়ে রাখুন" else "বিস্তারিত খুলুন",
                    tint = SlateMuted,
                    modifier = Modifier.size(20.dp).rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 5.dp, end = 7.dp, top = 6.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Floating sticky group header bar that appears only when an expanded group's real header
 * scrolls above the viewport top edge.
 */
@Composable
fun FloatingGroupStickyBar(
    visible: Boolean,
    title: String,
    badgeText: String? = null,
    icon: ImageVector? = null,
    actionLabel: String = "বন্ধ করুন",
    testTag: String? = null,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(180)) { -it } + fadeIn(tween(150)),
        exit = slideOutVertically(tween(150)) { -it } + fadeOut(tween(130)),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, TealPrimary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clickable(onClick = onAction)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealSoft.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Surface(
                        color = TealContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    color = TealPrimary,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = actionLabel,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

data class TrackedGroupInfo(
    val key: String,
    val title: String,
    val badgeText: String?,
    val icon: ImageVector,
    val expanded: Boolean,
    val topInContent: Float,
    val heightPx: Float,
    val onCollapse: () -> Unit
)

@Composable
fun TrackedGroupBox(
    key: String,
    title: String,
    badgeText: String?,
    icon: ImageVector,
    expanded: Boolean,
    contentRootY: () -> Float,
    trackedGroups: MutableMap<String, TrackedGroupInfo>?,
    onCollapse: () -> Unit,
    content: @Composable () -> Unit
) {
    if (trackedGroups == null) {
        content()
        return
    }
    var lastTop by remember(key) { mutableFloatStateOf(0f) }
    var lastHeight by remember(key) { mutableFloatStateOf(0f) }

    fun syncEntry(top: Float, height: Float) {
        val next = TrackedGroupInfo(
            key = key,
            title = title,
            badgeText = badgeText,
            icon = icon,
            expanded = expanded,
            topInContent = top,
            heightPx = height,
            onCollapse = onCollapse
        )
        val prev = trackedGroups[key]
        if (prev == null ||
            prev.expanded != next.expanded ||
            prev.title != next.title ||
            prev.badgeText != next.badgeText ||
            abs(prev.topInContent - next.topInContent) > 1f ||
            abs(prev.heightPx - next.heightPx) > 1f
        ) {
            trackedGroups[key] = next
        }
    }

    SideEffect {
        if (lastHeight > 0f) {
            syncEntry(lastTop, lastHeight)
        }
    }

    DisposableEffect(key) {
        onDispose {
            trackedGroups.remove(key)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val top = coords.positionInRoot().y - contentRootY()
                val height = coords.size.height.toFloat()
                lastTop = top
                lastHeight = height
                syncEntry(top, height)
            }
    ) {
        content()
    }
}

/**
 * Tree branch wrapper drawing a clean left vertical guide + horizontal elbow connector
 * beside each child node in a grouped tree.
 */
@Composable
fun TreeBranchItem(
    isLast: Boolean = false,
    lineColor: Color = SlateOutline,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val railW = 8.dp.toPx()
                val x = railW * 0.4f
                val midY = size.height * 0.5f
                val endY = if (isLast) midY else size.height
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, endY),
                    strokeWidth = 2f
                )
                drawLine(
                    color = lineColor,
                    start = Offset(x, midY),
                    end = Offset(railW - 1f, midY),
                    strokeWidth = 2f
                )
            }
            .padding(start = 8.dp)
    ) {
        content()
    }
}

/**
 * Modern tree branch wrapper with smooth rounded Bezier elbow connector,
 * optional node bullet dot, and active branch highlighting.
 * Works cleanly for Level 1 (groups under root category) and Level 2 (sub-settings under a group).
 */
@Composable
fun ModernTreeConnectorItem(
    isLast: Boolean = false,
    active: Boolean = false,
    isDanger: Boolean = false,
    railWidth: Dp = 18.dp,
    branchAnchorY: Dp = 30.dp,
    gapBelow: Dp = 0.dp,
    showNodeDot: Boolean = true,
    lineColor: Color? = null,
    activeLineColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val defaultLine = lineColor ?: SlateOutline.copy(alpha = 0.55f)
    val defaultActive = activeLineColor ?: if (isDanger) MaterialTheme.colorScheme.error else TealPrimary
    val resolvedDotColor by animateColorAsState(
        targetValue = if (active) defaultActive else defaultLine,
        animationSpec = tween(180),
        label = "tree_node_dot_color"
    )
    val strokeColor by animateColorAsState(
        targetValue = if (active) defaultActive.copy(alpha = 0.72f) else defaultLine,
        animationSpec = tween(180),
        label = "tree_stroke_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val railPx = railWidth.toPx()
                val trunkX = railPx * 0.42f
                val cornerR = (railPx * 0.34f).coerceAtMost(8.dp.toPx())
                val anchorY = branchAnchorY.toPx().coerceIn(cornerR + 2f, (size.height - cornerR).coerceAtLeast(cornerR + 2f))
                val strokePx = if (active) 2.dp.toPx() else 1.5.dp.toPx()
                val gapPx = gapBelow.toPx()

                // Upper vertical trunk segment (connects from parent / previous sibling down to curve)
                drawLine(
                    color = strokeColor,
                    start = Offset(trunkX, 0f),
                    end = Offset(trunkX, (anchorY - cornerR).coerceAtLeast(0f)),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )

                // Lower vertical trunk segment continuing to next sibling (including spacing gap)
                if (!isLast) {
                    drawLine(
                        color = defaultLine,
                        start = Offset(trunkX, (anchorY - cornerR).coerceAtLeast(0f)),
                        end = Offset(trunkX, size.height + gapPx),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Rounded elbow curve to child node
                val elbowPath = Path().apply {
                    moveTo(trunkX, (anchorY - cornerR).coerceAtLeast(0f))
                    quadraticTo(trunkX, anchorY, trunkX + cornerR, anchorY)
                    lineTo(railPx - 2.dp.toPx(), anchorY)
                }
                drawPath(
                    path = elbowPath,
                    color = strokeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Terminal node dot
                if (showNodeDot) {
                    val dotRadius = if (active) 3.4.dp.toPx() else 2.5.dp.toPx()
                    drawCircle(
                        color = resolvedDotColor,
                        radius = dotRadius,
                        center = Offset(railPx - 2.dp.toPx(), anchorY)
                    )
                }
            }
            .padding(start = railWidth)
    ) {
        content()
    }
}

/**
 * Level 0 expandable Root Category Card for the modern Settings tree hierarchy.
 * Displays an icon badge, title, concise subtitle, child count pill, active indicator dot,
 * and rotating chevron. Expanded children appear indented with crisp vertical trunk connectors.
 */
@Composable
fun TreeRootCategoryCard(
    title: String,
    subtitle: String? = null,
    countBadgeText: String? = null,
    hasActiveChild: Boolean = false,
    accentColor: Color = TealDark,
    accentContainerColor: Color = TealSoft,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    headerTestTag: String? = null,
    modifier: Modifier = Modifier,
    children: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(24.dp)

    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> accentColor.copy(alpha = 0.42f)
            hasActiveChild -> TealPrimary.copy(alpha = 0.35f)
            else -> SlateOutline.copy(alpha = 0.35f)
        },
        animationSpec = tween(200),
        label = "tree_root_border"
    )
    val headerBg by animateColorAsState(
        targetValue = if (expanded) accentContainerColor.copy(alpha = 0.42f) else Color.Transparent,
        animationSpec = tween(200),
        label = "tree_root_header_bg"
    )
    val elevation by animateDpAsState(
        targetValue = if (expanded) 2.dp else 0.dp,
        animationSpec = tween(200),
        label = "tree_root_elev"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "tree_root_chevron"
    )
    val iconTileColor by animateColorAsState(
        targetValue = if (expanded) accentContainerColor else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "tree_root_icon_bg"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = cardShape,
        shadowElevation = elevation,
        border = BorderStroke(if (expanded) 1.4.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .heightIn(min = 66.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggle()
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = iconTileColor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) accentColor else SlateMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (expanded) accentColor else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasActiveChild) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(TealPrimary)
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }
                }

                if (!countBadgeText.isNullOrBlank()) {
                    Surface(
                        color = if (expanded) TealContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = countBadgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (expanded) TealDark else SlateMuted,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    color = if (expanded) accentContainerColor else MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "$title সংকুচিত করুন" else "$title খুলুন",
                            tint = if (expanded) accentColor else SlateMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(230, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(190, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = accentColor.copy(alpha = 0.16f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f))
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = children
                    )
                }
            }
        }
    }
}

/**
 * Level 2 collapsible Sub-Branch Node designed to nest inside a Level 1 Settings card
 * so dense sections (e.g., School Info, Academic Year, Age Base Date, Account Info)
 * stay neatly folded until requested.
 */
@Composable
fun TreeSubBranchNode(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = TealDark,
    badgeContainerColor: Color = TealContainer,
    icon: ImageVector? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    isLast: Boolean = false,
    gapBelow: Dp = 6.dp,
    headerTestTag: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "tree_sub_chevron"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) TealPrimary.copy(alpha = 0.42f) else SlateOutline.copy(alpha = 0.42f),
        animationSpec = tween(180),
        label = "tree_sub_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (expanded) TealSoft.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "tree_sub_bg"
    )

    ModernTreeConnectorItem(
        isLast = isLast,
        active = expanded,
        railWidth = 16.dp,
        branchAnchorY = 26.dp,
        gapBelow = gapBelow,
        showNodeDot = true,
        modifier = modifier
    ) {
        Surface(
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggle()
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (icon != null) {
                        Surface(
                            color = if (expanded) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (expanded) TealDark else SlateMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (expanded) TealDark else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            color = badgeContainerColor,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "$title সংকুচিত করুন" else "$title খুলুন",
                        tint = if (expanded) TealDark else SlateMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(rotation)
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(170, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = TealPrimary.copy(alpha = 0.14f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = content
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact breadcrumb path pill shown when a branch in the Settings tree is expanded,
 * e.g. সেটিংস › সাধারণ › বিদ্যালয় ও শিক্ষাবর্ষ. Tapping jumps back up.
 */
@Composable
fun TreeBreadcrumbBar(
    segments: List<String>,
    onRootClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = segments.isNotEmpty(),
        enter = expandVertically(tween(180)) + fadeIn(tween(150)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
        modifier = modifier
    ) {
        Surface(
            color = TealSoft.copy(alpha = 0.58f),
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onRootClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "সেটিংস",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateMuted,
                    maxLines = 1
                )
                segments.forEachIndexed { idx, seg ->
                    val isLast = idx == segments.lastIndex
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = SlateMuted.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = seg,
                        fontSize = 11.sp,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLast) TealDark else SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (isLast) Modifier.weight(1f, fill = false) else Modifier
                    )
                }
            }
        }
    }
}

