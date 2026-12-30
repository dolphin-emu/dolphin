// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.dolphinemu.dolphinemu.BuildConfig
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme

@Composable
fun AboutSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val wark = stringResource(R.string.wark)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DolphinTheme.scaffoldPadding),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DolphinTheme.scaffoldPadding)
                .padding(bottom = DolphinTheme.scaffoldPadding),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_dolphin),
                contentDescription = stringResource(R.string.about_dolphin_image),
                modifier = Modifier
                    .size(132.dp)
                    .combinedClickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {},
                        onLongClick = {
                            Toast.makeText(context, wark, Toast.LENGTH_SHORT).show()
                        },
                    ),
            )
            Text(
                text = stringResource(R.string.about_dolphin),
                style = MaterialTheme.typography.displayLarge,
            )
            SelectionContainer {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DolphinTheme.scaffoldPadding),
                ) {
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.about_branch, BuildConfig.BRANCH),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.about_revision, BuildConfig.GIT_HASH),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                text = stringResource(R.string.about_dolphin_description),
                textAlign = TextAlign.Center,
            )
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                AboutLink(R.string.about_website_label, "https://dolphin-emu.org/")
                VerticalDivider()
                AboutLink(R.string.about_github_label, "https://github.com/dolphin-emu/dolphin")
                VerticalDivider()
                AboutLink(R.string.about_support_label, "https://forums.dolphin-emu.org/")
            }
        }
    }
}

@Composable
private fun AboutLink(@StringRes label: Int, url: String) {
    val uriHandler = LocalUriHandler.current

    TextButton(
        onClick = { uriHandler.openUri(url) },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(label))
    }
}
