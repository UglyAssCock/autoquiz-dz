package com.autoquizdz.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.autoquizdz.app.ads.AdMobBannerSlot
import com.autoquizdz.app.data.local.BookmarkEntity
import com.autoquizdz.app.data.local.TrafficSignEntity
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.ui.components.TrafficSignIllustration
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.voice.VoicePlaybackState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrafficSignsLibraryScreen(
    signs: List<TrafficSignEntity>,
    recentSigns: List<TrafficSignEntity>,
    bookmarks: List<BookmarkEntity>,
    showFrenchTerms: Boolean,
    canRequestAds: Boolean,
    onSelectSign: (TrafficSignEntity) -> Unit,
    onStartSignsQuiz: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("all") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showVisualIdentifyGame by remember { mutableStateOf(false) }

    val bookmarkedSignIds = remember(bookmarks) {
        bookmarks.filter { it.itemType == "SIGN" }.map { it.itemId }.toSet()
    }

    val filteredSigns = remember(signs, selectedCategory, onlyFavorites, searchQuery, bookmarkedSignIds) {
        signs.filter { sign ->
            val catOk = selectedCategory == "all" || sign.category == selectedCategory
            val favOk = !onlyFavorites || (sign.id in bookmarkedSignIds)
            val qOk = searchQuery.isBlank() ||
                sign.nameAr.contains(searchQuery, ignoreCase = true) ||
                sign.nameFr.contains(searchQuery, ignoreCase = true) ||
                sign.meaning.contains(searchQuery, ignoreCase = true)
            catOk && favOk && qOk
        }
    }

    if (showVisualIdentifyGame && signs.size >= 4) {
        SignVisualIdentificationDialog(
            signs = signs,
            onDismiss = { showVisualIdentifyGame = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(
            color = DzEmerald,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "مكتبة إشارات المرور الجزائرية",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${signs.size} إشارة مصنفة في 12 فئة رسمية (عربي / Français)",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بالعربية أو الفرنسية (مثال: قف، STOP، دوار)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Quick Action Buttons: Visual Sign Game, Random Sign, Sign Exam, Favorites filter
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = { showVisualIdentifyGame = true },
                    label = { Text("تحدي التعرف من الصورة", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = {
                        signs.randomOrNull()?.let { onSelectSign(it) }
                    },
                    label = { Text("إشارة عشوائية") },
                    leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = onStartSignsQuiz,
                    label = { Text("اختبار الإشارات (20)") },
                    leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = { Text("المفضلة (${bookmarkedSignIds.size})") },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(17.dp)) }
                )
            }
        }

        // 12 Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CategoryCatalog.signCategoryNamesAr) { (catId, catName) ->
                FilterChip(
                    selected = selectedCategory == catId,
                    onClick = { selectedCategory = catId },
                    label = { Text(catName) }
                )
            }
        }

        // Signs Grid + Recently Viewed header
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (recentSigns.isNotEmpty() && selectedCategory == "all" && searchQuery.isBlank() && !onlyFavorites) {
                item(span = { GridItemSpan(2) }) {
                    Column {
                        Text(
                            text = "إشارات شاهدتها مؤخراً",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentSigns, key = { "rec_${it.id}" }) { rs ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable { onSelectSign(rs) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        TrafficSignIllustration(rs.visualCode, modifier = Modifier.size(54.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text(rs.nameAr, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            items(filteredSigns, key = { it.id }) { sign ->
                val isFav = sign.id in bookmarkedSignIds
                Card(
                    onClick = { onSelectSign(sign) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = sign.id,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            if (isFav) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                        TrafficSignIllustration(
                            visualCode = sign.visualCode,
                            modifier = Modifier.size(84.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = sign.nameAr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showFrenchTerms) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = sign.nameFr,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                AdMobBannerSlot(canRequestAds = canRequestAds)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrafficSignDetailScreen(
    sign: TrafficSignEntity,
    allSigns: List<TrafficSignEntity>,
    isBookmarked: Boolean,
    voiceState: VoicePlaybackState,
    voiceEnabled: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onOpenSign: (String) -> Unit,
    onStartSignQuiz: () -> Unit,
) {
    var showFullScreenZoom by remember { mutableStateOf(false) }
    val relatedSigns = remember(sign.relatedSignIds, allSigns) {
        val ids = sign.relatedSignIds.split(",").map { it.trim() }.toSet()
        allSigns.filter { it.id in ids }
    }

    if (showFullScreenZoom) {
        Dialog(onDismissRequest = { showFullScreenZoom = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TrafficSignIllustration(
                        visualCode = sign.visualCode,
                        modifier = Modifier.size(230.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(sign.nameAr, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(sign.nameFr, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showFullScreenZoom = false }) {
                        Text("إغلاق العرض المكبر")
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(sign.nameAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = {
                        onStopSpeak()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { showFullScreenZoom = true }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "تكبير الإشارة")
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "مفضلة",
                            tint = if (isBookmarked) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TrafficSignIllustration(
                        visualCode = sign.visualCode,
                        modifier = Modifier
                            .size(154.dp)
                            .clickable { showFullScreenZoom = true }
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = CategoryCatalog.signCategoryAr(sign.category),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = sign.nameAr,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = sign.nameFr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    if (voiceEnabled) {
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = {
                                if (voiceState == VoicePlaybackState.SPEAKING) onStopSpeak()
                                else onSpeak("${sign.nameAr}. ${sign.meaning}. التصرف الواجب: ${sign.driverAction}")
                            }
                        ) {
                            Icon(
                                if (voiceState == VoicePlaybackState.SPEAKING) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (voiceState == VoicePlaybackState.SPEAKING) "إيقاف الصوت" else "استمع لشرح الإشارة")
                        }
                    }
                }
            }

            SignInfoSectionCard("المعنى والغرض", "${sign.meaning}\n• الغرض: ${sign.purpose}", Icons.Default.Info)
            SignInfoSectionCard("ماذا يجب على السائق أن يفعل؟", sign.driverAction, Icons.Default.DirectionsCar)
            SignInfoSectionCard("مثال واقعي من الطريق", sign.realExample, Icons.Default.Place)
            SignInfoSectionCard("القاعدة المرورية المرتبطة", sign.relatedRule, Icons.Default.Gavel)
            SignInfoSectionCard("سؤال شائع في الامتحان", sign.commonExamQuestion, Icons.Default.HelpOutline)

            if (relatedSigns.isNotEmpty()) {
                Text(
                    text = "إشارات مشابهة أو ذات صلة",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(relatedSigns, key = { it.id }) { rel ->
                        Card(
                            onClick = { onOpenSign(rel.id) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(145.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                TrafficSignIllustration(rel.visualCode, modifier = Modifier.size(64.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(rel.nameAr, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onStartSignQuiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Quiz, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اختبر نفسك في إشارات المرور", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SignInfoSectionCard(
    title: String,
    body: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SignVisualIdentificationDialog(
    signs: List<TrafficSignEntity>,
    onDismiss: () -> Unit,
) {
    var roundSeed by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var totalPlayed by remember { mutableIntStateOf(0) }
    var selectedIdx by remember { mutableIntStateOf(-1) }

    val roundData = remember(roundSeed, signs) {
        val target = signs.random()
        val wrongs = signs.filter { it.id != target.id }.shuffled().take(3)
        val options = (wrongs + target).shuffled()
        val correctIndex = options.indexOfFirst { it.id == target.id }
        Triple(target, options, correctIndex)
    }

    val (targetSign, options, correctIndex) = roundData

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تحدي التعرف على الإشارة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("النتيجة: $score/$totalPlayed", color = DzEmerald, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                TrafficSignIllustration(targetSign.visualCode, modifier = Modifier.size(116.dp))
                Spacer(Modifier.height(12.dp))
                Text("ما الاسم الصحيح لهذه الإشارة؟", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))

                options.forEachIndexed { idx, optSign ->
                    val answered = selectedIdx >= 0
                    val bgColor = when {
                        !answered -> MaterialTheme.colorScheme.surfaceVariant
                        idx == correctIndex -> DzEmerald.copy(alpha = 0.22f)
                        idx == selectedIdx -> DzCrimson.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(enabled = !answered) {
                                selectedIdx = idx
                                totalPlayed++
                                if (idx == correctIndex) score++
                            }
                    ) {
                        Text(
                            text = optSign.nameAr,
                            modifier = Modifier.padding(12.dp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                    if (selectedIdx >= 0) {
                        Button(onClick = {
                            selectedIdx = -1
                            roundSeed++
                        }) {
                            Text("الإشارة التالية")
                        }
                    }
                }
            }
        }
    }
}
