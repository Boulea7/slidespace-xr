package io.github.boulea7.slidespace.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import io.github.boulea7.slidespace.tokens.SlideTokens

/**
 * SlideSpace original 24dp linear icon set (WP7/WP8, SPEC clean-room rule:
 * no third-party icon pack / emoji). Every glyph is hand-built from vector
 * paths with 1.8–2dp round strokes; callers tint through the PICO `Icon`
 * `tint` parameter (the intrinsic stroke colour is the deep brand ink and is
 * replaced by the tint at draw time).
 */
object SlideIcons {

    private val stroke = SolidColor(SlideTokens.Ink1)

    private fun builder(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    /** PDF document: folded corner + text lines. */
    val Pdf: ImageVector by lazy {
        builder("SlidePdf") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f)
                lineTo(14f, 3f)
                lineTo(19f, 8f)
                lineTo(19f, 21f)
                lineTo(6f, 21f)
                close()
                moveTo(14f, 3f)
                lineTo(14f, 8f)
                lineTo(19f, 8f)
                moveTo(9f, 12.5f)
                lineTo(15f, 12.5f)
                moveTo(9f, 16f)
                lineTo(15f, 16f)
                moveTo(9f, 19f)
                lineTo(12.5f, 19f)
            }
        }
    }

    /** Original sample deck: 16:9 slide board with a sparkle. */
    val Sample: ImageVector by lazy {
        builder("SlideSample") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6.5f)
                lineTo(21f, 6.5f)
                lineTo(21f, 17.5f)
                lineTo(3f, 17.5f)
                close()
                moveTo(9f, 21f)
                lineTo(15f, 21f)
                moveTo(12f, 17.5f)
                lineTo(12f, 21f)
            }
            path(fill = null, stroke = stroke, strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 9.2f)
                lineTo(12.7f, 11.3f)
                lineTo(14.8f, 12f)
                lineTo(12.7f, 12.7f)
                lineTo(12f, 14.8f)
                lineTo(11.3f, 12.7f)
                lineTo(9.2f, 12f)
                lineTo(11.3f, 11.3f)
                close()
            }
        }
    }

    /** Presenter window: presentation screen with a speaker. */
    val Presenter: ImageVector by lazy {
        builder("SlidePresenter") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 4f)
                lineTo(21f, 4f)
                lineTo(21f, 14f)
                lineTo(3f, 14f)
                close()
                moveTo(9f, 18f)
                lineTo(15f, 18f)
                moveTo(12f, 14f)
                lineTo(12f, 18f)
            }
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 7.2f)
                arcTo(1.7f, 1.7f, 0f, false, true, 12f, 10.6f)
                arcTo(1.7f, 1.7f, 0f, false, true, 12f, 7.2f)
                moveTo(8.6f, 13.2f)
                curveTo(9.2f, 11.6f, 10.4f, 11f, 12f, 11f)
                curveTo(13.6f, 11f, 14.8f, 11.6f, 15.4f, 13.2f)
            }
        }
    }

    /** Gear / settings cog. */
    val Gear: ImageVector by lazy {
        builder("SlideGear") {
            // Eight radial teeth.
            val teeth = listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)
            teeth.forEach { deg ->
                val rad = Math.toRadians(deg.toDouble())
                val cx = 12.0
                val cy = 12.0
                val x1 = cx + 8.6 * kotlin.math.cos(rad)
                val y1 = cy + 8.6 * kotlin.math.sin(rad)
                val x2 = cx + 11.4 * kotlin.math.cos(rad)
                val y2 = cy + 11.4 * kotlin.math.sin(rad)
                path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                    strokeLineCap = StrokeCap.Round) {
                    moveTo(x1.toFloat(), y1.toFloat())
                    lineTo(x2.toFloat(), y2.toFloat())
                }
            }
            path(fill = null, stroke = stroke, strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5.6f)
                arcTo(6.4f, 6.4f, 0f, false, true, 12f, 18.4f)
                arcTo(6.4f, 6.4f, 0f, false, true, 12f, 5.6f)
                moveTo(12f, 9.4f)
                arcTo(2.6f, 2.6f, 0f, false, true, 12f, 14.6f)
                arcTo(2.6f, 2.6f, 0f, false, true, 12f, 9.4f)
            }
        }
    }

    /** Language globe. */
    val Language: ImageVector by lazy {
        builder("SlideLanguage") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.2f, 12f)
                arcTo(8.8f, 8.8f, 0f, false, true, 20.8f, 12f)
                arcTo(8.8f, 8.8f, 0f, false, true, 3.2f, 12f)
                moveTo(12f, 3.2f)
                arcTo(4.1f, 8.8f, 0f, false, true, 12f, 20.8f)
                arcTo(4.1f, 8.8f, 0f, false, true, 12f, 3.2f)
                moveTo(3.6f, 12f)
                lineTo(20.4f, 12f)
            }
        }
    }

    /** Previous page: single chevron left. */
    val Prev: ImageVector by lazy {
        builder("SlidePrev") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.5f, 5f)
                lineTo(7.5f, 12f)
                lineTo(14.5f, 19f)
            }
        }
    }

    /** Next page: single chevron right. */
    val Next: ImageVector by lazy {
        builder("SlideNext") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 5f)
                lineTo(16.5f, 12f)
                lineTo(9.5f, 19f)
            }
        }
    }

    /** First page: bar + chevron left. */
    val First: ImageVector by lazy {
        builder("SlideFirst") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 5f)
                lineTo(6f, 19f)
                moveTo(18f, 5.5f)
                lineTo(11f, 12f)
                lineTo(18f, 18.5f)
            }
        }
    }

    /** Last page: chevron right + bar. */
    val Last: ImageVector by lazy {
        builder("SlideLast") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 5f)
                lineTo(18f, 19f)
                moveTo(6f, 5.5f)
                lineTo(13f, 12f)
                lineTo(6f, 18.5f)
            }
        }
    }

    /** Laser pointer: diagonal wand with a bright tip. */
    val Laser: ImageVector by lazy {
        builder("SlideLaser") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 19.5f)
                lineTo(14.5f, 9.5f)
            }
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round) {
                moveTo(13.5f, 8.5f)
                lineTo(15.5f, 10.5f)
            }
            path(fill = SolidColor(SlideTokens.LaserCyan), stroke = null) {
                moveTo(18.6f, 5.4f)
                arcTo(2.1f, 2.1f, 0f, false, true, 18.6f, 9.6f)
                arcTo(2.1f, 2.1f, 0f, false, true, 18.6f, 5.4f)
            }
        }
    }

    /** Spotlight: lamp head with a widening cone. */
    val Spotlight: ImageVector by lazy {
        builder("SlideSpotlight") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 3.5f)
                lineTo(15f, 3.5f)
                lineTo(15f, 6.5f)
                lineTo(9f, 6.5f)
                close()
                moveTo(10.5f, 6.5f)
                lineTo(4.5f, 20f)
                moveTo(13.5f, 6.5f)
                lineTo(19.5f, 20f)
                moveTo(6.5f, 16.5f)
                lineTo(17.5f, 16.5f)
            }
        }
    }

    /** Timer / stopwatch clock. */
    val Timer: ImageVector by lazy {
        builder("SlideTimer") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 7.5f)
                arcTo(7f, 7f, 0f, false, true, 12f, 21.5f)
                arcTo(7f, 7f, 0f, false, true, 12f, 7.5f)
                moveTo(12f, 11f)
                lineTo(12f, 14.5f)
                lineTo(14.5f, 16f)
                moveTo(9.5f, 3f)
                lineTo(14.5f, 3f)
                moveTo(12f, 3f)
                lineTo(12f, 5f)
            }
        }
    }

    /** Close X. */
    val Close: ImageVector by lazy {
        builder("SlideClose") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    /** Check mark. */
    val Check: ImageVector by lazy {
        builder("SlideCheck") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12.5f)
                lineTo(10f, 18f)
                lineTo(19.5f, 6.5f)
            }
        }
    }

    /** Warning triangle with exclamation. */
    val Warning: ImageVector by lazy {
        builder("SlideWarning") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                lineTo(21.5f, 20f)
                lineTo(2.5f, 20f)
                close()
                moveTo(12f, 10f)
                lineTo(12f, 14.5f)
            }
            path(fill = null, stroke = stroke, strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 17.2f)
                lineTo(12f, 17.4f)
            }
        }
    }

    /** Pause: two rounded bars. */
    val Pause: ImageVector by lazy {
        builder("SlidePause") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 5f)
                lineTo(8f, 19f)
                moveTo(16f, 5f)
                lineTo(16f, 19f)
            }
        }
    }

    /** Play: filled-ish triangle (stroked round). */
    val Play: ImageVector by lazy {
        builder("SlidePlay") {
            path(fill = null, stroke = stroke, strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 4.5f)
                lineTo(19f, 12f)
                lineTo(7f, 19.5f)
                close()
            }
        }
    }

    /** Reset: circular arrow (rotate-ccw) with a arrow head. */
    val Reset: ImageVector by lazy {
        builder("SlideReset") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, false, true, 19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, false, true, 12f, 19.5f)
                moveTo(4.5f, 12f)
                lineTo(4.5f, 7f)
                moveTo(4.5f, 12f)
                lineTo(9.5f, 12f)
            }
        }
    }

    /** Trash / clear data. */
    val Trash: ImageVector by lazy {
        builder("SlideTrash") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9f, 7f)
                lineTo(9f, 4.5f)
                lineTo(15f, 4.5f)
                lineTo(15f, 7f)
                moveTo(6.5f, 7f)
                lineTo(7.5f, 20f)
                lineTo(16.5f, 20f)
                lineTo(17.5f, 7f)
                moveTo(10f, 11f)
                lineTo(10f, 17f)
                moveTo(14f, 11f)
                lineTo(14f, 17f)
            }
        }
    }

    /**
     * Blank veil (S10): a rounded slide frame covered by a sheer veil whose
     * parallel diagonal fold creases distinguish it from the Spotlight lamp
     * and the Laser wand. Original vector glyph, no emoji / third-party art.
     */
    val BlankVeil: ImageVector by lazy {
        builder("SlideBlankVeil") {
            // Rounded slide frame.
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 5.5f)
                lineTo(18.5f, 5.5f)
                quadTo(20.5f, 5.5f, 20.5f, 7.5f)
                lineTo(20.5f, 15.5f)
                quadTo(20.5f, 17.5f, 18.5f, 17.5f)
                lineTo(5.5f, 17.5f)
                quadTo(3.5f, 17.5f, 3.5f, 15.5f)
                lineTo(3.5f, 7.5f)
                quadTo(3.5f, 5.5f, 5.5f, 5.5f)
                close()
            }
            // Parallel veil fold creases.
            path(fill = null, stroke = stroke, strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.2f, 8f)
                lineTo(10.2f, 15f)
                moveTo(12f, 8f)
                lineTo(15f, 15f)
                moveTo(16.8f, 8f)
                lineTo(19.8f, 15f)
            }
        }
    }

    /**
     * Bookmark (S11): a ribbon outline with the characteristic V notch at the
     * tail. Original 24dp linear glyph; the selected title-bar state tints it
     * white on the solid BrandInk tile.
     */
    val Bookmark: ImageVector by lazy {
        builder("SlideBookmark") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3.5f)
                lineTo(18f, 3.5f)
                lineTo(18f, 20.5f)
                lineTo(12f, 16.4f)
                lineTo(6f, 20.5f)
                close()
            }
        }
    }

    /**
     * Bookmark list (S11): a small ribbon bookmark beside two list rules.
     * Used by the W2 title-bar panel opener with the persisted-count badge.
     */
    val BookmarkList: ImageVector by lazy {
        builder("SlideBookmarkList") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f)
                lineTo(9.6f, 4f)
                lineTo(9.6f, 19f)
                lineTo(6.8f, 16.6f)
                lineTo(4f, 19f)
                close()
                moveTo(12.6f, 8.6f)
                lineTo(20f, 8.6f)
                moveTo(12.6f, 13.4f)
                lineTo(20f, 13.4f)
            }
        }
    }

    /**
     * Home (S13): a house outline with a pitched roof, body and a door. Used by
     * the W1 deck top chrome to return to the recent-deck library while the
     * deck session stays alive. Original 24dp linear glyph.
     */
    val Home: ImageVector by lazy {
        builder("SlideHome") {
            path(fill = null, stroke = stroke, strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 11.2f)
                lineTo(12f, 4.6f)
                lineTo(20f, 11.2f)
                moveTo(6.6f, 9.8f)
                lineTo(6.6f, 19.4f)
                lineTo(17.4f, 19.4f)
                lineTo(17.4f, 9.8f)
                moveTo(10f, 19.4f)
                lineTo(10f, 14.6f)
                lineTo(14f, 14.6f)
                lineTo(14f, 19.4f)
            }
        }
    }
}
