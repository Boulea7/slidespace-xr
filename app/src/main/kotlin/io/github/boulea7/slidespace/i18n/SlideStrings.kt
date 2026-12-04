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
 * WP1 shipped the window-shell skeleton keys; WP5 adds the PDF picker / copy
 * progress / failure / import-report keys with `{done}` / `{total}` / `{ok}` /
 * `{bad}` single-brace placeholders; WP7 adds the W1 audience / home / canvas /
 * controls / resume / error keys with `{n}` / `{N}` placeholders. WP8 extends
 * the table to the full P0 presenter / settings / legal surface and
 * [io.github.boulea7.slidespace.i18n.I18nParityTest] locks key + placeholder
 * parity and the no-CJK-literal source scan.
 *
 * Every user-visible string in main Kotlin must come from this table; the
 * SlideStringsSkeletonTest locks the exact key set and zh/en parity.
 *
 * Placeholders are single-brace tokens (`{n}`, `{N}`, `{done}` …); the table
 * itself never contains double-brace tokens.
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

    // ---- WP7: W1 Home / Audience canvas / controls / resume / errors ----
    /** Home empty-state title before any deck exists. */
    val homeEmptyTitle: String
    /** Large original-sample CTA card label. */
    val homeOpenSample: String
    /** ImportBar label while the code-generated sample PDF is being built. */
    val samplePreparing: String
    /** One-line dismissible gaze/keyboard guide bar. */
    val guideBar: String
    /** Guide bar dismiss action. */
    val guideDismiss: String
    /** Top-bar / launcher label for the W2 presenter window. */
    val navPresenterWindow: String
    /** Language switch button label: the target language name in the table. */
    val languageSwitchTargetEn: String
    /** Language switch button label: the target language name in the table. */
    val languageSwitchTargetZh: String
    /** Page indicator template; placeholders {n} (1-based) and {N} (total). */
    val pageIndicator: String
    val prevPage: String
    val nextPage: String
    val firstPage: String
    val lastPage: String
    val laserTool: String
    val spotlightTool: String
    /** Accessibility action label for the left canvas flip hot zone. */
    val canvasPrevA11y: String
    /** Accessibility action label for the right canvas flip hot zone. */
    val canvasNextA11y: String
    /** Resume prompt template; placeholder {n} (1-based page). */
    val resumePrompt: String
    val resumeConfirm: String
    val resumeFromStart: String
    /** Per-page render failure placeholder/banner template; placeholder {n}. */
    val pageRenderFailed: String
    /** Full-screen storage-unwritable error card + retry. */
    val storageUnwritable: String
    /** Banner when corrupt notes JSON was recovered from the .bak backup. */
    val notesCorruptRecovered: String
    /** Banner for an unexpected import exception (controller key import_failed). */
    val importFailed: String
    /** Banner when a library hash no longer resolves (controller key deck_not_found). */
    val deckNotFound: String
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

    // WP7 W1 table (zh-CN).
    override val homeEmptyTitle: String =
        "还没有课件，打开第一个 PDF 或试试原创样片"
    override val homeOpenSample: String =
        "打开原创样片《10 分钟学会空间课件》"
    override val samplePreparing: String = "正在生成原创样片…"
    override val guideBar: String =
        "注视按钮会高亮，捏合或按 ←/→ 翻页；按 P 打开演讲者窗"
    override val guideDismiss: String = "知道了"
    override val navPresenterWindow: String = "演讲者窗"
    override val languageSwitchTargetEn: String = "English"
    override val languageSwitchTargetZh: String = "中文"
    override val pageIndicator: String = "第 {n}/{N} 页"
    override val prevPage: String = "上一页"
    override val nextPage: String = "下一页"
    override val firstPage: String = "首页"
    override val lastPage: String = "末页"
    override val laserTool: String = "激光笔"
    override val spotlightTool: String = "聚光灯"
    override val canvasPrevA11y: String = "画布左侧：上一页热区"
    override val canvasNextA11y: String = "画布右侧：下一页热区"
    override val resumePrompt: String = "回到第 {n} 页？"
    override val resumeConfirm: String = "恢复"
    override val resumeFromStart: String = "从头开始"
    override val pageRenderFailed: String =
        "第 {n} 页渲染失败，已显示占位页，可翻到其他页或重新导入"
    override val storageUnwritable: String =
        "无法写入应用数据目录，请检查存储空间后重试"
    override val notesCorruptRecovered: String =
        "备注数据损坏，已从备份恢复"
    override val importFailed: String = "导入失败，请检查文件后重试"
    override val deckNotFound: String = "未找到这个课件，可能已被清除"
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

    // WP7 W1 table (English parity; placeholder sets match ZhCopy).
    override val homeEmptyTitle: String =
        "No decks yet — open a PDF or try the sample deck"
    override val homeOpenSample: String =
        "Open the original sample “10-Minute Spatial Slides”"
    override val samplePreparing: String = "Preparing the original sample deck…"
    override val guideBar: String =
        "Gaze highlights buttons; pinch or press ←/→ to turn pages; press P for the presenter window"
    override val guideDismiss: String = "Got it"
    override val navPresenterWindow: String = "Presenter window"
    override val languageSwitchTargetEn: String = "English"
    override val languageSwitchTargetZh: String = "Chinese"
    override val pageIndicator: String = "Page {n}/{N}"
    override val prevPage: String = "Previous"
    override val nextPage: String = "Next"
    override val firstPage: String = "First"
    override val lastPage: String = "Last"
    override val laserTool: String = "Laser pointer"
    override val spotlightTool: String = "Spotlight"
    override val canvasPrevA11y: String = "Canvas left: previous-page area"
    override val canvasNextA11y: String = "Canvas right: next-page area"
    override val resumePrompt: String = "Resume at page {n}?"
    override val resumeConfirm: String = "Resume"
    override val resumeFromStart: String = "Start from beginning"
    override val pageRenderFailed: String =
        "Page {n} failed to render; a placeholder is shown — turn to another page or re-import"
    override val storageUnwritable: String =
        "Cannot write to the app data directory; check free space and retry"
    override val notesCorruptRecovered: String =
        "Notes data was corrupt; restored from backup"
    override val importFailed: String = "Import failed; check the file and try again"
    override val deckNotFound: String = "This deck was not found; it may have been removed"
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

/**
 * Formats a single-brace template (`第 {n}/{N} 页`) with [params]. Unknown
 * placeholders are left intact so a missing argument is visible in tests
 * rather than silently producing blank text.
 */
object CopyFormat {
    private val PLACEHOLDER = Regex("""\{([a-zA-Z0-9_]+)\}""")

    fun format(template: String, params: Map<String, Any?> = emptyMap()): String =
        PLACEHOLDER.replace(template) { match ->
            val key = match.groupValues[1]
            params[key]?.toString() ?: match.value
        }

    fun format(template: String, vararg params: Pair<String, Any?>): String =
        format(template, params.toMap())

    /** Placeholder names declared by a template (parity tests use this). */
    fun placeholderNames(template: String): Set<String> =
        PLACEHOLDER.findAll(template).map { it.groupValues[1] }.toSet()
}
