package com.denizcan.astrosea.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.denizcan.astrosea.R
import com.denizcan.astrosea.util.PrivacyPreferences

@Composable
fun PrivacyChoices() {
    val context = LocalContext.current
    var analytics by remember { mutableStateOf(PrivacyPreferences.analyticsEnabled(context)) }
    var promotions by remember { mutableStateOf(PrivacyPreferences.promotionsEnabled(context)) }
    Card(colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f))) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.privacy_choices_title), color = Color.White)
            PrivacyChoiceRow(R.string.privacy_analytics_title, R.string.privacy_analytics_description, analytics) {
                PrivacyPreferences.setAnalyticsEnabled(context, it)
                analytics = it
            }
            PrivacyChoiceRow(R.string.privacy_promotions_title, R.string.privacy_promotions_description, promotions) {
                PrivacyPreferences.setPromotionsEnabled(context, it)
                promotions = it
            }
            Text(stringResource(R.string.privacy_choices_saved), color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PrivacyChoiceRow(title: Int, description: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(stringResource(title), color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(description), color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall)
        }
        val label = stringResource(title)
        Switch(checked = checked, onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = label })
    }
}
