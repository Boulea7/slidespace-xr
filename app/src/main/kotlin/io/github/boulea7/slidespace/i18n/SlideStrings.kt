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

    // ---- WP8: W2 Presenter / Notes / Timer / Thumbnails / Settings / Legal ----
    /** Presenter title template; placeholder {name} is the deck source name. */
    val presenterTitle: String
    /** Presenter window close action. */
    val presenterClose: String
    /** Notes editor placeholder. */
    val notesPlaceholder: String
    /** Notes save-in-progress label. */
    val notesSaving: String
    /** Notes saved stamp template; placeholder {time} is HH:mm. */
    val notesSaved: String
    /** Notes editor accessibility label. */
    val notesEditorA11y: String
    /** Timer target label template; placeholder {target} seconds per page. */
    val timerTarget: String
    /** Overtime label template; placeholder {s} whole overtime seconds. */
    val timerOvertime: String
    val timerPause: String
    val timerResume: String
    val timerReset: String
    /** Timer card accessibility label. */
    val timerA11y: String
    /** Next-page preview label. */
    val nextPageThumb: String
    /** Thumbnail loading skeleton label. */
    val thumbLoading: String
    /** Thumbnail failed placeholder label. */
    val thumbFailed: String
    /** Thumbnail strip accessibility label. */
    val thumbStripA11y: String
    val settingsTitle: String
    val settingsLanguage: String
    val settingsDisplay: String
    val settingsLaserColor: String
    val laserColorCyan: String
    val laserColorRed: String
    val laserColorAmber: String
    val settingsSpotRadius: String
    val settingsTimerTarget: String
    val settingsTextScale: String
    val textScaleStandard: String
    val textScaleLarge: String
    val textScaleXlarge: String
    val settingsHighContrast: String
    val settingsReduceMotion: String
    val settingsHaptics: String
    val settingsClearData: String
    /** Clear-all confirmation body. */
    val clearDataConfirm: String
    val about: String
    /** Version label template; placeholder {version}. */
    val aboutVersion: String
    val aboutLicense: String
    val aboutPrivacy: String
    val aboutThirdParty: String
    val aboutRepo: String
    val legalBack: String
    val settingsLanguageHint: String
    // S10 blank veil (white overlay) table; zh/en key order is locked by
    // SlideStringsSkeletonTest and the placeholder parity scan.
    val blankVeilToggle: String
    val blankVeilOnHint: String
    val veilRisk: String
    val veilRiskAck: String

    // S11 bookmarks (W2 title-bar button, thumbnail badge, bookmark panel, K).
    /** Current-page bookmark toggle label (title-bar button / K key). */
    val bookmarkToggle: String
    /** Bookmark panel title. */
    val bookmarkPanelTitle: String
    /** Bookmark panel empty state. */
    val bookmarkPanelEmpty: String
    /** Thumbnail semantics suffix for a bookmarked page. */
    val bookmarkMarked: String
    /** Bookmark row label template; placeholder {n} is the 1-based page. */
    val bookmarkRowLabel: String
    /** Row remove-button accessibility label template; placeholder {n}. */
    val deleteBookmarkA11y: String

    // ---- S13: recent-deck home shelf, GoHome and delete-deck confirm ----
    /** W1 deck top-chrome Home button: back to the library, session kept. */
    val navHome: String
    /** Home large title when at least one deck is in the library. */
    val homeHasDecksTitle: String
    /** Recent-deck shelf heading. */
    val homeLibraryHeading: String
    /** Deck meta template; placeholders {pages} and {time} (relative label). */
    val deckMeta: String
    /** Shelf trailing delete button a11y template; placeholder {name}. */
    val deleteDeckA11y: String
    /** Delete-deck confirm body template; {name} is the deck name twice. */
    val deleteDeckConfirm: String
    /** Relative time bucket: less than one minute ago. */
    val timeJustNow: String
    /** Relative time template; placeholder {n} = whole minutes. */
    val timeMinutesAgo: String
    /** Relative time template; placeholder {n} = whole hours. */
    val timeHoursAgo: String
    /** Relative time template; placeholder {n} = whole days. */
    val timeDaysAgo: String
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

    // WP8 W2 Presenter / Settings / Legal table (zh-CN).
    override val presenterTitle: String = "演讲者窗 · {name}"
    override val presenterClose: String = "关闭演讲者窗"
    override val notesPlaceholder: String = "在这里写演讲备注，自动保存在本机…"
    override val notesSaving: String = "正在保存…"
    override val notesSaved: String = "已保存 · {time}"
    override val notesEditorA11y: String = "演讲备注编辑器"
    override val timerTarget: String = "目标 {target}s/页"
    override val timerOvertime: String = "已超时 {s} 秒"
    override val timerPause: String = "暂停计时"
    override val timerResume: String = "继续计时"
    override val timerReset: String = "重置本页计时"
    override val timerA11y: String = "本页演讲计时"
    override val nextPageThumb: String = "下一页预览"
    override val thumbLoading: String = "缩略图加载中…"
    override val thumbFailed: String = "缩略图不可用"
    override val thumbStripA11y: String = "幻灯片缩略图条，方向键移动，Enter 跳转"
    override val settingsTitle: String = "设置"
    override val settingsLanguage: String = "语言"
    override val settingsDisplay: String = "显示偏好"
    override val settingsLaserColor: String = "激光颜色"
    override val laserColorCyan: String = "品牌青"
    override val laserColorRed: String = "暖红"
    override val laserColorAmber: String = "琥珀"
    override val settingsSpotRadius: String = "聚光灯大小"
    override val settingsTimerTarget: String = "每页计时目标（秒）"
    override val settingsTextScale: String = "字号"
    override val textScaleStandard: String = "标准"
    override val textScaleLarge: String = "大"
    override val textScaleXlarge: String = "特大"
    override val settingsHighContrast: String = "实底高对比"
    override val settingsReduceMotion: String = "减少动效"
    override val settingsHaptics: String = "轻触觉反馈"
    override val settingsClearData: String = "清除全部数据"
    override val clearDataConfirm: String =
        "清除全部数据：所有课件副本、备注与统计将不可恢复，且不会删除设备原文件"
    override val about: String = "关于"
    override val aboutVersion: String = "版本 {version}"
    override val aboutLicense: String = "开源许可（MIT）"
    override val aboutPrivacy: String = "隐私政策"
    override val aboutThirdParty: String = "第三方许可"
    override val aboutRepo: String = "源代码仓库（GitHub Issues 反馈）"
    override val legalBack: String = "返回"
    override val settingsLanguageHint: String = "切换即时生效，不重启应用"

    // S10 白纱遮屏（zh-CN）。
    override val blankVeilToggle: String = "白纱遮屏"
    override val blankVeilOnHint: String = "白纱遮屏中：内容不可读，按 B 或点按钮恢复"
    override val veilRisk: String = "高亮度白遮罩暗光可能刺眼，可按 B 恢复"
    override val veilRiskAck: String = "知道了，不再提示"

    // S11 书签用户面（zh-CN）；{n} 为 1-based 页码。
    override val bookmarkToggle: String = "书签：标记/取消当前页"
    override val bookmarkPanelTitle: String = "书签列表"
    override val bookmarkPanelEmpty: String =
        "还没有书签。按 K 或点标题栏书签按钮标记当前页"
    override val bookmarkMarked: String = "已加书签"
    override val bookmarkRowLabel: String = "书签 · 第 {n} 页"
    override val deleteBookmarkA11y: String = "移除第 {n} 页书签"

    // S13 最近课件书架 / GoHome / 删除课件确认（zh-CN）。
    override val navHome: String = "返回首页"
    override val homeHasDecksTitle: String = "选择最近的课件继续"
    override val homeLibraryHeading: String = "最近课件"
    override val deckMeta: String = "{pages} 页 · 最近打开 {time}"
    override val deleteDeckA11y: String = "删除课件「{name}」"
    override val deleteDeckConfirm: String =
        "{name}：删除课件「{name}」？将只删除本应用内副本及备注/书签/续播数据，设备原始文件不会被修改或删除"
    override val timeJustNow: String = "刚刚"
    override val timeMinutesAgo: String = "{n} 分钟前"
    override val timeHoursAgo: String = "{n} 小时前"
    override val timeDaysAgo: String = "{n} 天前"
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

    // WP8 Presenter / Settings / Legal table (English parity; placeholder sets match).
    override val presenterTitle: String = "Presenter · {name}"
    override val presenterClose: String = "Close presenter window"
    override val notesPlaceholder: String = "Write speaker notes here — saved automatically on this device…"
    override val notesSaving: String = "Saving…"
    override val notesSaved: String = "Saved · {time}"
    override val notesEditorA11y: String = "Speaker notes editor"
    override val timerTarget: String = "Target {target}s/page"
    override val timerOvertime: String = "Overtime by {s}s"
    override val timerPause: String = "Pause timer"
    override val timerResume: String = "Resume timer"
    override val timerReset: String = "Reset page timer"
    override val timerA11y: String = "Per-page timer"
    override val nextPageThumb: String = "Next page preview"
    override val thumbLoading: String = "Loading thumbnail…"
    override val thumbFailed: String = "Thumbnail unavailable"
    override val thumbStripA11y: String = "Slide thumbnails; arrow keys move, Enter jumps"
    override val settingsTitle: String = "Settings"
    override val settingsLanguage: String = "Language"
    override val settingsDisplay: String = "Display"
    override val settingsLaserColor: String = "Laser color"
    override val laserColorCyan: String = "Brand teal"
    override val laserColorRed: String = "Warm red"
    override val laserColorAmber: String = "Amber"
    override val settingsSpotRadius: String = "Spotlight radius"
    override val settingsTimerTarget: String = "Timer target per page (s)"
    override val settingsTextScale: String = "Text size"
    override val textScaleStandard: String = "Standard"
    override val textScaleLarge: String = "Large"
    override val textScaleXlarge: String = "Extra large"
    override val settingsHighContrast: String = "Opaque high contrast"
    override val settingsReduceMotion: String = "Reduce motion"
    override val settingsHaptics: String = "Haptic feedback"
    override val settingsClearData: String = "Clear all data"
    override val clearDataConfirm: String =
        "Clear all data: all deck copies, notes and stats will be permanently deleted; original files are untouched"
    override val about: String = "About"
    override val aboutVersion: String = "Version {version}"
    override val aboutLicense: String = "Open-source license (MIT)"
    override val aboutPrivacy: String = "Privacy policy"
    override val aboutThirdParty: String = "Third-party notices"
    override val aboutRepo: String = "Source repository (feedback via GitHub Issues)"
    override val legalBack: String = "Back"
    override val settingsLanguageHint: String = "Applies instantly without restarting"

    // S10 blank veil (English parity; no placeholders).
    override val blankVeilToggle: String = "Blank veil"
    override val blankVeilOnHint: String = "Blank veil on — press B or the button to restore"
    override val veilRisk: String = "bright white layer may be harsh in a dark room; press B to restore"
    override val veilRiskAck: String = "Got it — don't show again"

    // S11 bookmarks (English parity; {n} is the 1-based page number).
    override val bookmarkToggle: String = "Bookmark current page"
    override val bookmarkPanelTitle: String = "Bookmarks"
    override val bookmarkPanelEmpty: String =
        "No bookmarks yet. Press K or the bookmark button"
    override val bookmarkMarked: String = "Bookmarked"
    override val bookmarkRowLabel: String = "Bookmark · page {n}"
    override val deleteBookmarkA11y: String = "Remove bookmark on page {n}"

    // S13 recent-deck shelf / GoHome / delete-deck confirm (English parity).
    override val navHome: String = "Back to home"
    override val homeHasDecksTitle: String = "Pick a recent deck to continue"
    override val homeLibraryHeading: String = "Recent decks"
    override val deckMeta: String = "{pages} pages · opened {time}"
    override val deleteDeckA11y: String = "Delete deck “{name}”"
    override val deleteDeckConfirm: String =
        "{name}: delete deck “{name}”? Only the in-app copy and its notes, bookmarks and resume data will be removed; the original file on this device is never modified or deleted"
    override val timeJustNow: String = "Just now"
    override val timeMinutesAgo: String = "{n} minutes ago"
    override val timeHoursAgo: String = "{n} hours ago"
    override val timeDaysAgo: String = "{n} days ago"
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
