package io.github.boulea7.slidespace.i18n

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Application language. The default is Simplified Chinese (zh-CN); English is
 * the parity language. Switching updates [SlideI18n] flows in place without
 * recreating the Activity or windows (SPEC S16 / section 4.2).
 */
enum class AppLanguage { ZH, EN }

/**
 * Frozen bilingual copy contract.
 *
 * WP1 shipped the window-shell skeleton keys; WP5 (import pipeline) adds the
 * PDF picker / copy progress / failure / import-report keys with `{done}` /
 * `{total}` / `{ok}` / `{bad}` single-brace placeholders that the UI formats
 * at use site (the table itself never contains double-brace tokens).
 *
 * Every user-visible string in main Kotlin must come from this table; the
 * SlideStringsSkeletonTest locks the exact key set and zh/en parity.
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

    // ---- WP5: PDF import / progress / report / failure (S01/S03) ----
    /** Home/ImportBar CTA that opens the SAF PDF picker. */
    val openPdf: String
    /** Copy progress template; placeholders {done} and {total}. */
    val importProgress: String
    /** Banner text for a corrupt/encrypted/unopenable PDF (reason key pdf_open_failed). */
    val pdfOpenFailed: String
    /** Import report dialog title. */
    val importReportTitle: String
    /** Import report dialog close action. */
    val importReportClose: String
    /** Partial-import summary template; placeholders {ok} and {bad}. */
    val importPartial: String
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

    // WP5 import table (zh-CN default). Placeholders are single-brace tokens.
    override val openPdf: String = "打开 PDF 课件"
    override val importProgress: String = "正在复制课件 {done}/{total}…"
    override val pdfOpenFailed: String =
        "无法打开这个 PDF，文件可能已损坏或受密码保护；请重新导出为普通 PDF 后重试"
    override val importReportTitle: String = "导入报告"
    override val importReportClose: String = "关闭"
    override val importPartial: String =
        "已导入 {ok} 页，{bad} 个文件无法读取，可查看导入报告"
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

    // WP5 import table (English parity; placeholder sets match ZhCopy).
    override val openPdf: String = "Open PDF deck"
    override val importProgress: String = "Copying deck {done}/{total}…"
    override val pdfOpenFailed: String =
        "Cannot open this PDF; it may be corrupt or encrypted. Re-export it as a standard PDF and try again"
    override val importReportTitle: String = "Import report"
    override val importReportClose: String = "Close"
    override val importPartial: String =
        "Imported {ok} pages; {bad} files unreadable — import report available"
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
