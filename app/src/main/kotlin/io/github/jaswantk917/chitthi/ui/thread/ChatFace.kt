package io.github.jaswantk917.chitthi.ui.thread

import androidx.compose.animation.core.Animatable
import io.github.jaswantk917.ghanti.ui.util.landing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.ui.components.Avatar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * The picture of the chat you tapped, travelling from its row in the inbox up into the chat's top bar while the
 * page slides in: one picture moving, not one left behind and another arriving. Only the picture; the name and the
 * rest come with the page.
 */
object ChatFace {
    /** the chat whose picture is on its way */
    var key by mutableStateOf<String?>(null)
        private set
    /** where it set off from, on screen */
    var from: Rect = Rect.Zero
        private set

    fun start(key: String, from: Rect) {
        this.from = from
        this.key = key
    }

    fun landed() {
        key = null
    }
}

/** where the chat's top bar keeps its picture, measured against the chat page itself, so the page's slide doesn't count */
class FaceLanding {
    var page: LayoutCoordinates? = null
    var rest by mutableStateOf<Rect?>(null)

    fun measure(face: LayoutCoordinates) {
        val p = page ?: return
        if (!p.isAttached || !face.isAttached) return
        rest = p.localBoundingBoxOf(face, clipBounds = false)
    }
}

/** the travelling picture, drawn over the chat page so nothing on the page clips it */
@Composable
internal fun FlyingFace(sender: SenderInfo, landing: FaceLanding) {
    if (ChatFace.key != sender.key) return
    val motion = MaterialTheme.motionScheme
    val travel = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { landing.rest }.filterNotNull().first()
        travel.animateTo(1f, motion.slowSpatialSpec<Float>().landing())
        ChatFace.landed()
    }
    // the page slides in; the picture keeps to its own path on screen
    var page by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { page = it.positionInRoot() }) {
        Avatar(
            sender, size = 52.dp,
            modifier = Modifier.graphicsLayer {
                val from = ChatFace.from
                val rest = landing.rest ?: from
                val t = travel.value
                val scale = lerp(1f, if (from.width > 0f) rest.width / from.width else 1f, t)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
                translationX = lerp(from.left, rest.left, t) - page.x
                translationY = lerp(from.top, rest.top, t) - page.y
            },
        )
    }
}
