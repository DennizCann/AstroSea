package com.denizcan.astrosea.presentation.home

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.denizcan.astrosea.presentation.components.AstroDrawer
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Menu
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denizcan.astrosea.R
import com.denizcan.astrosea.presentation.profile.ProfileViewModel
import java.util.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Menu
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.denizcan.astrosea.util.rememberResourcePainter as painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.denizcan.astrosea.presentation.notifications.NotificationManager
import com.denizcan.astrosea.util.responsiveSize
import com.denizcan.astrosea.util.screenWidth
import com.denizcan.astrosea.util.isCompactScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

// MenuItem data class'ını ekle
data class MenuItem(
    val title: String,
    val icon: Int,
    val route: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToProfile: () -> Unit,
    onNavigateToHoroscope: () -> Unit,
    onNavigateToTarotMeanings: () -> Unit,
    onNavigateToBirthChart: () -> Unit,
    onNavigateToMotivation: () -> Unit,
    onNavigateToYesNo: () -> Unit,
    onNavigateToRelationshipReadings: () -> Unit,
    onNavigateToCareerReading: () -> Unit,
    onNavigateToMore: () -> Unit,
    onNavigateToGeneralReadings: () -> Unit,
    onNavigateToCardDetail: (String) -> Unit,
    onNavigateToDailyReadingInfo: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileState = viewModel.profileState
    val context = LocalContext.current
    // Key eklendi - tüm ekranlarda aynı ViewModel instance'ı kullanılması için
    val dailyTarotViewModel: DailyTarotViewModel = viewModel(
        key = "DailyTarotViewModel",
        factory = DailyTarotViewModel.Factory(context)
    )
    
    // Bildirim yöneticisi ve sayacı
    val notificationManager = remember { NotificationManager(context) }
    var unreadNotificationCount by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    
    // Çıkış yapma animasyonu için state
    var showLogoutAnimation by remember { mutableStateOf(false) }
    
    // Çıkış yapma işleyicisi
    val handleSignOut: () -> Unit = {
        if (!showLogoutAnimation) {
            showLogoutAnimation = true
            scope.launch {
                delay(1000)
                onSignOut()
            }
        }
    }
    
    // Ekrana donunce kartlari ve bildirim sayacini yenile
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (userId != null) {
                        dailyTarotViewModel.refreshCards()
                        try {
                            unreadNotificationCount = notificationManager.getUnreadNotificationCount(userId)
                        } catch (e: Exception) {
                            android.util.Log.e("HomeScreen", "Error refreshing notification count", e)
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Periyodik bildirim guncellemesi
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null) {
                try {
                    val newCount = notificationManager.getUnreadNotificationCount(userId)
                    if (newCount != unreadNotificationCount) {
                        unreadNotificationCount = newCount
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HomeScreen", "Error updating notification count", e)
                }
            }
        }
    }

    // Menü seçeneklerini güncelliyoruz
    val menuItems = listOf(
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_all_meanings),
            icon = R.drawable.tarotacilimlariimage,
            route = "tarot_meanings"
        ),
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_relationship_readings),
            icon = R.drawable.gununkartiimaji,
            route = "relationship_readings"
        ),
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_general_readings),
            icon = R.drawable.tarot,
            route = "general_readings"
        ),
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_career_reading),
            icon = R.drawable.kariyer,
            route = "career_reading"
        ),
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_yes_no),
            icon = R.drawable.evet_hayir,
            route = "yes_no"
        ),
        MenuItem(
            title = androidx.compose.ui.res.stringResource(R.string.home_more),
            icon = R.drawable.zodiac,
            route = "more"
        )
    )

    var parentContainerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Arka plan görseli
        Image(
            painter = painterResource(id = R.drawable.anamenu),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { },
                    expandedHeight = 48.dp,
                    actions = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = onNavigateToProfile,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = androidx.compose.ui.res.stringResource(R.string.cd_profile),
                                    modifier = Modifier.size(24.dp),
                                    tint = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = onNavigateToNotifications,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = androidx.compose.ui.res.stringResource(R.string.cd_notifications),
                                            modifier = Modifier.size(24.dp),
                                            tint = if (unreadNotificationCount > 0) {
                                                Color(0xFFFFD60A)
                                            } else {
                                                Color.White
                                            }
                                        )
                                    }

                                    if (unreadNotificationCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .align(Alignment.TopEnd)
                                                .offset(y = 8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0A0E27))
                                                .padding(1.5.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFF3B30))
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = handleSignOut,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = androidx.compose.ui.res.stringResource(R.string.cd_logout),
                                    modifier = Modifier.size(24.dp),
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {


                // Hoş geldin kartı yerine basit bir layout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profileState.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else {
                        if (profileState.profileData.name.isNullOrEmpty()) {
                            // Profil bilgileri eksikse boş bir alan bırak
                            Spacer(modifier = Modifier.height(32.dp))
                        } else {
                            val welcomeText = androidx.compose.ui.res.stringResource(R.string.home_welcome)
                            Text(
                                text = buildAnnotatedString {
                                    // "Hoş Geldin, " / "Welcome, " — her kelimenin ilk harfi büyük stilde
                                    welcomeText.trim().split(" ").forEach { word ->
                                        append(word.first().toString())
                                        withStyle(SpanStyle(
                                            fontFamily = FontFamily(Font(R.font.cormorantgaramond_bold)),
                                            fontSize = 32.sp
                                        )) { append(word.substring(1) + " ") }
                                    }
                                    profileState.profileData.name?.split(" ")?.forEach { word ->
                                        withStyle(SpanStyle(
                                            fontFamily = FontFamily(Font(R.font.cinzel_black)),
                                            fontSize = 32.sp
                                        )) { append(word.first().uppercase()) }
                                        withStyle(SpanStyle(
                                            fontFamily = FontFamily(Font(R.font.cormorantgaramond_bold)),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 32.sp
                                        )) {
                                            append(word.substring(1).lowercase())
                                            append(" ")
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 32.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 0.dp)
                            )

                            Divider(
                                modifier = Modifier
                                    .offset(y = (-4).dp)
                                    .padding(vertical = 0.dp),
                                color = Color.White,
                                thickness = 2.dp
                            )
                        }
                    }
                }

                // Günlük Açılım başlığı
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { 
                            // Kartlar zaten doğru state'te, tekrar yüklemeye gerek yok
                            onNavigateToDailyReadingInfo() 
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.varlik2),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )

                        Text(
                            androidx.compose.ui.res.stringResource(R.string.home_daily_reading),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily(Font(R.font.cormorantgaramond_bold)),
                                fontSize = 24.sp
                            ),
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )

                        Image(
                            painter = painterResource(id = R.drawable.varlik2),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Tarot kartları
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .onGloballyPositioned { coordinates ->
                            parentContainerSize = coordinates.size
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val sortedCards = dailyTarotViewModel.dailyCards.sortedBy { it.index }
                        Log.d("HomeScreen", "Rendering cards: ${sortedCards.map { "${it.index}:${it.card?.name ?: "null"}" }}")
                        
                        sortedCards.forEach { cardState ->
                            AnimatedCardReveal(
                                cardState = cardState,
                                onCardClick = {
                                    // Kart zaten açıksa, günlük açılım info sayfasına git
                                    onNavigateToDailyReadingInfo()
                                },
                                onCardDetailClick = { cardId ->
                                    onNavigateToCardDetail(cardId)
                                },
                                onDrawCard = {
                                    // Yükleme devam ediyorsa işlem yapma
                                    if (dailyTarotViewModel.isLoading) return@AnimatedCardReveal
                                    
                                    if (!cardState.isRevealed) {
                                        // Tek fonksiyonla hem çek hem aç - Firestore'a kaydeder
                                        dailyTarotViewModel.drawAndRevealCard(cardState.index)
                                        
                                        // Bildirim sayısını güncelle (arka planda)
                                        val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                        if (userId != null) {
                                            scope.launch {
                                                try {
                                                    unreadNotificationCount = notificationManager.getUnreadNotificationCount(userId)
                                                } catch (e: Exception) {
                                                    android.util.Log.e("HomeScreen", "Error updating notification count after card reveal", e)
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .height(responsiveSize(compact = 130.dp, medium = 150.dp, expanded = 160.dp))
                                    .width(responsiveSize(compact = 78.dp, medium = 88.dp, expanded = 95.dp)),
                                parentSize = parentContainerSize
                            )
                        }
                    }
                }

                // Alt kartlar için grid - responsive yükseklik
                val serviceCardHeight = responsiveSize(compact = 130.dp, medium = 145.dp, expanded = 160.dp)
                val cardSpacing = responsiveSize(compact = 6.dp, medium = 8.dp, expanded = 8.dp)
                
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing)
                ) {
                    // İlk sıra
                    Row(
                        modifier = Modifier.height(serviceCardHeight),
                        horizontalArrangement = Arrangement.spacedBy(cardSpacing)
                    ) {
                        ServiceCard(
                            title = menuItems[0].title,
                            onClick = onNavigateToTarotMeanings,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[0].icon
                        )
                        ServiceCard(
                            title = menuItems[1].title,
                            onClick = onNavigateToRelationshipReadings,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[1].icon
                        )
                    }

                    // İkinci sıra
                    Row(
                        modifier = Modifier.height(serviceCardHeight),
                        horizontalArrangement = Arrangement.spacedBy(cardSpacing)
                    ) {
                        ServiceCard(
                            title = menuItems[2].title,
                            onClick = onNavigateToGeneralReadings,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[2].icon
                        )
                        ServiceCard(
                            title = menuItems[3].title,
                            onClick = onNavigateToCareerReading,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[3].icon
                        )
                    }

                    // Üçüncü sıra
                    Row(
                        modifier = Modifier.height(serviceCardHeight),
                        horizontalArrangement = Arrangement.spacedBy(cardSpacing)
                    ) {
                        ServiceCard(
                            title = menuItems[4].title,
                            onClick = onNavigateToYesNo,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[4].icon
                        )
                        ServiceCard(
                            title = menuItems[5].title,
                            onClick = onNavigateToMore,
                            modifier = Modifier.weight(1f),
                            imageResId = menuItems[5].icon
                        )
                    }
                }
            }
        }
        
        // Çıkış yapma animasyonu overlay'i
        if (showLogoutAnimation) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1000f),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.acilimlararkaplan),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(60.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.logging_out),
                        color = Color.White,
                        fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular)),
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    imageResId: Int? = null,
    imageColor: Color? = null
) {
    Card(
        modifier = modifier
            .fillMaxSize()
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) Color.Black.copy(alpha = 0.6f)
            else Color.Gray.copy(alpha = 0.3f)
        ),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (enabled) {
                Image(
                    painter = painterResource(
                        id = imageResId ?: when (title) {
                            "Burç Yorumu" -> R.drawable.zodiac
                            "Evet / Hayır" -> R.drawable.tarot
                            "Doğum Haritası" -> R.drawable.birthchart
                            else -> R.drawable.birthchart
                        },
                        maxDimension = 512
                    ),
                    contentDescription = title,
                    modifier = Modifier
                        .weight(0.6f)
                        .padding(8.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = imageColor?.let { ColorFilter.tint(it) }
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.coming_soon),
                        color = Color.White.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 18.sp,
                    fontFamily = FontFamily(Font(R.font.cormorantgaramond_regular))
                ),
                textAlign = TextAlign.Center,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f)
            )
        }
    }
}
