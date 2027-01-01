package com.mizan.bulldm.ui.screens.about

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mizan.bulldm.BuildConfig
import com.mizan.bulldm.R
import com.mizan.bulldm.ui.components.BullAlertDialog
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals

private data class LibraryLicense(
    val name: String,
    val license: String,
    val assetFile: String? = null,
)

private val AppLibraries = listOf(
    LibraryLicense("AndroidX Activity Compose", "Apache-2.0"),
    LibraryLicense("AndroidX Compose BOM & UI", "Apache-2.0"),
    LibraryLicense("AndroidX Compose Material 3", "Apache-2.0"),
    LibraryLicense("AndroidX Compose Material 3 Adaptive", "Apache-2.0"),
    LibraryLicense("AndroidX Core KTX", "Apache-2.0"),
    LibraryLicense("AndroidX Core SplashScreen", "Apache-2.0"),
    LibraryLicense("AndroidX DataStore Preferences", "Apache-2.0"),
    LibraryLicense("AndroidX Graphics Shapes", "Apache-2.0"),
    LibraryLicense("AndroidX Hilt Lifecycle ViewModel Compose", "Apache-2.0"),
    LibraryLicense("AndroidX Lifecycle", "Apache-2.0"),
    LibraryLicense("AndroidX Navigation Compose", "Apache-2.0"),
    LibraryLicense("AndroidX Room", "Apache-2.0"),
    LibraryLicense("Apache Commons Net", "Apache-2.0"),
    LibraryLicense("Dagger Hilt", "Apache-2.0"),
    LibraryLicense("IBM Plex Sans", "SIL OFL 1.1", "licenses/OFL-IBMPlexSans.txt"),
    LibraryLicense("Kotlin Coroutines", "Apache-2.0"),
    LibraryLicense("Kotlinx Serialization", "Apache-2.0"),
    LibraryLicense("jsoup", "MIT"),
    LibraryLicense("libtorrent4j", "MIT"),
    LibraryLicense("OkHttp", "Apache-2.0"),
    LibraryLicense("Plus Jakarta Sans", "SIL OFL 1.1", "licenses/OFL-PlusJakartaSans.txt"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBullHaptics()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    val backSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.perform(BullHapticEvent.Tap)
                            onBack()
                        },
                        interactionSource = backSource,
                        modifier = Modifier.pressScale(backSource),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_up),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.Space16, vertical = Dimens.Space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space24),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                    ) {
                        Text(
                            text = stringResource(R.string.about_app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.about_version,
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE,
                            ),
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(Dimens.Space4))
                        Text(
                            text = stringResource(R.string.about_made_by),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.about_libraries_header),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space8),
                )

                val context = LocalContext.current
                var selectedLicense by remember { mutableStateOf<Pair<String, String>?>(null) }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppLibraries.forEachIndexed { index, item ->
                            val rowModifier = if (item.assetFile != null) {
                                val rowSource = remember { MutableInteractionSource() }
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(rowSource)
                                    .clickable(
                                        interactionSource = rowSource,
                                        indication = LocalIndication.current,
                                    ) {
                                        haptics.perform(BullHapticEvent.Tap)
                                        val text = runCatching {
                                            context.assets.open(item.assetFile)
                                                .bufferedReader()
                                                .use { it.readText() }
                                        }.getOrNull()
                                        if (text != null) {
                                            selectedLicense = item.name to text
                                        }
                                    }
                                    .padding(
                                        horizontal = Dimens.Space16,
                                        vertical = Dimens.Space12,
                                    )
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = Dimens.Space16,
                                        vertical = Dimens.Space12,
                                    )
                            }
                            Row(
                                modifier = rowModifier,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = Dimens.Space12),
                                )
                                Text(
                                    text = item.license,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (index < AppLibraries.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(horizontal = Dimens.Space16),
                                )
                            }
                        }
                    }
                }

                selectedLicense?.let { (title, licenseText) ->
                    BullAlertDialog(
                        onDismissRequest = { selectedLicense = null },
                        title = { Text(title) },
                        text = {
                            Text(
                                text = licenseText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                            )
                        },
                        confirmButton = {
                            val okSource = remember { MutableInteractionSource() }
                            TextButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    selectedLicense = null
                                },
                                interactionSource = okSource,
                                modifier = Modifier.pressScale(okSource),
                            ) {
                                Text(stringResource(R.string.action_ok))
                            }
                        },
                    )
                }
            }
        }
    }
}
