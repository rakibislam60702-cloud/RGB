package com.example.keyboard

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt

/**
 * Layer A — Android Device Environment Measurement.
 *
 * Collects live IME window bounds, display density, font scale, orientation, and system
 * navigation / display-cutout insets directly from the active IME window context without
 * relying on hardcoded phone-model tables or deprecated InputMethodService height hints.
 */
data class ImeEnvironmentSnapshot(
    val windowWidthPx: Int,
    val windowHeightPx: Int,
    val maxWindowWidthPx: Int,
    val maxWindowHeightPx: Int,
    val density: Float,
    val fontScale: Float,
    val smallestScreenWidthDp: Int,
    val isLandscape: Boolean,
    val navBarLeftPx: Int,
    val navBarTopPx: Int,
    val navBarRightPx: Int,
    val navBarBottomPx: Int,
    val cutoutLeftPx: Int,
    val cutoutRightPx: Int,
    val cutoutBottomPx: Int
) {
    val safeDensity: Float
        get() = density.coerceAtLeast(0.75f)

    val windowWidthDp: Float
        get() = windowWidthPx / safeDensity

    val windowHeightDp: Float
        get() = windowHeightPx / safeDensity

    val maxWindowWidthDp: Float
        get() = maxWindowWidthPx / safeDensity

    val maxWindowHeightDp: Float
        get() = maxWindowHeightPx / safeDensity

    val effectiveLeftInsetPx: Int
        get() = maxOf(navBarLeftPx, cutoutLeftPx).coerceAtLeast(0)

    val effectiveRightInsetPx: Int
        get() = maxOf(navBarRightPx, cutoutRightPx).coerceAtLeast(0)

    val effectiveBottomInsetPx: Int
        get() = maxOf(navBarBottomPx, cutoutBottomPx).coerceAtLeast(0)

    val effectiveBottomInsetDp: Float
        get() = effectiveBottomInsetPx / safeDensity

    val availableWidthDp: Float
        get() = ((windowWidthPx - effectiveLeftInsetPx - effectiveRightInsetPx) / safeDensity)
            .coerceAtLeast(260f)

    val availableHeightDp: Float
        get() = ((windowHeightPx - effectiveBottomInsetPx) / safeDensity)
            .coerceAtLeast(220f)

    val isGestureNavigation: Boolean
        get() = effectiveBottomInsetDp in 1f..28f

    val isThreeButtonOrClassicNavigation: Boolean
        get() = effectiveBottomInsetDp > 28f

    val isInMultiWindowOrConstrained: Boolean
        get() = (maxWindowHeightDp > 0f && windowHeightDp < maxWindowHeightDp * 0.85f) ||
            (maxWindowWidthDp > 0f && windowWidthDp < maxWindowWidthDp * 0.85f)

    val isTabletClass: Boolean
        get() = smallestScreenWidthDp >= 600 || minOf(availableWidthDp, availableHeightDp) >= 600f

    /**
     * Stable measurement signature used to deduplicate layout updates and prevent
     * redundant View.requestLayout() / layout-invalidation cycles.
     */
    val measurementKey: Int
        get() {
            var result = windowWidthPx
            result = 31 * result + windowHeightPx
            result = 31 * result + maxWindowWidthPx
            result = 31 * result + maxWindowHeightPx
            result = 31 * result + (safeDensity * 100f).roundToInt()
            result = 31 * result + (fontScale * 100f).roundToInt()
            result = 31 * result + smallestScreenWidthDp
            result = 31 * result + if (isLandscape) 1 else 0
            result = 31 * result + effectiveLeftInsetPx
            result = 31 * result + effectiveRightInsetPx
            result = 31 * result + effectiveBottomInsetPx
            return result
        }
}

object ImeEnvironmentMeasurement {

    fun collect(
        context: Context,
        imeContainerView: View? = null,
        rootView: View? = null,
        latestWindowInsets: WindowInsetsCompat? = null
    ): ImeEnvironmentSnapshot {
        val resources = context.resources
        val dm = resources.displayMetrics
        val config = resources.configuration
        val density = dm.density.coerceAtLeast(0.75f)
        val fontScale = config.fontScale.coerceIn(0.85f, 1.6f)
        val smallestWidthDp = config.smallestScreenWidthDp
            .takeIf { it > 0 && it != Configuration.SMALLEST_SCREEN_WIDTH_DP_UNDEFINED }
            ?: (minOf(dm.widthPixels, dm.heightPixels) / density).roundToInt()

        val wm = runCatching {
            context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        }.getOrNull()

        var winWidthPx = dm.widthPixels.coerceAtLeast(1)
        var winHeightPx = dm.heightPixels.coerceAtLeast(1)
        var maxWinWidthPx = winWidthPx
        var maxWinHeightPx = winHeightPx

        var navLeft = 0
        var navTop = 0
        var navRight = 0
        var navBottom = 0
        var cutLeft = 0
        var cutRight = 0
        var cutBottom = 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            runCatching {
                val current = wm.currentWindowMetrics
                val maximum = wm.maximumWindowMetrics
                if (current.bounds.width() > 0 && current.bounds.height() > 0) {
                    winWidthPx = current.bounds.width()
                    winHeightPx = current.bounds.height()
                }
                if (maximum.bounds.width() > 0 && maximum.bounds.height() > 0) {
                    maxWinWidthPx = maximum.bounds.width()
                    maxWinHeightPx = maximum.bounds.height()
                }
                val wmInsets = current.windowInsets
                val nav = wmInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.navigationBars())
                val cut = wmInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.displayCutout())
                navLeft = nav.left
                navTop = nav.top
                navRight = nav.right
                navBottom = nav.bottom
                cutLeft = cut.left
                cutRight = cut.right
                cutBottom = cut.bottom
            }
        } else if (wm != null) {
            @Suppress("DEPRECATION")
            runCatching {
                val realDm = android.util.DisplayMetrics()
                wm.defaultDisplay?.getRealMetrics(realDm)
                if (realDm.widthPixels > 0 && realDm.heightPixels > 0) {
                    maxWinWidthPx = realDm.widthPixels
                    maxWinHeightPx = realDm.heightPixels
                }
            }
        }

        // If the IME window itself is constrained horizontally (split-screen / floating IME),
        // prefer the real measured IME container/root width over the full display width.
        val measuredViewWidth = listOfNotNull(imeContainerView, rootView)
            .firstOrNull { it.width > 0 }
            ?.width ?: 0
        if (measuredViewWidth > 0) {
            winWidthPx = measuredViewWidth
        }

        // Prefer live ViewCompat WindowInsetsCompat when attached to the IME window view tree
        val resolvedCompatInsets = latestWindowInsets
            ?: imeContainerView?.let { ViewCompat.getRootWindowInsets(it) }
            ?: rootView?.let { ViewCompat.getRootWindowInsets(it) }

        if (resolvedCompatInsets != null) {
            val nav = resolvedCompatInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val cut = resolvedCompatInsets.getInsets(WindowInsetsCompat.Type.displayCutout())
            navLeft = nav.left
            navTop = nav.top
            navRight = nav.right
            navBottom = nav.bottom
            cutLeft = cut.left
            cutRight = cut.right
            cutBottom = cut.bottom
        }

        val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            (winWidthPx > winHeightPx * 1.05f)

        return ImeEnvironmentSnapshot(
            windowWidthPx = winWidthPx,
            windowHeightPx = winHeightPx,
            maxWindowWidthPx = maxWinWidthPx.coerceAtLeast(winWidthPx),
            maxWindowHeightPx = maxWinHeightPx.coerceAtLeast(winHeightPx),
            density = density,
            fontScale = fontScale,
            smallestScreenWidthDp = smallestWidthDp,
            isLandscape = isLandscape,
            navBarLeftPx = navLeft,
            navBarTopPx = navTop,
            navBarRightPx = navRight,
            navBarBottomPx = navBottom,
            cutoutLeftPx = cutLeft,
            cutoutRightPx = cutRight,
            cutoutBottomPx = cutBottom
        )
    }

    /**
     * Pure snapshot factory used by unit tests and Compose layout previews (`BoxWithConstraints`).
     */
    fun fromDimensions(
        windowWidthDp: Float,
        windowHeightDp: Float,
        density: Float = 2.625f,
        fontScale: Float = 1.0f,
        navBarBottomDp: Float = 0f,
        navBarLeftDp: Float = 0f,
        navBarRightDp: Float = 0f,
        cutoutBottomDp: Float = 0f,
        maxWindowWidthDp: Float = windowWidthDp,
        maxWindowHeightDp: Float = windowHeightDp,
        smallestScreenWidthDp: Int? = null
    ): ImeEnvironmentSnapshot {
        val safeDensity = density.coerceAtLeast(0.75f)
        val wPx = (windowWidthDp.coerceAtLeast(240f) * safeDensity).roundToInt()
        val hPx = (windowHeightDp.coerceAtLeast(220f) * safeDensity).roundToInt()
        val maxWPx = (maxWindowWidthDp.coerceAtLeast(windowWidthDp) * safeDensity).roundToInt()
        val maxHPx = (maxWindowHeightDp.coerceAtLeast(windowHeightDp) * safeDensity).roundToInt()
        val minDimDp = minOf(windowWidthDp, windowHeightDp).roundToInt()
        return ImeEnvironmentSnapshot(
            windowWidthPx = wPx,
            windowHeightPx = hPx,
            maxWindowWidthPx = maxWPx,
            maxWindowHeightPx = maxHPx,
            density = safeDensity,
            fontScale = fontScale.coerceIn(0.85f, 1.6f),
            smallestScreenWidthDp = smallestScreenWidthDp ?: minDimDp,
            isLandscape = windowWidthDp > windowHeightDp * 1.05f,
            navBarLeftPx = (navBarLeftDp.coerceAtLeast(0f) * safeDensity).roundToInt(),
            navBarTopPx = 0,
            navBarRightPx = (navBarRightDp.coerceAtLeast(0f) * safeDensity).roundToInt(),
            navBarBottomPx = (navBarBottomDp.coerceAtLeast(0f) * safeDensity).roundToInt(),
            cutoutLeftPx = 0,
            cutoutRightPx = 0,
            cutoutBottomPx = (cutoutBottomDp.coerceAtLeast(0f) * safeDensity).roundToInt()
        )
    }
}
