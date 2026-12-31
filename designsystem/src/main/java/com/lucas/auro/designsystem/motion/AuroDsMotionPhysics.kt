package com.lucas.auro.designsystem.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import kotlin.math.abs

/**
 * Apple WWDC *Designing Fluid Interfaces* rubber-band resistance function.
 * Applies progressive resistance past a boundary so edges feel physical instead of rigid.
 */
fun auroRubberBand(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
    val safeDim = dimension.coerceAtLeast(1f)
    return (overshoot * safeDim * constant) / (safeDim + constant * abs(overshoot))
}

/**
 * Apple WWDC *Designing Fluid Interfaces* exponential momentum projection.
 * Projects where a flicked surface would naturally rest so snap decisions honor gesture velocity.
 */
fun auroProjectMomentum(initialVelocityPxPerSec: Float, decelerationRate: Float = 0.998f): Float {
    return (initialVelocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)
}

/**
 * Unified directional navigation transitions (A6: A):
 * - Forward push slides in laterally with subtle receding depth on the outgoing screen (zero bounce).
 * - Back pop reverses along the exact same spatial axis.
 * - Full-screen modal surfaces (e.g. Lyrics) rise vertically and exit back down the same edge.
 */
object AuroDsNavTransitions {
    fun pushTransform(reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(140)) togetherWith fadeOut(tween(120))
        }
        return (slideInHorizontally(spring(dampingRatio = 1.0f, stiffness = 380f)) { it } togetherWith
            (slideOutHorizontally(tween(180)) { -it / 5 } + fadeOut(tween(150))))
            .apply { targetContentZIndex = 1f }
    }

    fun popTransform(reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(140)) togetherWith fadeOut(tween(120))
        }
        return ((slideInHorizontally(spring(dampingRatio = 1.0f, stiffness = 380f)) { -it / 5 } + fadeIn(tween(180))) togetherWith
            slideOutHorizontally(tween(170)) { it })
            .apply { targetContentZIndex = -1f }
    }

    fun modalRiseEnter(reduceMotion: Boolean): EnterTransition {
        return if (reduceMotion) {
            fadeIn(tween(150))
        } else {
            slideInVertically(spring(dampingRatio = 1.0f, stiffness = 360f)) { it } + fadeIn(tween(180))
        }
    }

    fun modalRiseExit(reduceMotion: Boolean): ExitTransition {
        return if (reduceMotion) {
            fadeOut(tween(130))
        } else {
            slideOutVertically(tween(160)) { it } + fadeOut(tween(140))
        }
    }
}
