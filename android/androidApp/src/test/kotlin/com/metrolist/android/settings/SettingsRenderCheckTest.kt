package com.metrolist.android.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.about_built_on
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.brand_telegram
import com.metrolist.shared.generated.resources.about_developer
import com.metrolist.shared.generated.resources.about_official_site
import com.metrolist.shared.generated.resources.brand_discord
import com.metrolist.shared.generated.resources.brand_github
import com.metrolist.shared.generated.resources.about
import com.metrolist.shared.generated.resources.appearance_title
import com.metrolist.shared.generated.resources.device_sync_title
import com.metrolist.shared.generated.resources.player_settings_title
import com.metrolist.shared.generated.resources.privacy_settings_title
import com.metrolist.shared.generated.resources.settings_about_title
import com.metrolist.shared.generated.resources.settings_content_title
import com.metrolist.shared.generated.resources.settings_updates_title
import com.metrolist.shared.generated.resources.sponsor_developer
import com.metrolist.shared.generated.resources.storage
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.screens.AboutContributors
import com.metrolist.shared.ui.screens.AboutScreen
import com.metrolist.shared.ui.screens.aboutCommunityLinks
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.settings.SettingsPlatform
import com.metrolist.shared.ui.settings.SharedSettingsHost
import com.metrolist.shared.ui.settings.SharedSettingsScreen
import com.russhwolf.settings.MapSettings
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The settings screens are read by the user, so a test that only compiles them
 * proves nothing. This one composes the real `SharedSettingsScreen`, every
 * rebuilt category and the real `AboutScreen`, then asserts on the composed
 * result: the root groups are on screen, every row is laid out with a non-zero
 * box and carries visible ink in its icon gutter, every category page composes
 * its rows, About leads with Axolotl Music's own links, and "Where Axolotl is
 * built on" opens real upstream credits while donations stay with Metrolist.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-mdpi")
class SettingsRenderCheckTest {
    @get:Rule
    val rule = createComposeRule()

    private val labels = mutableMapOf<StringResource, String>()
    private val currentPage = mutableStateOf<SettingsPageId?>(null)

    /** Pages the registry builds: each opens as a sub-menu of its sections. */
    private val registryPages =
        listOf(
            SettingsPageId.APPEARANCE,
            SettingsPageId.CONTENT,
            SettingsPageId.PLAYER,
            SettingsPageId.LYRICS,
            SettingsPageId.PRIVACY,
        )

    /** Pages the Android host draws itself. */
    private val hostPages =
        listOf(
            SettingsPageId.STORAGE,
            SettingsPageId.BACKUP_RESTORE,
            SettingsPageId.UPDATES,
            SettingsPageId.ANDROID_AUTO,
            SettingsPageId.SUPPORTED_LINKS,
            SettingsPageId.ABOUT,
            SettingsPageId.DEVTOOLS,
        )

    @Test
    fun settingsRootDrawsEveryGroupAndEveryRowIcon() {
        showSettings()
        // Rows first, while the top of the list is the part that is drawn.
        val image = rule.onRoot().captureToImage().asAndroidBitmap()
        // Only the rows the viewport draws whole: a half-clipped row has no
        // gutter pixels to read, which is a limit of the capture, not of the icon.
        val rows = rows().filter { it.boundsInRoot.top >= 0f && it.boundsInRoot.height >= 60f }
        assertTrue("only ${rows.size} settings rows composed", rows.size >= 6)
        val withoutIcon = rows.filterNot { gutterHasInk(image, it) }
        assertEquals(
            "rows whose icon gutter draws nothing",
            emptyList<String>(),
            withoutIcon.map { "${it.text().ifBlank { "<unlabelled row>" }} <- ${gutterStats(image, it)}" },
        )

        // The root is one list of cards in the reference order; a lazy list
        // composes only what it shows, so each card's first row is scrolled to
        // before it is asserted.
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        listOf(
            Res.string.settings_updates_title,
            Res.string.appearance_title,
            Res.string.player_settings_title,
            // Device sync is host-provided, and this harness supplies no relay,
            // so its row is asserted where the phone builds the real host.
            Res.string.settings_content_title,
            Res.string.privacy_settings_title,
            Res.string.storage,
            Res.string.settings_about_title,
        ).forEach {
            list.performScrollToNode(hasText(label(it)))
            rule.onAllNodesWithText(label(it)).onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun everyRebuiltCategoryOpensItsSubMenusAndComposesTheirRows() {
        showSettings()
        registryPages.forEach { page ->
            currentPage.value = page
            rule.waitForIdle()
            // A category is a menu of its sections, which is what the scratch
            // showed: the real settings sit one step behind each entry.
            val sections = rowTitles()
            assertTrue("$page drew ${sections.size} sub-menu rows", sections.size >= 2)
            sections.forEach { section ->
                rule.onAllNodes(hasText(section, substring = true)).onFirst().performClick()
                rule.waitForIdle()
                assertComposed(page, section)
                rule.onNodeWithContentDescription(label(Res.string.back)).performClick()
                rule.waitForIdle()
                assertEquals("$page/$section did not return to its sub-menu", sections, rowTitles())
            }
        }
        // The host pages are Android code this test does not host: what it can
        // prove is that each one is reached and its own content is placed.
        hostPages.forEach { page ->
            currentPage.value = page
            rule.waitForIdle()
            rule.onNodeWithText("host:${page.name}").assertIsDisplayed()
        }
    }

    private fun assertComposed(
        page: SettingsPageId,
        section: String?,
    ) {
        val where = "$page/${section ?: "page"}"
        val texts =
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
                .fetchSemanticsNodes()
                .mapNotNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } }
                .filter { it.isNotBlank() }
        assertTrue("$where composed ${texts.size} texts", texts.size >= 3)
        val sized = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.size.width > 0 && it.size.height > 0 }
        assertTrue("$where composed no sized row", sized.size >= 1)
    }

    /** The first line of every row the screen draws: its section title. */
    private fun rowTitles(): List<String> =
        rule.onAllNodes(hasClickAction())
            .fetchSemanticsNodes()
            .filter { it.size.width > 250 && it.size.height >= 60 }
            .map { it.text().substringBefore("/") }
            .filter { it.isNotBlank() }

    @Test
    fun aboutLeadsWithAxolotlAndOpensTheBuiltOnCredits() {
        val opened = mutableListOf<String>()
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                HarvestLabels()
                AboutScreen(
                    logo = ColorPainter(Color(0xFF6750A4)),
                    appName = "Axolotl Music",
                    onOpenCommunityLink = { opened += it.url },
                )
            }
        }
        rule.waitForIdle()

        listOf(
            Res.string.about_developer,
            Res.string.about_official_site,
            Res.string.brand_github,
            Res.string.brand_telegram,
            Res.string.about_built_on,
        ).forEach { rule.onNodeWithText(label(it)).assertIsDisplayed() }

        // The links the About body shows are Axolotl Music's own, in this order.
        assertEquals(
            listOf(
                "https://github.com/PiBOH",
                "https://piboh.github.io/axolotl-music/",
                "https://github.com/PiBOH/axolotl-music",
                "https://t.me/metrolistapp",
            ),
            aboutCommunityLinks.map { it.url },
        )
        rule.onNodeWithText(label(Res.string.about_developer)).performClick()
        assertEquals(listOf("https://github.com/PiBOH"), opened)

        // Donations still point at Metrolist's own people.
        assertTrue(
            "no Metrolist donation link is left",
            AboutContributors.all.mapNotNull { it.sponsorUrl }.any { it.contains("mostafaalagamy") },
        )

        // "Where Axolotl is built on" opens the upstream credits.
        rule.onNodeWithText(label(Res.string.about_built_on)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Mo Agamy").assertExists()
        rule.onNodeWithText("fork of Metrolist", substring = true).assertExists()
        rule.onNodeWithText(label(Res.string.brand_discord)).assertExists()

        // Metrolist's own people keep the donation action.
        rule.onNodeWithText("Mo Agamy").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(label(Res.string.sponsor_developer), substring = true).assertExists()
        assertEquals("https://buymeacoffee.com/mostafaalagamy", AboutContributors.lead.sponsorUrl)
    }

    // --- helpers -------------------------------------------------------------------------

    private fun showSettings() {
        Settings.replaceSharedForTest(Settings(MapSettings()))
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                HarvestLabels()
                // The page stack is remembered, so a new page is a new subtree:
                // initialPage only seeds the first composition.
                key(currentPage.value) {
                    SharedSettingsScreen(
                        SharedSettingsHost(
                            platform = SettingsPlatform.ANDROID,
                            onClose = {},
                            availablePages = (registryPages + hostPages).toSet() + setOf(SettingsPageId.EQUALIZER),
                            initialPage = currentPage.value,
                            singlePane = true,
                            pageContent = { pageId, _, _ -> Text("host:${pageId.name}") },
                        ),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    /** Reads the labels the assertions compare against, out of the same resources. */
    @Composable
    private fun HarvestLabels() {
        listOf(
            Res.string.settings_updates_title,
            Res.string.appearance_title,
            Res.string.player_settings_title,
            Res.string.settings_content_title,
            Res.string.privacy_settings_title,
            Res.string.storage,
            Res.string.settings_about_title,
            Res.string.about_developer,
            Res.string.about_official_site,
            Res.string.brand_github,
            Res.string.brand_telegram,
            Res.string.about_built_on,
            Res.string.sponsor_developer,
            Res.string.brand_discord,
            Res.string.back,
        ).forEach { labels[it] = stringResource(it) }
    }

    private fun label(resource: StringResource): String = labels[resource] ?: error("label $resource was not harvested")

    private fun rows(): List<SemanticsNode> =
        rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.size.width > 250 && it.size.height >= 60 }

    /** The left gutter of a row is where its icon lives; it must carry ink. */
    private fun gutterHasInk(
        image: android.graphics.Bitmap,
        node: SemanticsNode,
    ): Boolean = gutterStats(image, node).second

    private fun gutterStats(
        image: android.graphics.Bitmap,
        node: SemanticsNode,
    ): Pair<String, Boolean> {
        val bounds = node.boundsInRoot
        val centre = bounds.top + bounds.height / 2
        val counts = HashMap<Int, Int>()
        var total = 0
        for (y in (centre - 18).toInt() until (centre + 18).toInt()) {
            for (x in (bounds.left + 8).toInt() until (bounds.left + 56).toInt()) {
                if (x <= 0 || y <= 0 || x >= image.width || y >= image.height) continue
                counts.merge(image.getPixel(x, y), 1, Int::plus)
                total++
            }
        }
        val container = counts.maxByOrNull { it.value }?.key
        val base = container?.let { luminance(it) } ?: 0
        val ink = counts.entries.filter { (colour, count) -> luminance(colour) < base - 25 && count >= 12 }.sumOf { it.value }
        val report =
            "bounds=(${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}) " +
                "total=$total colours=${counts.size} base=${container?.let { "#" + Integer.toHexString(it) }} ink=$ink"
        return report to (ink > 0)
    }

    private fun luminance(colour: Int): Int =
        (0.299 * ((colour shr 16) and 0xFF) + 0.587 * ((colour shr 8) and 0xFF) + 0.114 * (colour and 0xFF)).toInt()

    private fun SemanticsNode.text(): String =
        (
            config.getOrNull(SemanticsProperties.Text)?.joinToString("/") { it.text }
                ?: config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("/")
        ).orEmpty()
}
