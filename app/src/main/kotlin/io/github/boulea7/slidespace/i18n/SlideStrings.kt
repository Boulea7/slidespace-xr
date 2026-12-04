package io.github.boulea7.slidespace.i18n

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Application language. The default is Simplified Chinese (zh-CN); English is
 * the parity language. Switching updates [SlideI18n] flows in place without
 * recreating the Activity or windows (SPEC S16 / section 4.2).
 */
enum class AppLanguage { ZH, EN }

/**
 * Frozen bilingual copy contract for the WP1 scaffold skeleton.
 *
 * WP10 expands this to the full S01-S15 key table with placeholder parity
 * tests; the skeleton keys already cover the two window shells and the common
 * dialog actions used by the scaffold. Every user-visible string in main
 * Kotlin must come from this table.
 */
interface SlideCopy {
    val appName: String
    val brandTitle: String
    val navPresenter: String
    val navSettings: String
    val languageSwitchToZh: String
    val languageSwitchToEn: String
    val statusReady: String
    val confirm: String
    val cancel: String
    val close: String
    val retry: String
    val loading: String
    val shellAudienceHint: String
    val shellPresenterHint: String
}

/** Simplified Chinese copy (default locale). */
object ZhCopy : SlideCopy {
    override val appName: String = "空间课件 SlideSpace"
    override val brandTitle: String = "空间课件"
    override val navPresenter: String = "演讲者窗"
    override val navSettings: String = "设置"
    override val languageSwitchToZh: String = "切换到中文"
    override val languageSwitchToEn: String = "切换到 English"
    override val statusReady: String = "就绪"
    override val confirm: String = "确认"
    override val cancel: String = "取消"
    override val close: String = "关闭"
    override val retry: String = "重试"
    override val loading: String = "加载中…"
    override val shellAudienceHint: String =
        "观众窗：打开 PDF 课件或原创样片后，在此放映 16:9 纯白课件画布。"
    override val shellPresenterHint: String =
        "演讲者窗：当前页、下一页、备注、计时与缩略图将在同一状态流中同次更新。"
}

/** English copy (parity with [ZhCopy] key set). */
object EnCopy : SlideCopy {
    override val appName: String = "SlideSpace"
    override val brandTitle: String = "SlideSpace"
    override val navPresenter: String = "Presenter"
    override val navSettings: String = "Settings"
    override val languageSwitchToZh: String = "Switch to Chinese"
    override val languageSwitchToEn: String = "Switch to English"
    override val statusReady: String = "Ready"
    override val confirm: String = "Confirm"
    override val cancel: String = "Cancel"
    override val close: String = "Close"
    override val retry: String = "Retry"
    override val loading: String = "Loading…"
    override val shellAudienceHint: String =
        "Audience window: open a PDF deck or the original sample deck to project the 16:9 pure-white canvas."
    override val shellPresenterHint: String =
        "Presenter window: current page, next page, notes, timer and thumbnails update together from one state flow."
}

/**
 * Process-wide bilingual holder. [language] is a [MutableStateFlow] seeded with
 * [AppLanguage.ZH]; [copyFlow] emits the matching [SlideCopy] whenever the
 * language changes. UI collects [copyFlow] (or reads [copy] in non-composable
 * code). Persistence of the chosen language arrives with the settings store.
 */
class SlideI18n(
    val language: MutableStateFlow<AppLanguage> = MutableStateFlow(AppLanguage.ZH),
) {
    val copyFlow: MutableStateFlow<SlideCopy> = MutableStateFlow(copyFor(language.value))

    val copy: SlideCopy
        get() = copyFor(language.value)

    fun setLanguage(next: AppLanguage) {
        language.value = next
        copyFlow.value = copyFor(next)
    }

    companion object {
        fun copyFor(language: AppLanguage): SlideCopy = when (language) {
            AppLanguage.ZH -> ZhCopy
            AppLanguage.EN -> EnCopy
        }
    }
}
