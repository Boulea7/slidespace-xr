package io.github.boulea7.slidespace.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import io.github.boulea7.slidespace.i18n.CopyFormat
import io.github.boulea7.slidespace.i18n.SlideCopy
import io.github.boulea7.slidespace.tokens.SlideTokens
import io.github.boulea7.slidespace.tokens.slideGlassSurface
import io.github.boulea7.slidespace.ui.components.SlideIconButton
import io.github.boulea7.slidespace.ui.components.SlideIcons

/** Application version shown in About / legal index (v1.0). */
const val SLIDESPACE_VERSION: String = "1.0"

/** One bundled legal text; [assetPath] is under `app/src/main/assets/legal/`. */
data class LegalDoc(val id: String, val assetPath: String)

/** Registry of the three in-app legal documents plus the index route. */
object LegalDocs {
    const val INDEX: String = "index"
    const val MIT: String = "mit"
    const val THIRD_PARTY: String = "third_party"
    const val PRIVACY: String = "privacy"

    val MIT_DOC: LegalDoc = LegalDoc(MIT, "legal/MIT.txt")
    val THIRD_PARTY_DOC: LegalDoc = LegalDoc(THIRD_PARTY, "legal/third_party.md")
    val PRIVACY_DOC: LegalDoc = LegalDoc(PRIVACY, "legal/privacy.md")

    val DOCS: List<LegalDoc> = listOf(MIT_DOC, THIRD_PARTY_DOC, PRIVACY_DOC)

    fun byId(id: String): LegalDoc? = DOCS.firstOrNull { it.id == id }
}

/** Legal text read port: production uses Android assets; JVM tests inject a loader. */
fun interface LegalTextLoader {
    fun load(assetPath: String): String
}

/** Production loader: reads a bundled asset as UTF-8; failure yields empty. */
class AndroidAssetLegalLoader(private val context: Context) : LegalTextLoader {
    override fun load(assetPath: String): String =
        runCatching {
            context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("")
}

/**
 * Reflow hard-wrapped `.txt` license assets: join wrapped lines inside blank-line
 * paragraphs; Markdown (`.md`) is rendered verbatim.
 */
internal object LegalTextReflow {
    private val paragraphSeparator = Regex("\\n\\s*\\n")

    fun reflow(raw: String): String {
        if (raw.isEmpty()) return ""
        return raw.split(paragraphSeparator)
            .map { block ->
                block.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
            }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    }
}

/** Localized label for a legal document id. */
fun legalDocLabel(copy: SlideCopy, id: String): String = when (id) {
    LegalDocs.MIT -> copy.aboutLicense
    LegalDocs.THIRD_PARTY -> copy.aboutThirdParty
    LegalDocs.PRIVACY -> copy.aboutPrivacy
    else -> copy.about
}

/**
 * In-app legal / About reader hosted as a full-cover panel inside the 380dp
 * Settings Subwindow (WP8). The index lists version, the three bundled documents
 * and the repository row; selecting a document shows the scrollable reader with
 * a back action. Pure Compose; the asset loader is injectable for tests.
 */
@Composable
fun LegalScreen(
    copy: SlideCopy,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialDocId: String = LegalDocs.INDEX,
    loader: LegalTextLoader = AndroidAssetLegalLoader(LocalContext.current),
) {
    var docId by remember { mutableStateOf(initialDocId) }
    val context = LocalContext.current
    val doc = LegalDocs.byId(docId)
    val inReader = doc != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusWindow),
                fill = SlideTokens.GlassStrong,
                opaque = false,
            )
            .padding(SlideTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SlideIconButton(
                icon = if (inReader) SlideIcons.Prev else SlideIcons.Close,
                contentDescription = if (inReader) copy.legalBack else copy.close,
                onClick = { if (inReader) docId = LegalDocs.INDEX else onClose() },
                iconSize = 22,
            )
            Text(
                text = if (doc != null) legalDocLabel(copy, doc.id) else copy.about,
                fontSize = SlideTokens.SectionSize,
                fontWeight = SlideTokens.WeightSemibold,
                color = SlideTokens.Ink1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = SlideTokens.Space8),
            )
        }

        if (doc == null) {
            LegalIndex(copy = copy, onOpenDoc = { docId = it }, onOpenRepo = {
                WindowLauncher.openRepository(context)
            })
        } else {
            LegalDocReader(copy = copy, doc = doc, loader = loader)
        }
    }
}

@Composable
private fun LegalIndex(copy: SlideCopy, onOpenDoc: (String) -> Unit, onOpenRepo: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusRow),
                    fill = SlideTokens.GlassPlate,
                    elevation = SlideTokens.ShadowControlElevation,
                )
                .padding(horizontal = SlideTokens.Space16, vertical = SlideTokens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
        ) {
            Icon(
                imageVector = SlideIcons.Check,
                contentDescription = null,
                tint = SlideTokens.Success,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = CopyFormat.format(copy.aboutVersion, "version" to SLIDESPACE_VERSION),
                fontSize = SlideTokens.BodySmSize,
                fontWeight = SlideTokens.WeightMedium,
                color = SlideTokens.Ink2,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .slideGlassSurface(
                    shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                    fill = SlideTokens.GlassCard,
                    elevation = SlideTokens.ShadowChromeElevation,
                )
                .padding(horizontal = SlideTokens.Space16),
        ) {
            LegalDocs.DOCS.forEachIndexed { index, legalDoc ->
                LegalIndexRow(label = legalDocLabel(copy, legalDoc.id), onClick = { onOpenDoc(legalDoc.id) })
                if (index < LegalDocs.DOCS.size - 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SlideTokens.Hairline),
                    )
                }
            }
        }

        RepositoryRow(copy = copy, onClick = onOpenRepo)
    }
}

@Composable
private fun LegalIndexRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SlideTokens.HitMin)
            .semantics { role = Role.Button }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = SlideTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space8),
    ) {
        Text(
            text = label,
            fontSize = SlideTokens.BodySize,
            fontWeight = FontWeight.Medium,
            color = SlideTokens.Ink1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = SlideIcons.Next,
            contentDescription = null,
            tint = SlideTokens.Ink3,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Repository entry used by the Legal index and the Settings About card. */
@Composable
fun RepositoryRow(
    copy: SlideCopy,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                fill = SlideTokens.GlassCard,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .semantics { role = Role.Button }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(SlideTokens.Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SlideTokens.Space12),
    ) {
        Icon(
            imageVector = SlideIcons.Language,
            contentDescription = null,
            tint = SlideTokens.LaserCyanInk,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = copy.aboutRepo,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = FontWeight.Medium,
                color = SlideTokens.Ink1,
                maxLines = 2,
            )
            Text(
                text = SLIDESPACE_REPO_URL.removePrefix("https://"),
                fontSize = SlideTokens.MetaSize,
                fontWeight = FontWeight.Normal,
                color = SlideTokens.Ink3,
                // The full repository URL must stay readable in the 380dp
                // settings/about row and in the legal index; wrap instead of
                // ellipsizing so store frames never show a half-cut URL.
                maxLines = 2,
            )
        }
        Icon(
            imageVector = SlideIcons.Next,
            contentDescription = null,
            tint = SlideTokens.Ink3,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun LegalDocReader(copy: SlideCopy, doc: LegalDoc, loader: LegalTextLoader) {
    val rawText = remember(doc.id, loader) { loader.load(doc.assetPath) }
    val text = remember(rawText, doc.assetPath) {
        if (doc.assetPath.endsWith(".txt")) LegalTextReflow.reflow(rawText) else rawText
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .slideGlassSurface(
                shape = RoundedCornerShape(SlideTokens.RadiusPanel),
                fill = SlideTokens.GlassCard,
                elevation = SlideTokens.ShadowChromeElevation,
            )
            .padding(SlideTokens.Space16),
    ) {
        if (text.isBlank()) {
            Text(
                text = copy.loading,
                fontSize = SlideTokens.BodySmSize,
                fontWeight = FontWeight.Medium,
                color = SlideTokens.LaserRedInk,
            )
        } else {
            Text(
                text = text,
                fontSize = SlideTokens.MetaSize,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                color = SlideTokens.Ink2,
            )
        }
    }
}
