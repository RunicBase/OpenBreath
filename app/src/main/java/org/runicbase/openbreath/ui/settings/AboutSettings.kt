package org.runicbase.openbreath.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.runicbase.openbreath.R

private const val REPOSITORY_URL = "https://github.com/RunicBase/OpenBreath"

@Composable
internal fun AboutMenu(
    onBack: () -> Unit,
    onOpenLicense: () -> Unit,
    onOpenThirdPartyLicenses: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionName = remember(context) { context.appVersionName() }

    SubpageHeader(stringResource(R.string.about_openbreath), onBack)
    Text(
        text = stringResource(R.string.about_description),
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    SettingsListItem(
        icon = R.drawable.ic_info_outline,
        title = stringResource(R.string.app_version),
        subtitle = versionName.orEmpty()
    )
    SettingsListItem(
        icon = R.drawable.ic_person_outline,
        title = stringResource(R.string.author),
        subtitle = stringResource(R.string.author_name)
    )
    SettingsListItem(
        icon = R.drawable.ic_balance_outline,
        title = stringResource(R.string.license),
        subtitle = stringResource(R.string.mit_license),
        onClick = onOpenLicense
    )
    SettingsListItem(
        icon = R.drawable.ic_document_outline,
        title = stringResource(R.string.third_party_licenses),
        onClick = onOpenThirdPartyLicenses
    )
    SettingsListItem(
        icon = R.drawable.ic_external_link,
        title = stringResource(R.string.github),
        onClick = {
            try {
                uriHandler.openUri(REPOSITORY_URL)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, REPOSITORY_URL, Toast.LENGTH_LONG).show()
            }
        }
    )
}

@Composable
internal fun LicenseMenu(thirdParty: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val title = if (thirdParty) R.string.third_party_licenses else R.string.license
    // The official text is hard-wrapped; join each paragraph so it reflows on narrow screens.
    val paragraphs = remember(context, thirdParty) {
        val stream = if (thirdParty) {
            context.assets.open("THIRD_PARTY_NOTICES.txt")
        } else {
            context.resources.openRawResource(R.raw.license)
        }
        stream.bufferedReader().use { it.readText() }
            .trim()
            .split(Regex("""\r?\n\s*\r?\n"""))
            .map { it.lines().joinToString(" ") { line -> line.trim() } }
    }

    SubpageHeader(stringResource(title), onBack)
    LicenseText(paragraphs)
}

@Composable
private fun LicenseText(paragraphs: List<String>) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        paragraphs.forEach { paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun Context.appVersionName(): String? {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    return info.versionName
}
