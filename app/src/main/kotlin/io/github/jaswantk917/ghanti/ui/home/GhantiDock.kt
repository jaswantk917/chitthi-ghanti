package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.github.jaswantk917.ghanti.ui.util.pressScale
import kotlin.math.roundToInt

/** Pure visibility rule for [GhantiDock]: hidden while IME is open or scrolled down away from top. */
internal fun shouldShowGhantiDock(
    scrollOpen: Boolean,
    atTop: Boolean,
    imeVisible: Boolean,
): Boolean = !imeVisible && (scrollOpen || atTop)

/**
 * In Ghanti's 2-tab dock, only the *unselected* destination shows its text label — acting as an
 * explicit switch cue ("Contacts" while reading Recents, "Recents" while browsing Contacts) while
 * the active destination settles into a crisp circular icon chip.
 */
internal fun shouldShowGhantiTabLabel(selected: Boolean): Boolean = !selected

internal enum class GhantiTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Recents("Recents", Icons.Rounded.History, Icons.Rounded.History),
    Contacts("Contacts", Icons.Rounded.People, Icons.Outlined.People),
}

private val DOCK_SPRING = spring<Float>(dampingRatio = 0.84f, stiffness = 420f)
private val DOCK_REVEAL_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 460f)

/**
 * Floating bottom navigation pill paired inline with a detached Keypad FAB.
 *
 * The pill is slimmed to `60 dp` (`48 dp` concentric active circle with `6 dp` uniform margin) so
 * it feels refined rather than chunky while staying visually balanced beside the `68 dp` Keypad
 * FAB. Only the unselected tab expands its text label in lockstep on [DOCK_SPRING], keeping total
 * width compact and rock-steady when switching tabs, while `HorizontalPager` swipe stays active
 * even when the entire dock + Keypad row glides away on downward scroll.
 */
@Composable
internal fun GhantiDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onKeypad: () -> Unit,
    visible: Boolean,
    compact: Boolean = false,
    navBottom: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillHeight = if (compact) PILL_HEIGHT_COMPACT else PILL_HEIGHT
    val fabSize = if (compact) GHANTI_DOCK_HEIGHT_COMPACT else GHANTI_DOCK_HEIGHT
    val itemHeight = if (compact) ITEM_HEIGHT_COMPACT else ITEM_HEIGHT
    val clearance = if (compact) GHANTI_DOCK_CLEARANCE_COMPACT else GHANTI_DOCK_CLEARANCE
    val fabCorner = if (compact) FAB_CORNER_COMPACT else FAB_CORNER

    val reveal by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = DOCK_REVEAL_SPRING,
        label = "ghantiDockReveal",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 12.dp)
            .graphicsLayer {
                val r = reveal.coerceIn(0f, 1f)
                val hideTravel = (fabSize + clearance + navBottom + 24.dp).toPx()
                translationY = hideTravel * (1f - r)
                alpha = r
                val scale = 0.94f + 0.06f * r
                scaleX = scale
                scaleY = scale
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val isAmoled = MaterialTheme.colorScheme.surface == Color.Black
        val rimColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isAmoled) 0.45f else 0.28f)
        // `weight(1f, fill = false)` ensures the unweighted Keypad FAB is always measured first at
        // its full square size (never squished on narrow phones or large font scales) while keeping
        // natural wrap-content centering when space permits.
        HorizontalFloatingToolbar(
            expanded = true,
            colors = if (dark) {
                FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    toolbarContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FloatingToolbarDefaults.vibrantFloatingToolbarColors()
            },
            contentPadding = PaddingValues(horizontal = if (compact) 5.dp else 6.dp),
            expandedShadowElevation = 6.dp,
            collapsedShadowElevation = 6.dp,
            modifier = Modifier
                .weight(1f, fill = false)
                .selectableGroup()
                .height(pillHeight)
                .then(if (dark) Modifier.border(1.dp, rimColor, RoundedCornerShape(percent = 50)) else Modifier),
        ) {
            GhantiTab.entries.forEachIndexed { index, tab ->
                GhantiDockItem(
                    tab = tab,
                    selected = index == selectedIndex,
                    dark = dark,
                    itemHeight = itemHeight,
                    compact = compact,
                    onClick = { if (visible) onSelect(index) },
                )
            }
        }
        Spacer(Modifier.width(FAB_GAP))
        val fabPress = remember { MutableInteractionSource() }
        FloatingActionButton(
            onClick = { if (visible) onKeypad() },
            interactionSource = fabPress,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = RoundedCornerShape(fabCorner),
            modifier = Modifier
                .size(fabSize)
                .pressScale(fabPress, 0.94f)
                .then(if (isAmoled) Modifier.border(1.dp, rimColor, RoundedCornerShape(fabCorner)) else Modifier),
        ) {
            Icon(
                imageVector = Icons.Rounded.Dialpad,
                contentDescription = "Keypad",
                modifier = Modifier.size(if (compact) 24.dp else 26.dp),
            )
        }
    }
}

@Composable
private fun GhantiDockItem(
    tab: GhantiTab,
    selected: Boolean,
    dark: Boolean,
    itemHeight: Dp,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val showLabel = shouldShowGhantiTabLabel(selected)
    val expand by animateFloatAsState(
        targetValue = if (showLabel) 1f else 0f,
        animationSpec = DOCK_SPRING,
        label = "ghantiDockExpand",
    )
    val container by animateColorAsState(
        targetValue = when {
            !selected -> Color.Transparent
            dark -> scheme.primary
            else -> scheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ghantiDockContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            !selected -> LocalContentColor.current
            dark -> scheme.onPrimary
            else -> scheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ghantiDockContent",
    )

    Layout(
        modifier = Modifier
            .height(itemHeight)
            .pressScale(press, 0.94f)
            .clip(RoundedCornerShape(percent = 50))
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = press,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            ),
        content = {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                // When the label is hidden on the active chip, the icon carries the accessible name.
                contentDescription = if (showLabel) null else tab.label,
                tint = content,
                modifier = Modifier.size(if (compact) 20.dp else ICON_SIZE),
            )
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    alpha = ((expand - 0.14f) / 0.86f).coerceIn(0f, 1f)
                },
            )
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val iconPlaceable = measurables[0].measure(loose)
        val labelPlaceable = measurables[1].measure(loose)

        val e = expand.coerceIn(0f, 1f)
        val padHPx = lerp(if (compact) 11.dp else 12.dp, if (compact) 12.dp else 14.dp, e).toPx()
        val gapPx = (if (compact) 5.dp else 6.dp).toPx() * e
        val labelW = labelPlaceable.width * e
        val innerW = iconPlaceable.width + gapPx + labelW
        val minW = itemHeight.roundToPx()
        val rawW = maxOf(minW, (innerW + padHPx * 2f).roundToInt())
        val width = rawW.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = constraints.maxHeight

        layout(width, height) {
            val contentW = innerW.roundToInt().coerceAtMost(width)
            val startX = ((width - contentW) / 2f).roundToInt().coerceAtLeast(0)
            iconPlaceable.placeRelative(
                x = startX,
                y = (height - iconPlaceable.height) / 2,
            )
            if (e > 0.01f) {
                labelPlaceable.placeRelative(
                    x = startX + iconPlaceable.width + gapPx.roundToInt(),
                    y = (height - labelPlaceable.height) / 2,
                )
            }
        }
    }
}

/** Overall bottom dock row height (driven by the detached Keypad FAB). */
internal val GHANTI_DOCK_HEIGHT = 68.dp
internal val GHANTI_DOCK_HEIGHT_COMPACT = 58.dp
internal val GHANTI_DOCK_CLEARANCE = 20.dp
internal val GHANTI_DOCK_CLEARANCE_COMPACT = 8.dp
private val PILL_HEIGHT = 60.dp
private val PILL_HEIGHT_COMPACT = 52.dp
private val ITEM_HEIGHT = 48.dp
private val ITEM_HEIGHT_COMPACT = 42.dp
private val ICON_SIZE = 22.dp
private val FAB_CORNER = 24.dp
private val FAB_CORNER_COMPACT = 20.dp
private val FAB_GAP = 10.dp
