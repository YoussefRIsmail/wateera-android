package com.wateera.app.system

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.wateera.app.R
import com.wateera.app.core.theme.WateeraTheme
import com.wateera.app.feature.today.TodayViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

class QuickTaskTileService : TileService() {
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, QuickAddActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(this, 1001, intent, PendingIntent.FLAG_IMMUTABLE)
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

@AndroidEntryPoint
class QuickAddActivity : AppCompatActivity() {
    private val viewModel: TodayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            var text by remember { mutableStateOf("") }
            var saving by remember { mutableStateOf(false) }
            WateeraTheme(prefs = prefs) {
                Dialog(onDismissRequest = { if (!saving) finish() }) {
                    Card(shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Text(stringResource(R.string.tile_quick_task), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.quick_add_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    enabled = !saving,
                                    onClick = { finish() }
                                ) { Text(stringResource(R.string.common_cancel)) }
                                Button(
                                    enabled = text.isNotBlank() && !saving,
                                    onClick = {
                                        saving = true
                                        lifecycleScope.launch {
                                            viewModel.addTaskFromNlpAndAwait(text)
                                            finish()
                                        }
                                    }
                                ) { Text(stringResource(R.string.common_save)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
