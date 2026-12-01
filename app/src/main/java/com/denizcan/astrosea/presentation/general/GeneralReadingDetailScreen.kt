package com.denizcan.astrosea.presentation.general

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.denizcan.astrosea.util.rememberResourcePainter as painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denizcan.astrosea.R
import com.denizcan.astrosea.util.AppAnalytics
import com.denizcan.astrosea.ads.AdConfig
import com.denizcan.astrosea.ads.AdRightsManager
import com.denizcan.astrosea.ads.RewardedAdManager
import com.denizcan.astrosea.billing.BillingConfig
import com.denizcan.astrosea.billing.BillingManager
import com.denizcan.astrosea.presentation.components.AstroTopBar
import com.denizcan.astrosea.presentation.home.DailyTarotViewModel
import com.denizcan.astrosea.presentation.profile.ProfileViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight

// Varsayılan yorum oluşturma fonksiyonu
fun generateDefaultInterpretation(
    context: Context,
    readingType: String,
    drawnCards: List<ReadingCardState>,
    readingInfo: ReadingInfo
): String {
    val revealedCards = drawnCards.filter { it.isRevealed }
    return if (revealedCards.isNotEmpty()) {
        val interpretation = StringBuilder()
        interpretation.append(context.getString(R.string.fallback_interp_title, com.denizcan.astrosea.util.ReadingTexts.displayName(context, readingType)))
        interpretation.append("\n\n")
        
        // Eski format kullan (fallback)
        revealedCards.forEachIndexed { index, cardState ->
            val meaning = readingInfo.cardMeanings.getOrNull(index)
                ?: context.getString(R.string.fallback_card_n, index + 1)
            val cardName = cardState.card?.displayName()
                ?: context.getString(R.string.fallback_unknown_card)
            val cardMeaning = cardState.card?.displayMeaning(context)
                ?: context.getString(R.string.fallback_card_uninterpreted)
            
            interpretation.append("$meaning: $cardName\n")
            interpretation.append("$cardMeaning\n\n")
        }
        
        interpretation.append(context.getString(R.string.fallback_overall_heading))
        interpretation.append("\n")
        interpretation.append(context.getString(R.string.fallback_overall_body))
        interpretation.append("\n\n")
        
        interpretation.toString()
    } else {
        context.getString(R.string.fallback_no_cards)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralReadingDetailScreen(
    readingType: String,
    onNavigateBack: () -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    onNavigateToPremium: () -> Unit = {},  // Premium ekranına yönlendirme
    onReadingViewed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Premium kontrol için ProfileViewModel
    val profileViewModel: ProfileViewModel = viewModel()
    val viewModel: GeneralReadingViewModel = viewModel(
        key = "GeneralReadingViewModel_$readingType",
        factory = GeneralReadingViewModel.Factory(context)
    )
    
    // Günlük açılım için DailyTarotViewModel'i al
    val dailyTarotViewModel: DailyTarotViewModel = viewModel(
        key = "DailyTarotViewModel",
        factory = DailyTarotViewModel.Factory(context)
    )
    
    // Ekran durumları - rememberSaveable: kart detayına gidip geri dönünce ekran durumu korunsun
    var currentScreen by rememberSaveable { mutableStateOf("detail") } // "detail", "loading", "interpretation"
    
    // Premium dialog state
    var showPremiumDialog by remember { mutableStateOf(false) }
    // Günlük reklam hakkı bittiği için mi premium dialog gösteriliyor
    var adLimitReached by remember { mutableStateOf(false) }
    // Reklam izle dialogu state
    var showAdDialog by remember { mutableStateOf(false) }
    var remainingAdUnlocks by remember { mutableStateOf(0) }
    var isAdShowing by remember { mutableStateOf(false) }
    var adErrorMessage by remember { mutableStateOf<String?>(null) }
    
    // Reklam yöneticileri
    val rewardedAdManager = remember { RewardedAdManager(context) }
    val adRightsManager = remember { AdRightsManager() }
    // Load an ad only after verified free access chooses the ad-unlock path.
    var isOpeningReading by remember { mutableStateOf(false) }
    
    // Günlük açılım mı kontrolü
    val isDailyReading = readingType.trim() == "GÜNLÜK AÇILIM"
    var spreadOpenedLogged by rememberSaveable(readingType) { mutableStateOf(false) }
    
    // Profil durumu (anlık kontrolden sonra güncellenir)
    val profileState = profileViewModel.profileState
    
    // Sayfa yüklendiğinde state'i yükle - kart çekmek herkese açık,
    // yorum reklam/premium ile açılır
    LaunchedEffect(readingType) {
        if (!spreadOpenedLogged) {
            AppAnalytics.log(context, "spread_opened", "spread_id" to AppAnalytics.spreadId(readingType))
            spreadOpenedLogged = true
        }
        if (isDailyReading) {
            Log.d("GeneralReadingDetailScreen", "Günlük açılım için DailyTarotViewModel set ediliyor")
            viewModel.setDailyTarotViewModel(dailyTarotViewModel)
        }
        viewModel.loadReadingState(readingType)
    }
    
    val slots = com.denizcan.astrosea.util.ReadingTexts.slotNames(readingType)
    val readingInfo = remember(readingType, slots) {
        getReadingInfo(readingType).copy(cardMeanings = slots)
    }
    
    when (currentScreen) {
        "loading" -> {
            LoadingScreen(
                viewModel = viewModel,
                onLoadingComplete = {
                    currentScreen = "interpretation"
                }
            )
        }
        "interpretation" -> {
            GeneralReadingInterpretationScreen(
                readingType = readingType,
                onReadingViewed = onReadingViewed,
                onNavigateBack = {
                    currentScreen = "detail"
                },
                onNavigateToCardDetail = onNavigateToCardDetail
            )
        }
        else -> {
            // Ana detay ekranı
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.acilimlararkaplan),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                Scaffold(
                    topBar = {
                        AstroTopBar(
                            title = com.denizcan.astrosea.util.ReadingTexts.displayName(readingType),
                            onBackClick = onNavigateBack
                        )
                    },
                    containerColor = Color.Transparent
                ) { paddingValues ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Çerçeve ve Kartlar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.98f)
                                .weight(6.5f),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.acilimlarsayfasitak),
                                contentDescription = stringResource(R.string.cd_frame),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds
                            )

                            // Kartların yerleşeceği alan
                            var parentContainerSize by remember { mutableStateOf(IntSize.Zero) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onGloballyPositioned { coordinates ->
                                        parentContainerSize = coordinates.size
                                    }
                            ) {
                                CardLayoutContainer(
                                    readingInfo = readingInfo,
                                    drawnCardMap = viewModel.drawnCards.associateBy { it.index },
                                    onDrawCard = { index ->
                                        viewModel.drawCardForPosition(readingType, index)
                                    },
                                    onNavigateToCardDetail = onNavigateToCardDetail,
                                    parentSize = parentContainerSize
                                )
                            }
                        }
                        
                        // Kart Anlamları ve Butonlar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .weight(3.5f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Kart Anlamları - Her zaman görünür
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                itemsIndexed(readingInfo.cardMeanings) { index, meaning ->
                                    val card = viewModel.drawnCards.find { it.index == index }?.card
                                    val isCardDrawn = card != null
                                    val isCardRevealed = card != null && viewModel.drawnCards.find { it.index == index }?.isRevealed == true
                                    
                                    // Günlük açılım için özel mantık: kart açılmışsa ismini göster, açılmamışsa sadece anlamı göster
                                    val displayText = if (readingType.trim() == "GÜNLÜK AÇILIM") {
                                        if (isCardRevealed) {
            "${index + 1}. $meaning: ${card?.displayName() ?: ""}"
                                        } else {
                                            "${index + 1}. $meaning"
                                        }
                                    } else {
                                        // Diğer açılımlar için normal mantık
                                        "${index + 1}. $meaning: ${card?.displayName() ?: "..."}"
                                    }
                                    
                                    MeaningCard(
                                        text = displayText,
                                        onClick = { 
                                            if (isCardDrawn && isCardRevealed) {
                                                onNavigateToCardDetail(card.id)
                                            } else {
                                                // Kart henüz çekilmemişse veya açılmamışsa, tıklandığında çek
                                                viewModel.drawCardForPosition(readingType, index)
                                                // Günlük açılım için ek state güncellemesi kaldırıldı
                                            }
                                        },
                                        isSelected = isCardRevealed,
                                        enabled = true
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))

                            val allCardsRevealed = viewModel.drawnCards.count { it.isRevealed } == readingInfo.cardCount
                            // Yeniden Çek ve Yorumunu Gör Butonları - Yan yana
                            val isDailyReading = readingType.trim() == "GÜNLÜK AÇILIM"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Yeniden Çek Butonu
                                Button(
                                    onClick = { viewModel.resetAndDrawNew(readingType) },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isDailyReading && !isOpeningReading && !viewModel.isGeneratingReading,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDailyReading) Color.Gray.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.6f)
                                    ),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = if (isDailyReading) androidx.compose.ui.res.stringResource(R.string.btn_daily_once) else androidx.compose.ui.res.stringResource(R.string.btn_redraw),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        color = if (isDailyReading) Color.Gray else Color.White,
                                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                                        fontSize = 16.sp
                                    )
                                }
                                
                                // Yorumunu Gör Butonu
                                Button(
                                    onClick = { 
                                        if (isOpeningReading) return@Button
                                        isOpeningReading = true
                                        scope.launch {
                                            try {
                                                val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                                Log.d("GeneralReadingDetailScreen", "Yorumu Gör tıklandı")
                                                
                                                if (userId == null) {
                                                    Log.e("GeneralReadingDetailScreen", "userId null! Premium dialog gösteriliyor")
                                                    adLimitReached = false
                                                    showPremiumDialog = true
                                                    return@launch
                                                }
                                                
                                                // Bu açılım için yorum zaten üretilmişse (reklam/premium ile
                                                // daha önce açılmış) doğrudan göster - tekrar hak istemez
                                                if (viewModel.restoreSavedReading(readingType)) {
                                                    currentScreen = "interpretation"
                                                    return@launch
                                                }
                                                
                                                val membership = com.denizcan.astrosea.billing.MembershipRepository.refresh()
                                                if (membership.hasAccess) {
                                                    viewModel.generateReading(readingType, AdConfig.PREMIUM_INTERPRETATION_DELAY_MILLIS)
                                                    currentScreen = "interpretation"
                                                } else {
                                                    val remaining = adRightsManager.getRemainingUnlocks()
                                                    if (remaining > 0) {
                                                        rewardedAdManager.preload()
                                                        remainingAdUnlocks = remaining
                                                        adErrorMessage = null
                                                        showAdDialog = true
                                                    } else {
                                                        adLimitReached = true
                                                        showPremiumDialog = true
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                Log.e("GeneralReadingDetailScreen", "Yorum akışı hatası", e)
                                                android.widget.Toast.makeText(context, context.getString(R.string.membership_unavailable), android.widget.Toast.LENGTH_LONG).show()
                                            } finally {
                                                isOpeningReading = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isOpeningReading && !viewModel.isGeneratingReading && allCardsRevealed,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (allCardsRevealed) 
                                            Color.Black.copy(alpha = 0.6f) 
                                        else 
                                            Color.Gray.copy(alpha = 0.3f)
                                    ),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = stringResource(
                                            when {
                                                allCardsRevealed -> R.string.btn_see_interpretation
                                                readingInfo.cardCount == 1 -> R.string.btn_open_card
                                                else -> R.string.btn_open_all_cards
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        color = if (allCardsRevealed) Color.White else Color.Gray,
                                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Reklam İzle Dialogu - ücretsiz kullanıcı, günlük hakkı varsa
    if (showAdDialog) {
        AlertDialog(
            onDismissRequest = { if (!isAdShowing) showAdDialog = false },
            containerColor = Color(0xFF1A2236),
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.ad_dialog_title),
                    color = Color(0xFFD4AF37),
                    fontFamily = FontFamily(Font(R.font.cinzel_bold)),
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.ad_dialog_text, remainingAdUnlocks, AdConfig.DAILY_AD_UNLOCK_LIMIT),
                        color = Color.White.copy(alpha = 0.9f),
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                    if (isAdShowing) {
                        Spacer(modifier = Modifier.height(12.dp))
                        CircularProgressIndicator(color = Color(0xFFD4AF37), modifier = Modifier.size(28.dp))
                    }
                    adErrorMessage?.let { message ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = message,
                            color = Color(0xFFFFB4AB),
                            fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val activity = context as? android.app.Activity ?: return@Button
                        isAdShowing = true
                        adErrorMessage = null
                        rewardedAdManager.show(
                            activity = activity,
                            onRewarded = {
                                scope.launch {
                                    viewModel.generateReading(
                                        readingType,
                                        AdConfig.AD_INTERPRETATION_DELAY_MILLIS
                                    ) { success ->
                                        scope.launch {
                                            isAdShowing = false
                                            if (success) {
                                                val consumed = adRightsManager.consumeUnlock()
                                                showAdDialog = false
                                                if (!consumed) {
                                                    Log.w(
                                                        "GeneralReadingDetailScreen",
                                                        "Reklam hakkı kaydedilemedi; hazırlanmış yorum yine de kullanıcıya gösteriliyor"
                                                    )
                                                }
                                                currentScreen = "interpretation"
                                            } else {
                                                adErrorMessage = context.getString(R.string.ad_interpretation_failed)
                                            }
                                        }
                                    }
                                }
                            },
                            onFailed = {
                                isAdShowing = false
                                Log.w("GeneralReadingDetailScreen", "Reklam gösterilemedi")
                                adErrorMessage = context.getString(R.string.ad_not_available)
                            }
                        )
                    },
                    enabled = !isAdShowing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isAdShowing) androidx.compose.ui.res.stringResource(R.string.btn_loading) else androidx.compose.ui.res.stringResource(R.string.btn_watch_ad),
                        color = Color.Black,
                        fontFamily = FontFamily(Font(R.font.cinzel_bold)),
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAdDialog = false
                        onNavigateToPremium()
                    },
                    enabled = !isAdShowing
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.btn_premium_instead),
                        color = Color(0xFFD4AF37).copy(alpha = 0.8f),
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                        fontSize = 14.sp
                    )
                }
            }
        )
    }
    
    // Premium Dialog
    if (showPremiumDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumDialog = false },
            containerColor = Color(0xFF1A2236),
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.premium_dialog_title),
                    color = Color(0xFFD4AF37),
                    fontFamily = FontFamily(Font(R.font.cinzel_bold)),
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (adLimitReached) androidx.compose.ui.res.stringResource(R.string.premium_limit_title) else androidx.compose.ui.res.stringResource(R.string.premium_ai_title),
                        color = Color.White,
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_bold)),
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (adLimitReached) 
                            androidx.compose.ui.res.stringResource(R.string.premium_limit_text, AdConfig.DAILY_AD_UNLOCK_LIMIT)
                        else 
                            androidx.compose.ui.res.stringResource(R.string.premium_ai_text),
                        color = Color.White.copy(alpha = 0.9f),
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPremiumDialog = false
                        onNavigateToPremium()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD4AF37)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.btn_go_premium),
                        color = Color.Black,
                        fontFamily = FontFamily(Font(R.font.cinzel_bold)),
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPremiumDialog = false }
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.btn_later),
                        color = Color.White.copy(alpha = 0.7f),
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                        fontSize = 14.sp
                    )
                }
            }
        )
    }
}

@Composable
fun GeneralReadingInterpretationScreen(
    readingType: String,
    onNavigateBack: () -> Unit,
    onNavigateToCardDetail: (String) -> Unit = {},
    onReadingViewed: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: GeneralReadingViewModel = viewModel(
        key = "GeneralReadingViewModel_$readingType",
        factory = GeneralReadingViewModel.Factory(context)
    )
    
    // Günlük açılım için DailyTarotViewModel'i al
    val dailyTarotViewModel: DailyTarotViewModel = viewModel(
        key = "DailyTarotViewModel",
        factory = DailyTarotViewModel.Factory(context)
    )
    
    LaunchedEffect(readingType) {
        if (readingType.trim() == "GÜNLÜK AÇILIM") {
            viewModel.setDailyTarotViewModel(dailyTarotViewModel)
            // DailyTarotViewModel set edildikten sonra state'i yükle
            delay(200)
        }
        viewModel.loadReadingState(readingType)
    }
    
    val slots = com.denizcan.astrosea.util.ReadingTexts.slotNames(readingType)
    val readingInfo = remember(readingType, slots) {
        getReadingInfo(readingType).copy(cardMeanings = slots)
    }
    
    // Gemini yorumunu göster; yüklenirken fallback gösterme
    val isWaitingForReading = viewModel.isGeneratingReading ||
        (viewModel.generatedReading == null && viewModel.readingError == null)

    val displayInterpretation = remember(
        viewModel.generatedReading,
        viewModel.readingError,
        viewModel.drawnCards,
        readingInfo
    ) {
        when {
            viewModel.readingError != null -> {
                "${context.getString(R.string.fallback_error_prefix, viewModel.readingError)}\n\n" +
                    context.getString(R.string.fallback_showing_default) +
                    generateDefaultInterpretation(context, readingType, viewModel.drawnCards, readingInfo)
            }
            viewModel.generatedReading != null -> viewModel.generatedReading!!
            else -> ""
        }
    }
    
    val presentation = remember(displayInterpretation, viewModel.readingError) {
        com.denizcan.astrosea.util.readingPresentation(displayInterpretation, allowCollapse = viewModel.readingError == null)
    }
    var detailsExpanded by androidx.compose.runtime.saveable.rememberSaveable(readingType, displayInterpretation) {
        mutableStateOf(false)
    }
    val visibleBlocks = remember(presentation, detailsExpanded) {
        if (detailsExpanded) presentation.overview + presentation.details else presentation.overview
    }
    val readingListState = androidx.compose.foundation.lazy.rememberLazyListState()
    var readingViewedLogged by rememberSaveable(readingType, displayInterpretation) { mutableStateOf(false) }
    val presentationScope = rememberCoroutineScope()
    val readyAt = viewModel.interpretationReadyAt
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(readyAt) {
        while (readyAt != null && System.currentTimeMillis() < readyAt) {
            delay(400)
            now = System.currentTimeMillis()
        }
        now = System.currentTimeMillis()
    }
    val showLoading = (readyAt != null && now < readyAt) || isWaitingForReading
    val reportableReading = viewModel.generatedReading
        ?.takeIf { !showLoading && viewModel.readingError == null && it.isNotBlank() }
    val title = com.denizcan.astrosea.util.ReadingTexts.displayName(readingType)
    var reportDialogOpen by rememberSaveable(readingType, reportableReading) { mutableStateOf(false) }
    var reportSent by rememberSaveable(readingType, reportableReading) { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showReportFlag = reportableReading != null && readingReportFitsInTopBar(title, maxWidth)
        Image(
            painter = painterResource(id = R.drawable.acilimlararkaplan),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        Scaffold(
            topBar = {
                AstroTopBar(
                    title = title,
                    onBackClick = onNavigateBack,
                    actions = {
                        if (showReportFlag) ReadingReportFlag { reportDialogOpen = true }
                    }
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            val latestOnReadingViewed by rememberUpdatedState(onReadingViewed)
            LaunchedEffect(showLoading, viewModel.generatedReading, viewModel.readingError) {
                if (!showLoading && viewModel.readingError == null && !viewModel.generatedReading.isNullOrBlank()) {
                    if (!readingViewedLogged) {
                        AppAnalytics.log(context, "reading_viewed", "spread_id" to AppAnalytics.spreadId(readingType))
                        readingViewedLogged = true
                    }
                    latestOnReadingViewed()
                }
            }

            BoxWithConstraints(Modifier.fillMaxSize().padding(paddingValues)) {
                // Preserve the initial card area, but let it scroll away with the reading.
                val frameHeight = maxHeight * 0.65f
                LazyColumn(
                    state = readingListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(key = "cards") {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.98f).height(frameHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.acilimlarsayfasitak),
                                contentDescription = stringResource(R.string.cd_frame),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds
                            )
                            var parentContainerSize by remember { mutableStateOf(IntSize.Zero) }
                            Box(
                                modifier = Modifier.fillMaxSize().onGloballyPositioned {
                                    parentContainerSize = it.size
                                }
                            ) {
                                val revealedCards = viewModel.drawnCards.filter { it.isRevealed }
                                CardLayoutContainer(
                                    readingInfo = readingInfo,
                                    drawnCardMap = revealedCards.associateBy { it.index },
                                    onDrawCard = { /* Cards are already revealed. */ },
                                    onNavigateToCardDetail = onNavigateToCardDetail,
                                    parentSize = parentContainerSize,
                                    forceRevealed = true
                                )
                            }
                        }
                    }
                    item(key = "reading-gap") { Spacer(Modifier.height(12.dp)) }
                    if (showLoading) {
                        item(key = "loading") {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFFD4AF37),
                                        modifier = Modifier.size(36.dp),
                                        strokeWidth = 3.dp
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.preparing_title),
                                        color = Color(0xFFD4AF37),
                                        fontFamily = FontFamily(Font(R.font.cinzel_bold)),
                                        fontSize = 20.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.preparing_desc),
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                                        fontSize = 15.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        // One page-level scroller; paragraphs stay lazy even for very long readings.
                        itemsIndexed(visibleBlocks, key = { index, _ -> "paragraph-$index" }) { index, block ->
                            val first = index == 0
                            val last = index == visibleBlocks.lastIndex && !presentation.hasDetails
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(
                                    topStart = if (first) 8.dp else 0.dp,
                                    topEnd = if (first) 8.dp else 0.dp,
                                    bottomStart = if (last) 8.dp else 0.dp,
                                    bottomEnd = if (last) 8.dp else 0.dp
                                )
                            ) {
                                Text(
                                    text = block.text,
                                    modifier = Modifier.padding(
                                        start = 16.dp, end = 16.dp,
                                        top = if (first) 16.dp else 4.dp,
                                        bottom = if (last) 16.dp else 4.dp
                                    ),
                                    color = if (block.isHeading) Color(0xFFD4AF37) else Color.White,
                                    fontFamily = FontFamily(Font(if (block.isHeading) R.font.cinzel_bold else R.font.cormorantgaramond_regular)),
                                    fontSize = if (block.isHeading) 20.sp else 18.sp,
                                    lineHeight = 28.sp,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                        if (presentation.hasDetails) {
                            item(key = "reading-toggle") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(if (detailsExpanded) R.string.reading_hide_details else R.string.reading_show_details),
                                        modifier = Modifier
                                            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                                val collapsing = detailsExpanded
                                                if (!collapsing) {
                                                    AppAnalytics.log(context, "reading_details_opened", "spread_id" to AppAnalytics.spreadId(readingType))
                                                }
                                                detailsExpanded = !detailsExpanded
                                                if (collapsing) presentationScope.launch {
                                                    // Cards and spacing occupy the first two items.
                                                    readingListState.scrollToItem(2)
                                                }
                                            }
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        color = Color(0xFFD4AF37),
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                        if (reportableReading != null && !showReportFlag) {
                            // A long title keeps its full space. The fallback follows all existing content.
                            item(key = "report-reading") {
                                TextButton(onClick = { reportDialogOpen = true }) {
                                    Text(stringResource(R.string.reading_report), color = Color(0xFFD4AF37))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (reportableReading != null && reportDialogOpen) {
            ReadingReportDialog(
                reported = reportSent,
                onReport = { reason, detail -> viewModel.reportReading(reportableReading, reason, detail) },
                onReported = { reportSent = true },
                onDismiss = { reportDialogOpen = false }
            )
        }
    }
}

@Composable
fun LoadingScreen(
    viewModel: GeneralReadingViewModel,
    onLoadingComplete: () -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        // Gemini yorum oluşturma durumunu kontrol et
        while (viewModel.isGeneratingReading) {
            delay(500)
        }
        
        // Hata varsa veya yorum oluşturulduysa loading'i bitir
        if (viewModel.readingError != null || viewModel.generatedReading != null) {
            delay(1000) // Kısa bir bekleme
            isLoading = false
            onLoadingComplete()
        } else {
            delay(2000) // Varsayılan bekleme
            isLoading = false
            onLoadingComplete()
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.acilimlararkaplan),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(60.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.interpretation_loading),
                color = Color.White,
                fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MeaningCard(
    text: String,
    onClick: () -> Unit,
    isSelected: Boolean = false,
    enabled: Boolean = true
) {
    val borderColor = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.5f)
    val textColor = if (enabled) Color.White else Color.Gray
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, enabled = enabled),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            color = textColor,
            modifier = Modifier.padding(16.dp),
            fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
            fontSize = 18.sp
        )
    }
}

@Composable
fun CardLayoutContainer(
    readingInfo: ReadingInfo,
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        when (readingInfo.layout) {
            CardLayout.SINGLE -> SingleCardLayout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.HORIZONTAL_3 -> HorizontalLayout(3, drawnCardMap, onDrawCard, onNavigateToCardDetail, maxWidthFraction = 0.65f, parentSize, forceRevealed)
            CardLayout.PYRAMID_3 -> Pyramid3Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.CROSS_5 -> Cross5Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.PYRAMID_6 -> Pyramid6Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.CROSS_7 -> Cross7Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.COMPATIBILITY_CROSS -> CompatibilityCrossLayout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.GRID_3x3 -> Grid3x3Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.PATH_5 -> Path5Layout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.WORK_PROBLEM_6 -> WorkProblemLayout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.FINANCIAL_4 -> FinancialLayout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            CardLayout.FINANCIAL_6 -> FinancialLayout(drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize, forceRevealed)
            // Diğer layout'lar için varsayılan
            else -> HorizontalLayout(readingInfo.cardCount, drawnCardMap, onDrawCard, onNavigateToCardDetail, parentSize = parentSize, forceRevealed = forceRevealed)
        }
    }
}

@Composable
private fun CardView(
    modifier: Modifier,
    cardState: ReadingCardState?,
    onDrawCard: () -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = modifier) {
        if (cardState != null) {
            // forceRevealed true ise kartı zorla açık göster
            val modifiedCardState = if (forceRevealed) {
                cardState.copy(isRevealed = true)
            } else {
                cardState
            }
            
            AnimatedReadingCard(
                cardState = modifiedCardState,
                onCardClick = { onDrawCard() },
                onNavigateToCardDetail = onNavigateToCardDetail,
                modifier = Modifier.fillMaxSize(),
                parentSize = parentSize
            )
        } else {
            // Kart henüz çekilmemişse boş bir ReadingCardState ile AnimatedReadingCard kullan
            val emptyCardState = ReadingCardState(
                card = null,
                isRevealed = false,
                index = -1
            )
            AnimatedReadingCard(
                cardState = emptyCardState,
                onCardClick = { onDrawCard() },
                onNavigateToCardDetail = onNavigateToCardDetail,
                modifier = Modifier.fillMaxSize(),
                parentSize = parentSize
            )
        }
    }
}

@Composable
fun SingleCardLayout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    val cardModifier = Modifier
        .width(130.dp)
        .aspectRatio(0.7f)
    CardView(
        modifier = cardModifier,
        cardState = drawnCardMap[0],
        onDrawCard = { onDrawCard(0) },
        onNavigateToCardDetail = onNavigateToCardDetail,
        parentSize = parentSize,
        forceRevealed = forceRevealed
    )
}

@Composable
fun HorizontalLayout(
    cardCount: Int,
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    maxWidthFraction: Float = 1.0f,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(maxWidthFraction),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(cardCount) { index ->
            CardView(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.7f),
                cardState = drawnCardMap[index],
                onDrawCard = { onDrawCard(index) },
                onNavigateToCardDetail = onNavigateToCardDetail,
                parentSize = parentSize,
                forceRevealed = forceRevealed
            )
        }
    }
}

@Composable
fun Pyramid3Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    val cardModifier = Modifier
        .width(100.dp)
        .aspectRatio(0.7f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CardView(
            modifier = cardModifier,
            cardState = drawnCardMap[0],
            onDrawCard = { onDrawCard(0) },
            onNavigateToCardDetail = onNavigateToCardDetail,
            parentSize = parentSize,
            forceRevealed = forceRevealed
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardView(
                modifier = cardModifier,
                cardState = drawnCardMap[1],
                onDrawCard = { onDrawCard(1) },
                onNavigateToCardDetail = onNavigateToCardDetail,
                parentSize = parentSize,
                forceRevealed = forceRevealed
            )
            CardView(
                modifier = cardModifier,
                cardState = drawnCardMap[2],
                onDrawCard = { onDrawCard(2) },
                onNavigateToCardDetail = onNavigateToCardDetail,
                parentSize = parentSize,
                forceRevealed = forceRevealed
            )
        }
    }
}

@Composable
fun Cross5Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    val cardModifier = Modifier
        .width(85.dp)
        .aspectRatio(0.7f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
        }
        CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
    }
}

@Composable
fun Pyramid6Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.padding(top = 16.dp), contentAlignment = Alignment.Center) {
        val cardModifier = Modifier
            .width(54.dp)
            .aspectRatio(0.7f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. sıra (1 kart)
            CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
            // 2. sıra (2 kart)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
            // 3. sıra (3 kart)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[5], { onDrawCard(5) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
        }
    }
}

@Composable
fun Cross7Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    val cardModifier = Modifier
        .width(80.dp)
        .aspectRatio(0.7f)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)) {
            CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)) {
            CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[5], { onDrawCard(5) }, onNavigateToCardDetail, parentSize, forceRevealed)
            CardView(cardModifier, drawnCardMap[6], { onDrawCard(6) }, onNavigateToCardDetail, parentSize, forceRevealed)
        }
    }
}

@Composable
fun CompatibilityCrossLayout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.fillMaxSize().padding(top = 24.dp), contentAlignment = Alignment.Center) {
        val cardModifier = Modifier
            .width(43.dp)
            .aspectRatio(0.7f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Row 1: Card 1 (index 0)
            CardView(
                cardModifier,
                drawnCardMap[0],
                { onDrawCard(0) },
                onNavigateToCardDetail,
                parentSize,
                forceRevealed
            )

            // Row 2: Cards 2 & 3 (indices 1, 2)
            Row(horizontalArrangement = Arrangement.spacedBy(90.dp)) {
                CardView(
                    cardModifier,
                    drawnCardMap[1],
                    { onDrawCard(1) },
                    onNavigateToCardDetail,
                    parentSize,
                    forceRevealed
                )
                CardView(
                    cardModifier,
                    drawnCardMap[2],
                    { onDrawCard(2) },
                    onNavigateToCardDetail,
                    parentSize,
                    forceRevealed
                )
            }

            // Row 3: Card 4 (index 3)
            CardView(
                cardModifier,
                drawnCardMap[3],
                { onDrawCard(3) },
                onNavigateToCardDetail,
                parentSize,
                forceRevealed
            )

            // Row 4: Cards 5 & 6 (indices 4, 5)
            Row(horizontalArrangement = Arrangement.spacedBy(90.dp)) {
                CardView(
                    cardModifier,
                    drawnCardMap[4],
                    { onDrawCard(4) },
                    onNavigateToCardDetail,
                    parentSize,
                    forceRevealed
                )
                CardView(
                    cardModifier,
                    drawnCardMap[5],
                    { onDrawCard(5) },
                    onNavigateToCardDetail,
                    parentSize,
                    forceRevealed
                )
            }

            // Row 5: Card 7 (index 6)
            CardView(
                cardModifier,
                drawnCardMap[6],
                { onDrawCard(6) },
                onNavigateToCardDetail,
                parentSize,
                forceRevealed
            )
        }
    }
}

@Composable
fun Grid3x3Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.padding(top = 28.dp)) {
        val cardModifier = Modifier
            .width(58.dp)
            .aspectRatio(0.7f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(3) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(3) { col ->
                        val index = row * 3 + col
                        CardView(
                            modifier = cardModifier,
                            cardState = drawnCardMap[index],
                            onDrawCard = { onDrawCard(index) },
                            onNavigateToCardDetail = onNavigateToCardDetail,
                            parentSize = parentSize,
                            forceRevealed = forceRevealed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Path5Layout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.padding(top = 16.dp)) {
        val cardModifier = Modifier
            .width(62.dp)
            .aspectRatio(0.7f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. sıra (1 kart)
            CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
            // 2. sıra (1 kart)
            CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
            // 3. sıra (3 kart)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
        }
    }
}

@Composable
fun WorkProblemLayout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.padding(top = 16.dp)) {
        val cardModifier = Modifier
            .width(48.dp)
            .aspectRatio(0.7f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. sıra: 1 kart
            CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
            
            // 2. sıra: 4 kart
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
            
            // 3. sıra: 1 kart
            CardView(cardModifier, drawnCardMap[5], { onDrawCard(5) }, onNavigateToCardDetail, parentSize, forceRevealed)
        }
    }
}

@Composable
fun FinancialLayout(
    drawnCardMap: Map<Int, ReadingCardState>,
    onDrawCard: (Int) -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    parentSize: IntSize = IntSize.Zero,
    forceRevealed: Boolean = false
) {
    Box(modifier = Modifier.padding(top = 16.dp)) {
        val cardModifier = Modifier
            .width(58.dp)
            .aspectRatio(0.7f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. sıra: 1 kart
            CardView(cardModifier, drawnCardMap[0], { onDrawCard(0) }, onNavigateToCardDetail, parentSize, forceRevealed)
            // 2. sıra: 3 kart
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[1], { onDrawCard(1) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[2], { onDrawCard(2) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[3], { onDrawCard(3) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
            // 3. sıra: 2 kart
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardView(cardModifier, drawnCardMap[4], { onDrawCard(4) }, onNavigateToCardDetail, parentSize, forceRevealed)
                CardView(cardModifier, drawnCardMap[5], { onDrawCard(5) }, onNavigateToCardDetail, parentSize, forceRevealed)
            }
        }
    }
}

data class ReadingInfo(
    val cardCount: Int,
    val cardMeanings: List<String>,
    val layout: CardLayout
)

enum class CardLayout {
    SINGLE,
    HORIZONTAL_3,
    PYRAMID_3,
    CROSS_5,
    PYRAMID_6,
    CROSS_7,
    COMPATIBILITY_CROSS,
    GRID_3x3,
    HORIZONTAL_5,
    HORIZONTAL_6,
    HORIZONTAL_7,
    HORIZONTAL_9,
    CELTIC_CROSS_10,
    PATH_5,
    WORK_PROBLEM_6,
    FINANCIAL_4,
    FINANCIAL_6
}

fun getReadingInfo(readingType: String): ReadingInfo {
    return when (readingType.trim()) {
        "GÜNLÜK AÇILIM" -> ReadingInfo(3, listOf("Düşünce", "His", "Aksiyon"), CardLayout.HORIZONTAL_3)
        "TEK KART AÇILIMI" -> ReadingInfo(1, listOf("Günün Kartı"), CardLayout.SINGLE)
        "EVET – HAYIR AÇILIMI" -> ReadingInfo(1, listOf("Cevap"), CardLayout.SINGLE)
        "GEÇMİŞ, ŞİMDİ, GELECEK" -> ReadingInfo(3, listOf("Geçmiş", "Şimdi", "Gelecek"), CardLayout.HORIZONTAL_3)
        "DURUM, AKSİYON, SONUÇ" -> ReadingInfo(3, listOf("Durum", "Aksiyon", "Sonuç"), CardLayout.HORIZONTAL_3)
        "İLİŞKİ AÇILIMI" -> ReadingInfo(3, listOf("Sen", "O", "İlişkiniz"), CardLayout.HORIZONTAL_3)
        "UYUMLULUK AÇILIMI" -> ReadingInfo(7, listOf(
            "Duygusal uyumunuz",
            "Sizin istekleriniz",
            "Partnerinizin istekleri",
            "Fiziksel uyumunuz",
            "Farklılıklar",
            "Benzerlikler",
            "Mental uyumunuz"
        ), CardLayout.COMPATIBILITY_CROSS)
        "DETAYLI İLİŞKİ AÇILIMI" -> ReadingInfo(9, listOf(
            "Geçmişteki Düşünceler",
            "Mevcut Düşünceler",
            "Gelecekteki Düşünceler",
            "Geçmişteki Duygular",
            "Mevcut Duygular",
            "Gelecekteki Duygular",
            "Geçmişteki Eylemler",
            "Mevcut Eylemler",
            "Gelecekteki Eylemler/Sonuç"
        ), CardLayout.GRID_3x3)
        "MÜCADELELER AÇILIMI" -> ReadingInfo(7, listOf(
            "Dış etkiler",
            "İlişkinizdeki problemde sizin rolünüz",
            "Problemde partnerinizin rolü",
            "İlişkiniz kurtarılabilir mi?",
            "Sizin için tavsiye",
            "Partneriniz için tavsiye",
            "İlişkiniz kurtarılmaya değer mi?"
        ), CardLayout.COMPATIBILITY_CROSS)
        "TAMAM MI, DEVAM MI" -> ReadingInfo(6, listOf(
            "İlişkinin Mevcut Durumu",
            "Devam Etmenin Potansiyeli",
            "Bitirmenin Potansiyeli",
            "İlişki devam ederse hissedecekleriniz",
            "Genel tavsiye",
            "İlişkiniz biterse hissedecekleriniz"
        ), CardLayout.PYRAMID_6)
        "GELECEĞİNE GİDEN YOL" -> ReadingInfo(5, listOf(
            "Hayalinizdeki kariyer",
            "Potansiyel yollar",
            "Yardımcı olabilecek kaynaklar",
            "Yetenekleriniz",
            "Dikkat etmeniz gerekenler"
        ), CardLayout.PATH_5)
        "İŞ YERİNDEKİ PROBLEMLER" -> ReadingInfo(6, listOf(
            "İşinizin Size Kazandırdıkları",
            "Sizi İşinizden Geri Çeken Etmenler",
            "Hedefiniz",
            "İşinizdeki Engel", 
            "Sizi İşinizde İleri İten Etmenler",
            "Gizli Kalmış Sebepler"
        ), CardLayout.WORK_PROBLEM_6)
        "FİNANSAL DURUM" -> ReadingInfo(6, listOf(
            "Kök Neden",
            "Karşıt Güçler",
            "Eylem Planı",
            "Destekleyici Güçler",
            "Yardım Kaynakları",
            "Olası Sonuç"
        ), CardLayout.FINANCIAL_6)
        else -> ReadingInfo(1, listOf("Kart"), CardLayout.SINGLE)
    }
}

// ==================== PREVIEW ====================

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun GeneralReadingInterpretationScreenPreview() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Preview için gradient arka plan
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A0A2E),
                            Color(0xFF2D1B4E),
                            Color(0xFF1A1A3E)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "←",
                        color = Color.White,
                        fontSize = 24.sp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "GÜNLÜK AÇILIM",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Kartlar alanı
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 3 açık kart örneği
                    repeat(3) { index ->
                        Card(
                            modifier = Modifier
                                .width(80.dp)
                                .aspectRatio(0.7f),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF2D1B4E)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(2.dp, Color(0xFFFFD700))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = listOf("☀️", "🌙", "⭐")[index],
                                        fontSize = 24.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = listOf("Güneş", "Ay", "Yıldız")[index],
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Yorum kutusu
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.6f)
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "GÜNLÜK AÇILIM Yorumu",
                        color = Color(0xFFFFD700),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Düşünce: Güneş Kartı\n" +
                                "Bugün zihinsel olarak enerjik ve pozitif bir gün. Yeni başlangıçlar için ideal bir zaman.\n\n" +
                                "His: Ay Kartı\n" +
                                "Duygusal olarak içsel bir yolculuk. Sezgilerinizi dinleyin.\n\n" +
                                "Aksiyon: Yıldız Kartı\n" +
                                "Umut dolu adımlar atın. Hayallerinize doğru ilerleyin.",
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 400)
@Composable
private fun LoadingScreenPreview() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Preview için gradient arka plan
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A0A2E),
                            Color(0xFF2D1B4E),
                            Color(0xFF1A1A3E)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(60.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Yorumunuz hazırlanıyor...",
                color = Color.White,
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Lütfen bekleyin",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MeaningCardPreview() {
    Column(
        modifier = Modifier
            .background(Color(0xFF1A0A2E))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Seçili kart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.6f)
            ),
            border = BorderStroke(1.dp, Color(0xFFFFD700))
        ) {
            Text(
                text = "1. Düşünce (Seçili)",
                color = Color.White,
                modifier = Modifier.padding(16.dp),
                fontSize = 18.sp
            )
        }

        // Normal kart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.6f)
            ),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
        ) {
            Text(
                text = "2. His",
                color = Color.White,
                modifier = Modifier.padding(16.dp),
                fontSize = 18.sp
            )
        }

        // Devre dışı kart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.6f)
            ),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
        ) {
            Text(
                text = "3. Aksiyon (Devre Dışı)",
                color = Color.Gray,
                modifier = Modifier.padding(16.dp),
                fontSize = 18.sp
            )
        }
    }
}
