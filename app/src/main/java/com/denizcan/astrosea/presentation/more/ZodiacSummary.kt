package com.denizcan.astrosea.presentation.more

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denizcan.astrosea.R
import com.denizcan.astrosea.presentation.profile.ProfileViewModel
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException

private sealed interface ZodiacResult {
    data object Loading : ZodiacResult
    data class Ready(val signs: ZodiacSigns) : ZodiacResult
    data class Message(@StringRes val text: Int, val retry: Boolean = false) : ZodiacResult
}

@Composable
internal fun ZodiacSummary(viewModel: ProfileViewModel) {
    val profileState = viewModel.profileState
    val profile = profileState.profileData
    val userId = profileState.userId
    val details = remember(profile.birthDate, profile.birthTime, profile.city, profile.country) {
        ZodiacBirthDetails.fromProfile(profile.birthDate, profile.birthTime, profile.city, profile.country)
    }
    val saved = details?.let { profile.zodiac?.matching(it) }
    var attempt by remember(userId, details) { mutableIntStateOf(0) }
    var result by remember(userId, profileState.isLoading, details, attempt) {
        mutableStateOf<ZodiacResult>(ZodiacResult.Loading)
    }

    LaunchedEffect(userId, profileState.isLoading, details, saved, attempt) {
        if (profileState.isLoading || saved != null) return@LaunchedEffect
        if (userId == null || details == null) {
            result = ZodiacResult.Message(R.string.zodiac_profile_needed)
            return@LaunchedEffect
        }

        result = try {
            val signs = viewModel.zodiacFor(userId, details)
            signs?.let(ZodiacResult::Ready) ?: ZodiacResult.Message(R.string.zodiac_time_uncertain)
        } catch (error: CancellationException) {
            throw error
        } catch (error: FirebaseFunctionsException) {
            if (error.code == FirebaseFunctionsException.Code.NOT_FOUND) {
                ZodiacResult.Message(R.string.zodiac_place_unknown)
            } else {
                ZodiacResult.Message(R.string.zodiac_unavailable, retry = true)
            }
        } catch (_: Exception) {
            ZodiacResult.Message(R.string.zodiac_unavailable, retry = true)
        }
    }

    val ready = saved ?: (result as? ZodiacResult.Ready)?.signs
    val gold = Color(0xFFFFD700)
    val signNames = stringArrayResource(R.array.zodiac_sign_names)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.64f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ZodiacColumn("☀", R.string.zodiac_sun, ready?.sun, signNames, gold, Modifier.weight(1f))
                ZodiacColumn("↑", R.string.zodiac_rising, ready?.rising, signNames, gold, Modifier.weight(1f))
                ZodiacColumn("☾", R.string.zodiac_moon, ready?.moon, signNames, gold, Modifier.weight(1f))
            }

            val message = when (val current = result) {
                ZodiacResult.Loading -> ZodiacResult.Message(R.string.zodiac_calculating)
                is ZodiacResult.Ready -> null
                is ZodiacResult.Message -> current
            }
            if (ready == null && message != null) {
                Text(
                    text = stringResource(message.text),
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp),
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
                if (message.retry) {
                    TextButton(onClick = { attempt++ }) {
                        Text(stringResource(R.string.zodiac_retry), color = gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZodiacColumn(
    icon: String,
    @StringRes label: Int,
    sign: ZodiacSign?,
    signNames: Array<String>,
    accent: Color,
    modifier: Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(icon, color = accent, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(label),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily(Font(R.font.cormorantgaramond_semibold)),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp
            ),
            textAlign = TextAlign.Center
        )
        Text(
            sign?.let { signNames[it.ordinal] } ?: "—",
            color = accent,
            fontFamily = FontFamily(Font(R.font.cinzel_regular)),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center
        )
    }
}
