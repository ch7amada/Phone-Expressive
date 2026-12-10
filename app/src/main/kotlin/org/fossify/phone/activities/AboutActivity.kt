package org.fossify.phone.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.activities.FAQActivity
import org.fossify.commons.activities.LicenseActivity
import org.fossify.commons.extensions.launchViewIntent
import org.fossify.commons.helpers.APP_FAQ
import org.fossify.commons.helpers.APP_ICON_IDS
import org.fossify.commons.helpers.APP_LAUNCHER_NAME
import org.fossify.commons.helpers.APP_LICENSES
import org.fossify.commons.helpers.LICENSE_GLIDE
import org.fossify.commons.models.FAQItem
import org.fossify.phone.BuildConfig
import org.fossify.phone.R
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.compose.theme.connectedRowShape
import org.fossify.commons.R as CommonsR

class AboutActivity : SimpleActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoneExpressiveTheme {
                val colors = MaterialTheme.colorScheme
                val links = listOf(
                    AboutLink(
                        CommonsR.drawable.ic_code_vector,
                        R.string.about_source,
                    ) { launchViewIntent(FORK_URL) },
                    AboutLink(
                        CommonsR.drawable.ic_link_vector,
                        R.string.about_releases,
                    ) { launchViewIntent("$FORK_URL/releases") },
                    AboutLink(
                        CommonsR.drawable.ic_phone_vector,
                        R.string.about_upstream,
                    ) { launchViewIntent("https://github.com/FossifyOrg/Phone") },
                    AboutLink(
                        CommonsR.drawable.ic_question_mark_vector,
                        CommonsR.string.frequently_asked_questions,
                        ::openFaq,
                    ),
                    AboutLink(
                        CommonsR.drawable.ic_article_outline_vector,
                        R.string.about_license,
                    ) { launchViewIntent("$FORK_URL/blob/HEAD/LICENSE") },
                    AboutLink(
                        CommonsR.drawable.ic_info_outline_vector,
                        CommonsR.string.third_party_licences,
                        ::openThirdPartyLicenses,
                    ),
                )
                Scaffold(
                    containerColor = colors.surface,
                    contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    topBar = { AboutTopBar(::finish) },
                ) { contentPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .consumeWindowInsets(contentPadding)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        AboutHeroCard(packageName = packageName)
                        Column(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            links.forEachIndexed { index, link ->
                                AboutLinkRow(
                                    link = link,
                                    first = index == 0,
                                    last = index == links.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openFaq() {
        val faqItems = arrayListOf(
            FAQItem(
                title = R.string.faq_1_title,
                text = R.string.faq_1_text,
            ),
            FAQItem(
                title = R.string.faq_2_title,
                text = R.string.faq_2_text,
            ),
            FAQItem(
                title = R.string.faq_3_title,
                text = R.string.faq_3_text,
            ),
            FAQItem(
                title = CommonsR.string.faq_9_title_commons,
                text = CommonsR.string.faq_9_text_commons,
            ),
        )

        if (resources.getBoolean(CommonsR.bool.is_google_play_build)) {
            faqItems.add(
                FAQItem(
                    title = CommonsR.string.faq_2_title_commons,
                    text = CommonsR.string.faq_2_text_commons,
                ),
            )
            faqItems.add(
                FAQItem(
                    title = CommonsR.string.faq_6_title_commons,
                    text = CommonsR.string.faq_6_text_commons,
                ),
            )
        }

        startActivity(
            Intent(this, FAQActivity::class.java).apply {
                putExtra(APP_ICON_IDS, getAppIconIDs())
                putExtra(APP_LAUNCHER_NAME, getAppLauncherName())
                putExtra(APP_FAQ, faqItems)
            },
        )
    }

    private fun openThirdPartyLicenses() {
        startActivity(
            Intent(this, LicenseActivity::class.java).apply {
                putExtra(APP_ICON_IDS, getAppIconIDs())
                putExtra(APP_LAUNCHER_NAME, getAppLauncherName())
                putExtra(APP_LICENSES, LICENSE_GLIDE)
            },
        )
    }

    private companion object {
        const val FORK_URL = "https://github.com/ch7amada/Phone-Expressive"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutHeroCard(packageName: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = 44.dp,
            topEnd = 20.dp,
            bottomEnd = 44.dp,
            bottomStart = 20.dp,
        ),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = colors.primary,
                contentColor = colors.onPrimary,
            ) {
                Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(
                    CommonsR.string.version_placeholder,
                    BuildConfig.VERSION_NAME,
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.onPrimaryContainer.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = packageName,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutTopBar(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val titleStyle = MaterialTheme.typography.headlineSmallEmphasized
    val titleHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() }
    TopAppBar(
        title = {
            Text(
                text = stringResource(CommonsR.string.about),
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(CommonsR.drawable.ic_arrow_left_vector),
                    contentDescription = stringResource(CommonsR.string.back),
                )
            }
        },
        expandedHeight = maxOf(64.dp, titleHeight + 16.dp),
        windowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            navigationIconContentColor = colors.onSurface,
        ),
    )
}

private data class AboutLink(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val onClick: () -> Unit,
)

@Composable
private fun AboutLinkRow(link: AboutLink, first: Boolean, last: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = connectedRowShape(first = first, last = last),
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = link.onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(link.icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.primary,
            )
            Text(
                text = stringResource(link.label),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Icon(
                painter = painterResource(CommonsR.drawable.ic_chevron_right_vector),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}
