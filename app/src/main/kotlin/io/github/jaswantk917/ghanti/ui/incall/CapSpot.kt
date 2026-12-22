package io.github.jaswantk917.ghanti.ui.incall

import android.graphics.Bitmap
import android.graphics.PointF
import android.media.FaceDetector
import kotlin.math.roundToInt

/** where a party cap goes on a photo, as shares of its width and height: [brim]'s middle at [x], [width] across */
data class CapSpot(val x: Float, val brim: Float, val width: Float)

/** a cap's place in a box, in its pixels: [top]-left corner and [width] (it's 1.15 times as tall) */
data class CapPlace(val left: Float, val top: Float, val width: Float)

/** where a face sits in a photo, as shares of its width and height, with halo [radius] as a share of width */
data class FaceSpot(val x: Float, val y: Float, val radius: Float)

/** a face's center and halo radius inside a square box, in pixels */
data class FacePlace(val x: Float, val y: Float, val radius: Float)

/** Finding a head on a photo with the phone's own face finder (no library, nothing leaves the phone). */
object CapSpots {
    /** the brim's middle is this many widths below the cap's top */
    private const val BRIM = 1.15f * 0.92f

    /**
     * Where the cap goes on a [w] by [h] photo drawn edge to edge (cropped to fill) in a [boxW] by [boxH] box. The
     * whole cap stays inside the box: smaller when the head is near the top, none when that would leave it under
     * half its size.
     */
    fun place(spot: CapSpot, w: Float, h: Float, boxW: Float, boxH: Float): CapPlace? {
        val s = maxOf(boxW / w, boxH / h)
        val wanted = spot.width * w * s
        val x = spot.x * w * s + (boxW - w * s) / 2
        val brim = spot.brim * h * s + (boxH - h * s) / 2
        val width = minOf(wanted, brim / BRIM)
        if (width < wanted / 2) return null
        return CapPlace(x - width / 2, brim - width * BRIM, width)
    }

    /** maps a detected face into a [side]x[side] square drawn with ContentScale.Crop */
    fun placeFace(spot: FaceSpot, w: Float, h: Float, side: Float): FacePlace {
        val s = maxOf(side / w, side / h)
        val x = (spot.x * w * s + (side - w * s) / 2f).coerceIn(side * 0.15f, side * 0.85f)
        val y = (spot.y * h * s + (side - h * s) / 2f).coerceIn(side * 0.15f, side * 0.78f)
        val radius = (spot.radius * w * s).coerceIn(side * 0.13f, side * 0.28f)
        return FacePlace(x, y, radius)
    }

    /** from a face's middle (between the eyes) and eye distance, in a [w] by [h] picture: the brim sits on the forehead */
    fun from(midX: Float, midY: Float, eyes: Float, w: Int, h: Int): CapSpot =
        CapSpot(x = midX / w, brim = ((midY - 1.3f * eyes) / h).coerceAtLeast(0.06f), width = 2.2f * eyes / w)

    /** face center (slightly below eyes) and halo radius from eye midpoint & distance */
    fun faceFrom(midX: Float, midY: Float, eyes: Float, w: Int, h: Int): FaceSpot =
        FaceSpot(x = (midX / w).coerceIn(0f, 1f), y = ((midY + 0.15f * eyes) / h).coerceIn(0f, 1f), radius = (1.35f * eyes / w).coerceIn(0.08f, 0.35f))

    /** the clearest face, the biggest if there are several; null when none is found sure enough */
    fun find(photo: Bitmap): CapSpot? = detect(photo)?.let { (mid, eyes, w, h) -> from(mid.x, mid.y, eyes, w, h) }

    /** the clearest face center and halo size in [photo], or null when none is found sure enough */
    fun findFace(photo: Bitmap): FaceSpot? = detect(photo)?.let { (mid, eyes, w, h) -> faceFrom(mid.x, mid.y, eyes, w, h) }

    private data class Detection(val mid: PointF, val eyes: Float, val w: Int, val h: Int)

    private fun detect(photo: Bitmap): Detection? = runCatching {
        val soft = if (photo.config == Bitmap.Config.HARDWARE) photo.copy(Bitmap.Config.ARGB_8888, false) else photo
        // the finder wants an even width and 565 pixels; small is plenty and quick
        val w = WIDTH
        val h = (soft.height * w / soft.width.toFloat()).roundToInt().coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(soft, w, h, true).copy(Bitmap.Config.RGB_565, false)
        val found = arrayOfNulls<FaceDetector.Face>(3)
        val count = FaceDetector(w, h, found.size).findFaces(small, found)
        val face = found.take(count).filterNotNull().filter { it.confidence() >= 0.4f }.maxByOrNull { it.eyesDistance() } ?: return null
        val mid = PointF().also(face::getMidPoint)
        Detection(mid, face.eyesDistance(), w, h)
    }.getOrNull()

    private const val WIDTH = 360
}
