package com.er.forever.core.update

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.network.dto.AppVersionDto
import kotlinx.coroutines.launch

@Composable
fun UpdateDialog(
    version: AppVersionDto,
    updateManager: UpdateManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {
            if (!version.force && !isDownloading) onDismiss()
        },
        title = {
            Text(String.format(s.newVersionFoundFmt, version.versionName))
        },
        text = {
            val maxChangelogHeight = (LocalConfiguration.current.screenHeightDp * 0.50f).dp.coerceIn(320.dp, 440.dp)
            val scrollState = rememberScrollState()
            val dialogBg = AlertDialogDefaults.containerColor
            val scrollbarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxChangelogHeight)
                        .drawWithContent {
                            drawContent()
                            val maxScroll = scrollState.maxValue
                            if (maxScroll > 0) {
                                val viewportH = size.height
                                val totalH = viewportH + maxScroll.toFloat()
                                val barWidth = 3.dp.toPx()
                                val barX = size.width - barWidth
                                val thumbH = ((viewportH / totalH) * viewportH).coerceAtLeast(24.dp.toPx())
                                val thumbY = (scrollState.value.toFloat() / maxScroll.toFloat()) * (viewportH - thumbH)
                                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(barX, 0f),
                                    size = Size(barWidth, viewportH),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    color = scrollbarColor,
                                    topLeft = Offset(barX, thumbY),
                                    size = Size(barWidth, thumbH),
                                    cornerRadius = radius
                                )
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(end = if (scrollState.maxValue > 0) 10.dp else 0.dp)
                    ) {
                        Text(
                            text = version.changelog.ifBlank { "包含体验优化与问题修复，建议更新。" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = if (scrollState.maxValue > 0) 16.dp else 0.dp)
                        )
                    }
                    if (scrollState.canScrollForward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(end = 10.dp)
                                .height(36.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, dialogBg)
                                    )
                                )
                        )
                    }
                }
                if (scrollState.canScrollForward) {
                    Text(
                        text = "↓ 向下滑动查看更多",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "正在下载 ${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDownloading,
                onClick = {
                    errorText = null
                    isDownloading = true
                    progress = 0f
                    scope.launch {
                        updateManager.downloadApk(version.apkUrl) { p ->
                            progress = p
                        }.onSuccess { file ->
                            isDownloading = false
                            updateManager.installApk(file)
                            if (!version.force) onDismiss()
                        }.onFailure { err ->
                            isDownloading = false
                            errorText = err.message ?: "下载失败，请稍后重试"
                        }
                    }
                }
            ) {
                Text(if (isDownloading) s.loading else s.updateNow)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://er.mygo.icu"))
                            )
                        }
                    }
                ) {
                    Text(s.manualDownload)
                }
                if (!version.force && !isDownloading) {
                    TextButton(onClick = onDismiss) {
                        Text("稍后再说")
                    }
                }
            }
        }
    )
}
