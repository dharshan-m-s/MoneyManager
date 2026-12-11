package com.moneymanager.app.ui.components

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Apple's continuous corner, drawn as a squircle rather than the circular arc of a
 * [androidx.compose.foundation.shape.RoundedCornerShape].
 *
 * A circular corner changes curvature abruptly where it meets a straight edge, and that step is
 * the hard "shoulder" a rounded rectangle shows beside an Apple surface. Here the curvature eases
 * in through a cubic on each side of a shortened arc, so every corner blends into its two edges.
 *
 * This is an independent implementation of the same public corner-smoothing geometry used by
 * Figma and iOS; no third-party source is copied. It is a [CornerBasedShape] so the glass
 * backdrop's blur, lens and highlight shaders can read its radii exactly like a rounded rectangle.
 *
 * [smoothing] is the share of each corner's quarter turn handed to the easing ramps. The default
 * matches the measured Apple value and the rest of the app's floating surfaces.
 */
class MmSquircleShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = MmSquircleSmoothing
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(radius: Dp, smoothing: Float = MmSquircleSmoothing) : this(
        CornerSize(radius),
        CornerSize(radius),
        CornerSize(radius),
        CornerSize(radius),
        smoothing
    )

    constructor(percent: Int, smoothing: Float = MmSquircleSmoothing) : this(
        CornerSize(percent),
        CornerSize(percent),
        CornerSize(percent),
        CornerSize(percent),
        smoothing
    )

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize
    ): CornerBasedShape = MmSquircleShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) {
            return Outline.Rectangle(size.toRect())
        }
        val ltr = layoutDirection == LayoutDirection.Ltr
        val limit = size.minDimension / 2f
        val tl = (if (ltr) topStart else topEnd).coerceAtMost(limit)
        val tr = (if (ltr) topEnd else topStart).coerceAtMost(limit)
        val br = (if (ltr) bottomEnd else bottomStart).coerceAtMost(limit)
        val bl = (if (ltr) bottomStart else bottomEnd).coerceAtMost(limit)
        val w = size.width
        val h = size.height
        val s = smoothing.coerceIn(0f, 1f)

        val path = Path()
        // One continuous loop, clockwise from the top edge. Each corner is drawn from the edge
        // arriving at it to the edge leaving it.
        path.moveTo(tl * (1f + rampShare(s, tl, tr, w)), 0f)
        path.corner(
            corner = Offset(w, 0f),
            radius = tr,
            inward = Offset(1f, 0f),
            outward = Offset(0f, 1f),
            smoothingIn = rampShare(s, tr, tl, w),
            smoothingOut = rampShare(s, tr, br, h)
        )
        path.corner(
            corner = Offset(w, h),
            radius = br,
            inward = Offset(0f, 1f),
            outward = Offset(-1f, 0f),
            smoothingIn = rampShare(s, br, tr, h),
            smoothingOut = rampShare(s, br, bl, w)
        )
        path.corner(
            corner = Offset(0f, h),
            radius = bl,
            inward = Offset(-1f, 0f),
            outward = Offset(0f, -1f),
            smoothingIn = rampShare(s, bl, br, w),
            smoothingOut = rampShare(s, bl, tl, h)
        )
        path.corner(
            corner = Offset.Zero,
            radius = tl,
            inward = Offset(0f, -1f),
            outward = Offset(1f, 0f),
            smoothingIn = rampShare(s, tl, bl, h),
            smoothingOut = rampShare(s, tl, tr, w)
        )
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmSquircleShape) return false
        return topStart == other.topStart && topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd && bottomStart == other.bottomStart &&
            smoothing == other.smoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }

    override fun toString(): String =
        "MmSquircleShape(topStart=$topStart, topEnd=$topEnd, bottomEnd=$bottomEnd, " +
            "bottomStart=$bottomStart, smoothing=$smoothing)"
}

/** Shorthand for a uniform continuous-corner rectangle. */
fun mmSquircle(radius: Dp, smoothing: Float = MmSquircleSmoothing): MmSquircleShape =
    MmSquircleShape(radius, smoothing)

/**
 * The same corners as this shape, eased continuously. Capsules already read as continuous, so
 * they are returned untouched to avoid spending path work on every curved edge.
 */
fun CornerBasedShape.continuousCorners(
    smoothing: Float = MmSquircleSmoothing
): CornerBasedShape = when (this) {
    is MmSquircleShape -> this
    else -> MmSquircleShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)
}

/** Apple's measured corner smoothing, shared by every continuous surface in the app. */
const val MmSquircleSmoothing = 0.607f

/**
 * How much of [smoothing] a corner of [radius] can spend along an edge of [length] whose other end
 * has a corner of [otherRadius]. The straight run is split between the two arcs in proportion to
 * their radii so neither ramp reaches into the other.
 */
private fun rampShare(smoothing: Float, radius: Float, otherRadius: Float, length: Float): Float {
    if (radius <= 0f) return 0f
    val straight = (length - radius - otherRadius).coerceAtLeast(0f)
    val share = straight * radius / (radius + otherRadius)
    return smoothing.coerceAtMost(share / radius)
}

/**
 * One corner, from the end of the straight edge arriving at it to the start of the straight edge
 * leaving it. Each half is a cubic from the edge onto the arc: the edge point sits
 * `(1 + s) * radius` from the corner, the arc keeps the circular corner's centre, and yields
 * `45 * s` degrees to the easing cubic.
 */
private fun Path.corner(
    corner: Offset,
    radius: Float,
    inward: Offset,
    outward: Offset,
    smoothingIn: Float,
    smoothingOut: Float
) {
    if (radius <= 0f) {
        lineTo(corner.x, corner.y)
        return
    }
    val center = corner - inward * radius + outward * radius

    val inHalf = CornerHalf(radius, smoothingIn)
    fun alongIn(distance: Float, depth: Float = 0f) = corner - inward * distance + outward * depth
    lineTo(alongIn(inHalf.edge))
    val arcStart = alongIn(inHalf.arcAlong, inHalf.arcDepth)
    if (smoothingIn > 0f) {
        cubicTo(
            alongIn(inHalf.edge - inHalf.a),
            alongIn(inHalf.edge - inHalf.a - inHalf.b),
            arcStart
        )
    }

    val outHalf = CornerHalf(radius, smoothingOut)
    fun alongOut(distance: Float, depth: Float = 0f) = corner + outward * distance - inward * depth
    val arcEnd = alongOut(outHalf.arcAlong, outHalf.arcDepth)
    val startAngle = angleOf(arcStart - center)
    val sweep = 90f - 45f * smoothingIn - 45f * smoothingOut
    arcTo(
        rect = Rect(center, radius),
        startAngleDegrees = startAngle,
        sweepAngleDegrees = sweep,
        forceMoveTo = false
    )
    if (smoothingOut > 0f) {
        cubicTo(
            alongOut(outHalf.edge - outHalf.a - outHalf.b),
            alongOut(outHalf.edge - outHalf.a),
            alongOut(outHalf.edge)
        )
    } else {
        lineTo(arcEnd)
    }
}

/** The measurements of half a smoothed corner, along and in from its edge. */
private class CornerHalf(radius: Float, smoothing: Float) {
    private val turn = Math.toRadians(45.0 * smoothing)

    /** Where the curve leaves the straight edge, measured from the corner. */
    val edge = (1f + smoothing) * radius

    /** Where the easing cubic meets the arc. */
    val arcAlong = radius - radius * sin(turn).toFloat()
    val arcDepth = radius * (1f - cos(turn).toFloat())

    private val c = radius * (tan(turn / 2f) * cos(turn)).toFloat()
    val b = (edge - arcAlong - c) / 3f
    val a = 2f * b
}

private fun angleOf(v: Offset): Float =
    Math.toDegrees(atan2(v.y, v.x).toDouble()).toFloat()

private fun Path.lineTo(p: Offset) = lineTo(p.x, p.y)

private fun Path.cubicTo(p1: Offset, p2: Offset, p3: Offset) =
    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
