package io.github.jaswantk917.ghanti.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.jaswantk917.ghanti.ui.incall.CallArt
import io.github.jaswantk917.ghanti.ui.incall.Picks
import io.github.jaswantk917.ghanti.ui.incall.Portrait
import coil.compose.AsyncImage
import kotlin.math.abs

private val avatarShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny,
    MaterialShapes.Cookie6Sided, MaterialShapes.Flower, MaterialShapes.Pentagon,
    MaterialShapes.Gem, MaterialShapes.SoftBurst, MaterialShapes.Cookie7Sided,
)

enum class AvatarHint { None, Delivery, Ride }

/** the contacts (by id) whose birthday is today, for the cap on their picture in lists */
val LocalBirthdays = compositionLocalOf { emptySet<Long>() }

/**
 * A contact's photo, the picture picked for them on their card ([picture], a key), or an initial on a
 * playful shape; a stranger with a delivery guess shows a rider instead.
 */
@Composable
fun Avatar(name: String?, photo: Uri?, seed: String, modifier: Modifier = Modifier, size: Dp = 48.dp, hint: AvatarHint = AvatarHint.None, picture: String? = null, birthday: Boolean = false) {
    if (!birthday) return Face(name, photo, seed, modifier, size, hint, picture)
    // on their birthday a party cap sits on the circle's top-left, tilted; outside the face, so a caller's clip to
    // the circle doesn't cut it off
    Box {
        Face(name, photo, seed, modifier, size, hint, picture)
        // worn on the head's top-left rather than floating above it: lists keep only a few dp above a picture
        BirthdayCap(Modifier.align(Alignment.TopStart).offset(x = -size * 0.05f, y = -size * 0.22f), size = size * 0.46f)
    }
}

@Composable
private fun Face(name: String?, photo: Uri?, seed: String, modifier: Modifier, size: Dp, hint: AvatarHint, picture: String?) {
    var failed by remember(photo) { mutableStateOf(false) }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        // a photo you framed for them is only ever picked over no photo or a small one, so it wins
        if (photo != null && !failed && !Picks.isPhoto(picture)) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            Picked(picture, name, seed, size) ?: Monogram(name, seed, size, hint)
        }
    }
}

/** the picked picture: a portrait fills the circle, a symbol takes the initial's place; null when none is picked */
@Composable
fun Picked(picture: String?, name: String?, seed: String, size: Dp): Unit? =
    if (Picks.isPhoto(picture)) {
        val context = LocalContext.current
        val file = remember(picture) { Picks.photoUri(context, picture) }
        if (file == null) null else AsyncImage(model = file, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
    } else when (val art = Picks.art(picture, name.orEmpty())) {
        is CallArt.Portrait -> Portrait(art.index, Modifier.fillMaxSize().clip(CircleShape))
        is CallArt.Symbol -> Monogram(name, seed, size, AvatarHint.None, art.icon)
        else -> null
    }

@Composable
private fun Monogram(name: String?, seed: String, size: Dp, hint: AvatarHint, symbol: ImageVector? = null) {
    val hash = abs(seed.hashCode())
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (hint) {
        AvatarHint.None -> listOf(
            scheme.primaryContainer to scheme.onPrimaryContainer,
            scheme.secondaryContainer to scheme.onSecondaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
            scheme.surfaceContainerHighest to scheme.onSurfaceVariant,
        )[hash % 4]
        else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    }
    Box(
        Modifier.fillMaxSize().clip(avatarShapes[hash % avatarShapes.size].toShape()).background(container),
        contentAlignment = Alignment.Center,
    ) {
        val initial = name?.firstOrNull { it.isLetter() }
        when {
            symbol != null -> Icon(symbol, null, tint = content, modifier = Modifier.size(size * 0.5f))
            hint == AvatarHint.Delivery -> Icon(Icons.Rounded.DeliveryDining, null, tint = content, modifier = Modifier.size(size * 0.55f))
            hint == AvatarHint.Ride -> Icon(Icons.Rounded.LocalTaxi, null, tint = content, modifier = Modifier.size(size * 0.5f))
            initial == null -> Icon(Icons.Rounded.Person, null, tint = content, modifier = Modifier.size(size * 0.5f))
            else -> Text(
                initial.uppercase(),
                color = content,
                style = MaterialTheme.typography.titleLargeEmphasized,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.42f).sp,
            )
        }
    }
}
