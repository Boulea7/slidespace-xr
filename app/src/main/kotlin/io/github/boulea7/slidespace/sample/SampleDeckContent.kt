package io.github.boulea7.slidespace.sample

import io.github.boulea7.slidespace.domain.NormalizedPoint
import java.security.MessageDigest

/**
 * Self-drawn diagram instruction for one sample page. [SamplePdfBuilder] maps
 * each kind to a fixed vector drawing (flow boxes, window topology, coordinate
 * grid, laser point, spotlight ring, etc.); the JVM content test only asserts
 * the enum is stable and every page carries one.
 */
enum class SampleDiagram {
    TITLE_MARK,
    IMPORT_FLOW,
    HASH_PRIVACY,
    WINDOW_TOPOLOGY,
    FLIP_CHANNELS,
    NOTES_TIMER,
    LASER_GRID,
    RESUME_CARD,
    BILINGUAL,
    STABILITY_LICENSE,
    LICENSE_START,
}

/**
 * One page of the code-generated original sample deck (S18, task WP6).
 *
 * The content is an original SlideSpace feature tour plus spatial
 * presentation method, fully bilingual (zh default / en parity). It covers the
 * P0 scope only: PDF import and SHA-256 private copies, the W1/W2/Settings
 * window topology, four-channel paging, notes/timer, laser/spotlight
 * coordinates, resume, bilingual strings, zero-permission offline design and
 * the MIT license / 30-minute stability goal. P1 entries (image folders,
 * white veil, bookmarks, recent-library home, onboarding, subtitles) are not
 * promoted. No competitor names, store ids or third-party IP terms appear.
 *
 * @param index 0-based continuous page index.
 * @param laserPoint optional demonstrated laser/spotlight normalized point
 *   (origin top-left, 0..1); the LASER_GRID page carries one.
 */
data class SamplePage(
    val index: Int,
    val titleZh: String,
    val titleEn: String,
    val bulletsZh: List<String>,
    val bulletsEn: List<String>,
    val diagram: SampleDiagram,
    val laserPoint: NormalizedPoint? = null,
)

/**
 * Frozen original sample content. Pure Kotlin + JDK only (no Android
 * imports) so [SampleDeckContentTest] runs on the plain JVM; the Android
 * [SamplePdfBuilder] renders it to a PDF through `android.graphics.pdf`.
 */
object SampleDeckContent {

    const val SAMPLE_NAME_ZH: String = "10 分钟学会空间课件"
    const val SAMPLE_NAME_EN: String = "10-Minute Spatial Slides"

    /** Brand footer drawn on every generated sample page (deck content). */
    const val FOOTER_BRAND: String = "空间课件 SlideSpace"

    /** Chinese language-code glyph used inside the sample's UI-mock slide. */
    const val LANGUAGE_CODE_ZH: String = "中"

    /** PDF page geometry used by [SamplePdfBuilder] (16:9, points). */
    const val PAGE_WIDTH_PT: Int = 960
    const val PAGE_HEIGHT_PT: Int = 540

    /** Number of pages (locked to 11 by SampleDeckContentTest). */
    const val PAGE_COUNT: Int = 11

    val pages: List<SamplePage> = buildPages()

    /**
     * Stable SHA-256 fingerprint of the canonical bilingual content
     * (titles, bullets, diagram and laser coordinates). The PDF bytes hash
     * produced by [SamplePdfBuilder] is a separate value (it includes the PDF
     * container); this fingerprint locks content stability in JVM tests.
     */
    val contentSha256: String = sha256Hex(canonicalContentText().toByteArray(Charsets.UTF_8))

    /** Deterministic canonical serialization of all pages for hashing/tests. */
    fun canonicalContentText(): String = buildString {
        append("SlideSpaceSampleV1\n")
        pages.forEach { page ->
            append(page.index).append('|')
            append(page.titleZh).append('|').append(page.titleEn).append('|')
            append(page.bulletsZh.joinToString(";")).append('|')
            append(page.bulletsEn.joinToString(";")).append('|')
            append(page.diagram.name).append('|')
            page.laserPoint?.let { append("${it.x},${it.y}") }
            append('\n')
        }
    }

    private fun buildPages(): List<SamplePage> = listOf(
        SamplePage(
            index = 0,
            titleZh = SAMPLE_NAME_ZH,
            titleEn = SAMPLE_NAME_EN,
            bulletsZh = listOf(
                "一份由代码原创生成的演示课件",
                "从导入 PDF 到空间演讲的完整导览",
                "全部内容原创，采用 MIT 许可证",
            ),
            bulletsEn = listOf(
                "An original deck generated entirely from code",
                "A complete tour from PDF import to spatial presenting",
                "All content is original and released under MIT",
            ),
            diagram = SampleDiagram.TITLE_MARK,
        ),
        SamplePage(
            index = 1,
            titleZh = "第一步：打开 PDF 课件",
            titleEn = "Step 1: Open a PDF deck",
            bulletsZh = listOf(
                "首页点「打开 PDF 课件」，在系统选择器中选取文件",
                "也可以从文件管理器或其他应用用「打开 / 分享」送入",
                "系统选择器由系统托管，不需要任何存储权限",
            ),
            bulletsEn = listOf(
                "Tap Open PDF deck on Home and choose a file in the system picker",
                "Or send a PDF from Files or any app via Open / Share",
                "The system picker is system-mediated and needs no storage permission",
            ),
            diagram = SampleDiagram.IMPORT_FLOW,
        ),
        SamplePage(
            index = 2,
            titleZh = "复制私有副本并计算 SHA-256",
            titleEn = "Copy privately and hash with SHA-256",
            bulletsZh = listOf(
                "课件复制到应用私有目录 decks/<内容哈希>.pdf",
                "复制时边读边算 SHA-256，相同字节只保存一份",
                "备注、续播与停留时间都以内容哈希为键",
                "应用不会修改或删除设备上的原始文件",
            ),
            bulletsEn = listOf(
                "The deck is copied to private decks/<content-hash>.pdf",
                "SHA-256 is computed while copying; identical bytes are stored once",
                "Notes, resume and dwell time key off the content hash",
                "Original files on the device are never modified or deleted",
            ),
            diagram = SampleDiagram.HASH_PRIVACY,
        ),
        SamplePage(
            index = 3,
            titleZh = "三个空间表面协同",
            titleEn = "Three spatial surfaces working together",
            bulletsZh = listOf(
                "W1 观众窗：1280×720 dp 纯白 16:9 画布",
                "W2 演讲者窗：当前页、下一页、备注、计时与缩略图",
                "设置子窗：380 dp，语言、激光颜色与计时目标",
                "同一状态流驱动所有窗口，页码始终一致",
            ),
            bulletsEn = listOf(
                "W1 Audience: a 1280×720 dp pure-white 16:9 canvas",
                "W2 Presenter: current page, next page, notes, timer, thumbnails",
                "Settings subwindow: 380 dp with language, laser and timer",
                "One state flow drives every window; the page number stays in sync",
            ),
            diagram = SampleDiagram.WINDOW_TOPOLOGY,
        ),
        SamplePage(
            index = 4,
            titleZh = "四种方式翻页",
            titleEn = "Four ways to turn pages",
            bulletsZh = listOf(
                "物理键盘：← / →、PageUp / PageDown、空格",
                "手柄：射线点画布两侧热区，或摇杆左右",
                "裸手与眼手：注视热区后捏合",
                "画布左右各 12% 是翻页热区，中央留给激光落点",
            ),
            bulletsEn = listOf(
                "Keyboard: Left / Right, PageUp / PageDown, Space",
                "Controller: ray-tap the side zones or move the stick",
                "Bare hand and gaze: look at a zone and pinch",
                "Each side zone is 12% of canvas width; the center is for the laser",
            ),
            diagram = SampleDiagram.FLIP_CHANNELS,
        ),
        SamplePage(
            index = 5,
            titleZh = "备注与逐页计时",
            titleEn = "Notes and per-page timer",
            bulletsZh = listOf(
                "在 W2 备注区输入讲稿，停止输入 500 毫秒自动保存",
                "Ctrl / Cmd + S 立即落盘，原子写入并保留备份",
                "每页目标时长默认 60 秒，可在设置调 30–300 秒",
                "T 暂停 / 继续计时，R 重置当前页计时",
            ),
            bulletsEn = listOf(
                "Type speaker notes in W2; they autosave 500 ms after you stop",
                "Ctrl / Cmd + S flushes immediately with atomic backup writes",
                "Target is 60 s per page by default, adjustable from 30 to 300 s",
                "T pauses or resumes the timer; R resets the current page",
            ),
            diagram = SampleDiagram.NOTES_TIMER,
        ),
        SamplePage(
            index = 6,
            titleZh = "激光与聚光灯坐标",
            titleEn = "Laser and spotlight coordinates",
            bulletsZh = listOf(
                "构造射线与画布平面求交，得到 0–1 的归一化坐标",
                "默认青色激光：12 dp 柔光晕加 2 dp 实芯",
                "按住 L 后用方向键移动光点，Shift 加大步长",
                "按 O 切换聚光灯，圈外是柔白玻璃压暗而非黑色",
            ),
            bulletsEn = listOf(
                "A constructed ray intersects the canvas plane into 0–1 coordinates",
                "Default cyan laser: a 12 dp soft glow plus a 2 dp solid core",
                "Hold L and use arrow keys to move; Shift uses coarse steps",
                "Press O for the spotlight; outside the ring is soft white glass, never black",
            ),
            diagram = SampleDiagram.LASER_GRID,
            laserPoint = NormalizedPoint.clamped(0.62, 0.42),
        ),
        SamplePage(
            index = 7,
            titleZh = "续播：回到上次那一页",
            titleEn = "Resume: return to your last page",
            bulletsZh = listOf(
                "每次翻页与退出时自动记录页码和时间戳",
                "重开同一课件会提示「回到第 N 页」",
                "选择恢复直接渲染目标页，也可以从头开始",
                "位置按课件哈希保存在本机，进程结束也不丢",
            ),
            bulletsEn = listOf(
                "Every page turn and exit records the page and a timestamp",
                "Reopening a deck offers Jump to page N",
                "Resume renders the remembered page, or start from page 1",
                "Position is stored locally keyed by deck hash and survives restarts",
            ),
            diagram = SampleDiagram.RESUME_CARD,
        ),
        SamplePage(
            index = 8,
            titleZh = "中英双语，即时切换",
            titleEn = "Bilingual, switch instantly",
            bulletsZh = listOf(
                "界面所有文案都来自同一张中英字符串表",
                "在顶栏或设置中切换中文 / English，不重建窗口",
                "键集合与占位符一致性由测试锁定",
                "本样片每一页都同时提供中英文标题与要点",
            ),
            bulletsEn = listOf(
                "Every interface string comes from one Chinese / English table",
                "Switch Chinese / English in the top bar or settings without recreating windows",
                "Key-set and placeholder parity are locked by tests",
                "Every sample page ships both Chinese and English titles and bullets",
            ),
            diagram = SampleDiagram.BILINGUAL,
        ),
        SamplePage(
            index = 9,
            titleZh = "零权限离线与稳定设计",
            titleEn = "Zero-permission offline and stability",
            bulletsZh = listOf(
                "清单不声明任何权限，也没有网络访问",
                "没有账号、统计、广告或崩溃上报 SDK",
                "页面位图缓存按字节封顶：页 48 MB、缩略 16 MB",
                "PDF 渲染只在单线程串行执行，面向 30 分钟连续放映",
            ),
            bulletsEn = listOf(
                "The manifest declares no permissions and no network access",
                "No account, analytics, ads or crash-reporting SDK",
                "Page bitmap caches are byte-capped: 48 MB pages, 16 MB thumbnails",
                "PDF rendering runs serially on one thread, built for 30-minute sessions",
            ),
            diagram = SampleDiagram.STABILITY_LICENSE,
        ),
        SamplePage(
            index = 10,
            titleZh = "MIT 开源，开始你的演讲",
            titleEn = "MIT open source — start presenting",
            bulletsZh = listOf(
                "SlideSpace 以 MIT 许可证开源，Copyright (c) 2026 Boulea7",
                "源码与问题反馈在公开 GitHub 仓库",
                "本样片与你导入的 PDF 走完全相同的复制与渲染路径",
                "现在按 → 翻页，开始你的第一场空间演讲",
            ),
            bulletsEn = listOf(
                "SlideSpace is open source under the MIT License, Copyright (c) 2026 Boulea7",
                "Source code and issue tracking live in the public GitHub repository",
                "This sample travels the same copy and render path as imported PDFs",
                "Press Right now and start your first spatial talk",
            ),
            diagram = SampleDiagram.LICENSE_START,
        ),
    )

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return digest.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            "${hex[value shr 4]}${hex[value and 0x0F]}"
        }
    }
}
