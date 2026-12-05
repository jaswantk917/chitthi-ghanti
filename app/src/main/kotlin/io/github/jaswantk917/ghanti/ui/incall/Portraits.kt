package io.github.jaswantk917.ghanti.ui.incall

import java.io.File
import android.net.Uri
import android.graphics.Bitmap
import android.content.Context
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Drawn portraits for someone with no photo, picked on their card: a lit wall, shoulders in a
 * shirt, a face and hair, like a photo at a glance (the stand-ins the call screen's tests used,
 * user 2026-12-04: "they can be options"). Kept in Tring only, never written to Contacts.
 */
object Portraits {
    enum class Hair { Short, Long, Bun, Curly, Elder, ElderBun }

    class Style(
        val hue: Float,
        val skin: Color,
        val hair: Color,
        val cut: Hair,
        val beard: Boolean = false,
        val glasses: Boolean = false,
        val bindi: Boolean = false,
    )

    private val wheat = Color(0xFFD9A77A)
    private val tan = Color(0xFFC48E62)
    private val brown = Color(0xFFA06C47)
    private val deep = Color(0xFF7A4E31)
    private val black = Color(0xFF241A16)
    private val darkBrown = Color(0xFF3A2619)
    private val grey = Color(0xFFC9C6C2)

    val all = listOf(
        Style(190f, tan, black, Hair.Short),
        Style(345f, tan, black, Hair.Long, bindi = true),
        Style(40f, wheat, darkBrown, Hair.Bun),
        Style(220f, brown, black, Hair.Short, beard = true),
        Style(140f, tan, grey, Hair.Elder, glasses = true),
        Style(280f, wheat, grey, Hair.ElderBun, glasses = true, bindi = true),
        Style(25f, deep, black, Hair.Curly),
        Style(160f, brown, darkBrown, Hair.Long),
    )

    /** the page's colours for a portrait: its wall's hue, as a photo's would be */
    fun seed(index: Int) = PhotoColors.Seed(all[index.coerceIn(all.indices)].hue, 40f)

    fun valid(index: Int?) = index != null && index in all.indices
}

@Composable
internal fun Portrait(index: Int, modifier: Modifier = Modifier) {
    val style = Portraits.all[index.coerceIn(Portraits.all.indices)]
    Canvas(modifier) { drawPortrait(style) }
}

/** drawn on a 720-unit square, scaled to fit; the face sits about 40% down, where a photo's does */
private fun DrawScope.drawPortrait(p: Portraits.Style) {
    val wallTop = Color.hsv(p.hue, 0.42f, 0.32f)
    val wallBottom = Color.hsv(p.hue, 0.30f, 0.86f)
    val shirt = Color.hsv((p.hue + 200f) % 360f, 0.30f, 0.50f)
    // cover the box like a cropped photo: the square is centred and scaled to the longer side
    val cover = maxOf(size.width, size.height) / 720f
    drawRect(Brush.verticalGradient(listOf(wallTop, wallBottom)))
    withTransform({
        translate((size.width - 720f * cover) / 2f, (size.height - 720f * cover) / 2f)
        scale(cover, cover, pivot = Offset.Zero)
    }) {
        fun oval(l: Float, t: Float, r: Float, b: Float, c: Color) = drawOval(c, Offset(l, t), Size(r - l, b - t))
        val neck = p.skin.copy(red = p.skin.red * 0.9f, green = p.skin.green * 0.88f, blue = p.skin.blue * 0.86f)
        // hair that falls behind the face goes first
        when (p.cut) {
            Portraits.Hair.Long -> drawRoundRect(p.hair, Offset(226f, 170f), Size(268f, 430f), CornerRadius(120f, 120f))
            Portraits.Hair.Bun -> drawCircle(p.hair, 66f, Offset(360f, 150f))
            Portraits.Hair.ElderBun -> drawCircle(p.hair, 58f, Offset(360f, 156f))
            else -> Unit
        }
        oval(90f, 520f, 630f, 900f, shirt)
        drawRect(neck, Offset(320f, 400f), Size(80f, 160f))
        oval(250f, 190f, 470f, 470f, p.skin)
        when (p.cut) {
            Portraits.Hair.Short, Portraits.Hair.Long, Portraits.Hair.Bun -> oval(236f, 150f, 484f, 300f, p.hair)
            Portraits.Hair.ElderBun -> oval(244f, 168f, 476f, 290f, p.hair)
            Portraits.Hair.Curly -> listOf(270f to 205f, 315f to 175f, 360f to 165f, 405f to 175f, 450f to 205f, 250f to 250f, 470f to 250f)
                .forEach { (x, y) -> drawCircle(p.hair, 46f, Offset(x, y)) }
            // thinning on top, white at the sides
            Portraits.Hair.Elder -> {
                oval(232f, 236f, 286f, 340f, p.hair)
                oval(434f, 236f, 488f, 340f, p.hair)
                oval(282f, 184f, 438f, 226f, p.hair.copy(alpha = 0.55f))
            }
        }
        if (p.beard) {
            oval(262f, 330f, 458f, 488f, p.hair)
            oval(318f, 352f, 402f, 384f, p.skin)
        }
        if (p.glasses) {
            val frame = Stroke(width = 9f)
            val rim = Color(0xFF2B2B2B)
            drawCircle(rim, 34f, Offset(318f, 322f), style = frame)
            drawCircle(rim, 34f, Offset(402f, 322f), style = frame)
            drawLine(rim, Offset(352f, 318f), Offset(368f, 318f), strokeWidth = 8f)
        }
        if (p.bindi) drawCircle(Color(0xFFC62828), 9f, Offset(360f, 270f))
    }
}

/**
 * What a contact with no photo (or only a small one) can show instead, picked on their card: their initial or own
 * photo (nothing saved), a drawn portrait, a symbol, or a photo from your own photos framed on the card. Saved as a
 * key: "portrait:3", "symbol:home", "photo:12-1733300000000.jpg" (a file in Tring's own storage, never Contacts).
 */
object Picks {
    private const val PHOTO = "photo:"

    fun isPhoto(key: String?) = key?.startsWith(PHOTO) == true

    /** a photo pick's file, while it's still there */
    fun photoFile(context: Context, key: String?): File? =
        key?.takeIf(::isPhoto)?.removePrefix(PHOTO)?.takeIf { '/' !in it }?.let { File(File(context.filesDir, "pictures"), it) }?.takeIf { it.isFile }

    fun photoUri(context: Context, key: String?): Uri? = photoFile(context, key)?.let(Uri::fromFile)

    /** keeps a framed square for [contactId] and returns its key */
    fun savePhoto(context: Context, contactId: Long, square: Bitmap): String {
        val dir = File(context.filesDir, "pictures").apply { mkdirs() }
        val name = "$contactId-${System.currentTimeMillis()}.jpg"
        File(dir, name).outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return PHOTO + name
    }

    fun deletePhoto(context: Context, key: String?) {
        photoFile(context, key)?.delete()
    }

    val symbols = listOf(
        "heart" to Icons.Rounded.Favorite,
        "home" to Icons.Rounded.Home,
        "work" to Icons.Rounded.Work,
        "star" to Icons.Rounded.Star,
    )

    val keys = Portraits.all.indices.map { "portrait:$it" } + symbols.map { "symbol:${it.first}" }

    /** the picture [key] stands for, in [name]'s colours where it has none of its own; null for their initial */
    fun art(key: String?, name: String): CallArt? = when {
        key == null -> null
        key.startsWith("portrait:") -> key.removePrefix("portrait:").toIntOrNull()?.takeIf { it in Portraits.all.indices }
            ?.let { CallArt.Portrait(it, Portraits.seed(it)) }
        key.startsWith("symbol:") -> symbols.firstOrNull { it.first == key.removePrefix("symbol:") }
            ?.let { CallArt.Symbol(it.second, ArtColors.forName(name)) }
        else -> null
    }
}
