package com.denizcan.astrosea.presentation.general

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.denizcan.astrosea.R
import com.denizcan.astrosea.presentation.components.astroTopBarTitleStyle
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val reportActionSize = 48.dp
private const val maxReportDetailLength = 500

internal enum class ReadingReportReason(@StringRes val label: Int, val wireValue: String) {
    OFFENSIVE(R.string.reading_report_offensive, "offensive"),
    HARMFUL(R.string.reading_report_harmful, "harmful"),
    OTHER(R.string.reading_report_other, "other")
}

@Composable
internal fun readingReportFitsInTopBar(title: String, width: Dp): Boolean {
    val titleWidth = rememberTextMeasurer().measure(
        text = title,
        style = astroTopBarTitleStyle(),
        softWrap = false,
        maxLines = 1
    ).size.width

    // Reserve the same space on both sides so the existing title can stay centered.
    return with(LocalDensity.current) {
        width.roundToPx() >= titleWidth + (reportActionSize * 2).roundToPx()
    }
}

@Composable
internal fun ReadingReportFlag(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(reportActionSize)) {
        Icon(
            painter = painterResource(R.drawable.ic_reading_report),
            contentDescription = stringResource(R.string.reading_report),
            tint = Color(0xFFD4AF37),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun ReadingReportDialog(
    reported: Boolean,
    onReport: suspend (ReadingReportReason, String?) -> Unit,
    onReported: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedReason by rememberSaveable { mutableStateOf<ReadingReportReason?>(null) }
    var detail by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = {
            Text(stringResource(if (reported) R.string.reading_report_sent else R.string.reading_report))
        },
        text = {
            if (!reported) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.reading_report_description))
                    Column(Modifier.selectableGroup()) {
                        ReadingReportReason.entries.forEach { reason ->
                            val selected = reason == selectedReason
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = selected,
                                        enabled = !sending,
                                        role = Role.RadioButton,
                                        onClick = {
                                            selectedReason = reason
                                            error = null
                                        }
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = null, enabled = !sending)
                                Text(stringResource(reason.label))
                            }
                        }
                    }
                    if (selectedReason == ReadingReportReason.OTHER) {
                        OutlinedTextField(
                            value = detail,
                            onValueChange = {
                                detail = it.take(maxReportDetailLength)
                                error = null
                            },
                            label = { Text(stringResource(R.string.reading_report_detail)) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            enabled = !sending
                        )
                    }
                    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            if (reported) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_close)) }
            } else {
                val reason = selectedReason
                TextButton(
                    enabled = !sending && reason != null && (reason != ReadingReportReason.OTHER || detail.isNotBlank()),
                    onClick = {
                        if (reason != null) {
                            sending = true
                            error = null
                            scope.launch {
                                try {
                                    onReport(reason, detail.trim().takeIf { reason == ReadingReportReason.OTHER })
                                    onReported()
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    error = if ((exception as? FirebaseFunctionsException)?.code ==
                                        FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED
                                    ) R.string.reading_report_limit else R.string.reading_report_failed
                                } finally {
                                    sending = false
                                }
                            }
                        }
                    }
                ) {
                    Text(stringResource(if (sending) R.string.reading_report_sending else R.string.reading_report_send))
                }
            }
        },
        dismissButton = {
            if (!reported) {
                TextButton(onClick = onDismiss, enabled = !sending) {
                    Text(stringResource(R.string.reading_report_cancel))
                }
            }
        }
    )
}
