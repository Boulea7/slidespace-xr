package io.github.boulea7.slidespace.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import io.github.boulea7.slidespace.app.ports.NoopHapticPort
import io.github.boulea7.slidespace.i18n.ZhCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.ui.presenter.TimerCard

/**
 * WP8 TimerCard overtime leaf frame (440x320dp xhdpi = 880x640 px):
 * 02:05 monospace digits and the overtime sentence in OvertimeRed against the
 * 60s target, with pause/reset icon buttons. Haptics are disabled for the
 * deterministic frame (the overtime cue effect would otherwise call Noop).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PresenterScreenFixtures.TIMER_QUALIFIERS, application = Application::class)
class TimerCardScreenshotTest {

    @Test
    fun realTimerCardOvertimeChinese() {
        ScreenshotCapture.capture(
            fileName = "real-timer-card-zh.png",
            expectedWidthPx = PresenterScreenFixtures.TIMER_WIDTH_PX,
            expectedHeightPx = PresenterScreenFixtures.TIMER_HEIGHT_PX,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SlideTokens.Paper1, SlideTokens.Paper0)))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                TimerCard(
                    state = PresenterScreenFixtures.overtimeTimerZh(),
                    copy = ZhCopy,
                    onDispatch = {},
                    modifier = Modifier.fillMaxWidth(),
                    haptics = NoopHapticPort,
                    hapticsEnabled = false,
                )
            }
        }
    }
}
