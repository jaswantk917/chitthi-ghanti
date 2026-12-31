package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.ghanti.ui.util.pressScale

/** Pure visibility rule for [GhantiDock]: hidden while IME is open or scrolled down away from top. */
internal fun shouldShowGhantiDock(
    scrollOpen: Boolean,
    atTop: Boolean,
    imeVisible: Boolean,
): Boolean = !imeVisible && (scrollOpen || atTop)

internal enum class GhantiTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Recents("Recents", Icons.Rounded.History, Icons.Rounded.History),
    Contacts("Contacts", Icons.Rounded.People, Icons.Outlined.People),
}

private val DOCK_REVEAL_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 460f)

/**
 * Floating bottom navigation pill paired inline with a detached Keypad FAB, following Samay's
 * M3 Expressive floating-toolbar dock grammar.
 *
 * With only two fixed destinations (`Recents` and `Contacts`), both labels remain visible inside
 * the pill for instant scanning without icon-guessing, while `HorizontalPager` swipe stays active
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
    val dockHeight = if (compact) GHANTI_DOCK_HEIGHT_COMPACT else GHANTI_DOCK_HEIGHT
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
                val hideTravel = (dockHeight + clearance + navBottom + 24.dp).toPx()
                translationY = hideTravel * (1f - r)
                alpha = r
                val scale = 0.94f + 0.06f * r
                scaleX = scale
                scaleY = scale
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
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
            contentPadding = PaddingValues(horizontal = 6.dp),
            expandedShadowElevation = 6.dp,
            collapsedShadowElevation = 6.dp,
            modifier = Modifier
                .weight(1f, fill = false)
                .selectableGroup()
                .height(dockHeight),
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
                .size(dockHeight)
                .pressScale(fabPress, 0.94f),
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

    Row(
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
            )
            .defaultMinSize(minWidth = ITEM_MIN_WIDTH)
            .padding(horizontal = if (compact) 12.dp else 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp),
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = null,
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
        )
    }
}

internal val GHANTI_DOCK_HEIGHT = 68.dp
internal val GHANTI_DOCK_HEIGHT_COMPACT = 58.dp
internal val GHANTI_DOCK_CLEARANCE = 20.dp
internal val GHANTI_DOCK_CLEARANCE_COMPACT = 8.dp
private val ITEM_HEIGHT = 54.dp
private val ITEM_HEIGHT_COMPACT = 46.dp
private val ITEM_MIN_WIDTH = 48.dp
private val ICON_SIZE = 22.dp
private val FAB_CORNER = 24.dp
private val FAB_CORNER_COMPACT = 20.dp
private val FAB_GAP = 8.dp
