package com.wateera.app.feature.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.BuildConfig
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraScreenScaffold
import com.wateera.app.core.designsystem.WateeraSectionHeader
import com.wateera.app.core.designsystem.WateeraTonalCard
import com.wateera.app.core.locale.LocaleHelper

/**
 * Modular Security, Backup & Ownership sub-screen shell under feature/studio/.
 */
@Composable
fun SecuritySubScreen(
    modifier: Modifier = Modifier
) {
    WateeraScreenScaffold(modifier = modifier) {
        item(key = "security_version_card") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(R.string.studio_tab_security))
                    Text(
                        text = LocaleHelper.ltrIsolate("Wateera v${BuildConfig.VERSION_NAME}"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
