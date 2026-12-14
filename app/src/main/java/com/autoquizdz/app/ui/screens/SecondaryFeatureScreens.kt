package com.autoquizdz.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.R
import com.autoquizdz.app.ads.AdMobBannerSlot
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.ui.components.RoadSituationIllustration
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzGold
import com.autoquizdz.app.viewmodel.AiChatMessage
import com.autoquizdz.app.viewmodel.UniversalSearchResults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =============================================================================
// 1. ILLUSTRATED DRIVING SITUATIONS (Matching file_00000000308881f4978c550c90f2ae1a.png)
// =============================================================================
@Composable
fun RoadSituationsScreen(
    situations: List<RoadSituationEntity>,
    bookmarks: List<BookmarkEntity>,
    onSolve: (Int, Int, Boolean) -> Unit,
    onToggleBookmark: (RoadSituationEntity) -> Unit,
    onBack: () -> Unit,
) {
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.itemKey }.toSet() }
    var selectedFilter by remember { mutableStateOf("all") }

    val filters = listOf(
        Triple("all", "الكل", Icons.Default.GridView),
        Triple("intersections", "التقاطعات", Icons.Default.Shuffle),
        Triple("roundabout", "الدوارات", Icons.Default.Autorenew),
        Triple("priority", "الأولوية", Icons.Default.Traffic),
        Triple("overtaking", "التجاوز", Icons.Default.SwapCalls),
    )

    val filteredSituations = remember(situations, selectedFilter) {
        situations.filter { sit ->
            when (selectedFilter) {
                "all" -> true
                "roundabout" -> sit.diagramType.contains("ROUNDABOUT") || sit.titleAr.contains("دوراني")
                "intersections" -> sit.category == "intersections" && !sit.diagramType.contains("ROUNDABOUT")
                "priority" -> sit.category == "priority"
                "overtaking" -> sit.category == "overtaking" || sit.category == "highway"
                else -> true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071124))
    ) {
        // Deep Navy Automotive Header with Glowing Blue Car Artwork (from reference image)
        Surface(
            color = Color(0xFF0A1D42),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF132D5E),
                    modifier = Modifier.border(1.dp, Color(0xFF2563EB).copy(alpha = 0.45f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${situations.size} وضعية", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "وضعيات السياقة المصورة",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tests_header_car),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(56.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = Color.White)
                    }
                }
            }
        }

        // Category Filter Pills Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters, key = { it.first }) { (key, label, icon) ->
                val active = selectedFilter == key
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) Color(0xFF0B63E5) else Color(0xFF13223E),
                    modifier = Modifier
                        .border(1.dp, if (active) Color(0xFF60A5FA) else Color(0xFF1E3356), RoundedCornerShape(50))
                        .clickable { selectedFilter = key }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(filteredSituations, key = { it.id }) { sit ->
                var localChoice by remember(sit.id, sit.selectedOption) {
                    mutableIntStateOf(sit.selectedOption)
                }
                val isSaved = "SITUATION:${sit.id}" in bookmarkedKeys
                val options = sit.optionsList()
                val numBadge = "%02d".format(Locale.US, sit.id)

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1B33)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF1E3256), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Row: Number Pill (01) + Category Tag + Title + Bookmark Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF0B57D0)
                                ) {
                                    Text(
                                        text = numBadge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF16294A)
                                ) {
                                    Text(
                                        text = CategoryCatalog.questionCategoryAr(sit.category),
                                        color = Color(0xFF93C5FD),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = sit.titleAr,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(onClick = { onToggleBookmark(sit) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "حفظ",
                                    tint = if (isSaved) DzGold else Color(0xFFCBD5E1)
                                )
                            }
                        }

                        // Photorealistic Top-Down Road Illustration
                        RoadSituationIllustration(
                            diagramType = sit.diagramType,
                            height = 188.dp,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = sit.descriptionAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = sit.questionAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        options.forEachIndexed { idx, opt ->
                            val answered = localChoice >= 0
                            val isCorrect = idx == sit.correctIndex
                            val isSelected = idx == localChoice
                            val bg = when {
                                !answered -> Color(0xFF152440)
                                isCorrect -> Color(0xFF0B57D0)
                                isSelected -> DzCrimson.copy(alpha = 0.80f)
                                else -> Color(0xFF121F38)
                            }
                            val borderCol = when {
                                !answered -> Color(0xFF283E66)
                                isCorrect -> Color(0xFF60A5FA)
                                isSelected -> DzCrimson
                                else -> Color(0xFF1E3050)
                            }
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.2.dp, borderCol, RoundedCornerShape(13.dp))
                                    .clickable(enabled = !answered) {
                                        localChoice = idx
                                        onSolve(sit.id, idx, isCorrect)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = opt,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (answered && isCorrect) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    } else if (answered && isSelected && !isCorrect) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }

                        if (localChoice < 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("اختر الإجابة الصحيحة لعرض الشرح القانوني", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF12302B),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DzEmerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            ) {
                                Text(
                                    text = "التعليل القانوني: ${sit.explanationAr}",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD1FAE5)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 2. WRONG ANSWERS REVIEW (مراجعة الأخطاء)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrongAnswersScreen(
    wrongQuestions: List<WrongQuestionTuple>,
    onStartWrongQuiz: () -> Unit,
    onMarkMastered: (Int) -> Unit,
    onRemoveFromReview: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مراجعة الأخطاء (${wrongQuestions.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (wrongQuestions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DzEmerald, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("سجلك خالٍ من الأخطاء المعلقة!", style = MaterialTheme.typography.titleLarge)
                        Text("أي سؤال تخطئ فيه أثناء الاختبارات سيحفظ تلقائياً هنا لمراجعته.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Button(
                    onClick = onStartWrongQuiz,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Quiz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("بدء اختبار خاص بأخطائي السابقة (${wrongQuestions.size})", fontWeight = FontWeight.Bold)
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(wrongQuestions, key = { it.id }) { wq ->
                        val opts = listOf(wq.optionA, wq.optionB, wq.optionC, wq.optionD).filter { it.isNotBlank() }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "عدد الأخطاء: ${wq.wrongCount} • ${CategoryCatalog.questionCategoryAr(wq.category)}",
                                        color = DzCrimson,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = dateFmt.format(Date(wq.lastAnsweredAt)),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(wq.questionAr, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "الإجابة الصحيحة: ${opts.getOrElse(wq.correctIndex) { "" }}",
                                    color = DzEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = wq.explanationAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { onMarkMastered(wq.id) }) {
                                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("أتقنته", fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { onRemoveFromReview(wq.id) }) {
                                        Text("إزالة من القائمة", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 3. SMART REVISION SYSTEM (نظام المراجعة الذكية)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartRevisionScreen(
    categoryAccuracy: List<CategoryAccuracyTuple>,
    wrongCount: Int,
    totalAnswered: Int,
    totalBankQuestions: Int,
    onStartSmartSession: () -> Unit,
    onStartCategoryRevision: (String, String) -> Unit,
    onStartHardRevision: () -> Unit,
    onBack: () -> Unit,
) {
    val sortedWeakest = remember(categoryAccuracy) {
        categoryAccuracy
            .map {
                val pct = if (it.totalAnswered > 0) (it.correctAnswered * 100) / it.totalAnswered else 0
                Triple(it.category, pct, it.totalAnswered)
            }
            .sortedBy { it.second }
    }
    val unansweredCount = (totalBankQuestions - totalAnswered).coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("نظام المراجعة الذكية") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "جلسة مراجعة ذكية مخصصة لك",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "تجمع تلقائياً بين أكثر أسئلتك خطأً ($wrongCount)، والأسئلة غير المجاب عنها ($unansweredCount)، والأسئلة الصعبة لرفع جاهزيتك بسرعة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = onStartSmartSession,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("بدء جلسة المراجعة الذكية (15 سؤالاً)")
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onStartHardRevision,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Whatshot, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("مراجعة مكثفة للأسئلة الصعبة فقط")
                }
            }

            item {
                Text("تحليل نقاط القوة والضعف حسب المحاور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (sortedWeakest.isEmpty()) {
                item {
                    Text(
                        "أكمل اختباراً واحداً على الأقل ليقوم النظام بتحليل أدائك في كل محور من المحاور الـ 15.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(sortedWeakest, key = { it.first }) { (catId, pct, count) ->
                    val catAr = CategoryCatalog.questionCategoryAr(catId)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(catAr, fontWeight = FontWeight.Bold)
                                    Text("أجبت عن $count سؤال • الدقة: $pct%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilledTonalButton(
                                    onClick = { onStartCategoryRevision(catId, "مراجعة: $catAr") }
                                ) {
                                    Text("تدرّب", fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (pct >= 75) DzEmerald else if (pct >= 50) Color(0xFFF59E0B) else DzCrimson
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 4. FAVORITES / BOOKMARKS (المفضلة — 4 تبويبات)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    bookmarks: List<BookmarkEntity>,
    onOpenSign: (String) -> Unit,
    onOpenLesson: (Int) -> Unit,
    onOpenSituations: () -> Unit,
    onRemoveBookmark: (BookmarkEntity) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = listOf(
        "QUESTION" to "الأسئلة",
        "SIGN" to "الإشارات",
        "LESSON" to "الدروس",
        "SITUATION" to "الوضعيات"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    val currentType = tabs[selectedTab].first
    val filtered = remember(bookmarks, currentType) {
        bookmarks.filter { it.itemType == currentType }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("المفضلة والمحفوظات (${bookmarks.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, (_, label) ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لا توجد عناصر محفوظة في هذا القسم حالياً.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.itemKey }) { bm ->
                        Card(
                            onClick = {
                                when (bm.itemType) {
                                    "SIGN" -> onOpenSign(bm.itemId)
                                    "LESSON" -> bm.itemId.toIntOrNull()?.let { onOpenLesson(it) }
                                    "SITUATION" -> onOpenSituations()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.titlePreview, fontWeight = FontWeight.Bold)
                                    if (bm.subtitlePreview.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(bm.subtitlePreview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onRemoveBookmark(bm) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = DzCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 5. UNIVERSAL SEARCH (البحث الشامل + سجل البحث)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalSearchScreen(
    results: UniversalSearchResults,
    history: List<SearchHistoryEntity>,
    onQueryChange: (String, Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSign: (String) -> Unit,
    onOpenLesson: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var input by remember { mutableStateOf(results.query) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("البحث الشامل") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        onQueryChange(it, false)
                    },
                    placeholder = { Text("ابحث في الأسئلة، الإشارات، الدروس والمصطلحات...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            if (input.isNotEmpty()) {
                                IconButton(onClick = {
                                    onQueryChange(input, true)
                                }) {
                                    Icon(Icons.Default.Check, contentDescription = "حفظ البحث")
                                }
                                IconButton(onClick = {
                                    input = ""
                                    onQueryChange("", false)
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (input.isBlank() && history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عمليات البحث الأخيرة", fontWeight = FontWeight.Bold)
                        TextButton(onClick = onClearHistory) { Text("مسح السجل") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history, key = { it.query }) { h ->
                            AssistChip(
                                onClick = {
                                    input = h.query
                                    onQueryChange(h.query, false)
                                },
                                label = { Text(h.query) },
                                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            if (results.signs.isNotEmpty()) {
                item { Text("إشارات المرور (${results.signs.size})", fontWeight = FontWeight.ExtraBold, color = DzEmerald) }
                items(results.signs.take(8), key = { "s_${it.id}" }) { s ->
                    Card(onClick = {
                        onQueryChange(input, true)
                        onOpenSign(s.id)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${s.nameAr} — ${s.nameFr}", fontWeight = FontWeight.Bold)
                            Text(s.meaning, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (results.lessons.isNotEmpty()) {
                item { Text("الدروس (${results.lessons.size})", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) }
                items(results.lessons.take(8), key = { "l_${it.id}" }) { l ->
                    Card(onClick = {
                        onQueryChange(input, true)
                        onOpenLesson(l.id)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("الدرس ${l.orderIndex}: ${l.titleAr}", fontWeight = FontWeight.Bold)
                            Text(l.summary, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (results.terms.isNotEmpty()) {
                item { Text("المصطلحات عربي/فرنسي (${results.terms.size})", fontWeight = FontWeight.ExtraBold) }
                items(results.terms.take(10), key = { "t_${it.id}" }) { t ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${t.termAr} — ${t.termFr}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(t.definitionAr, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            if (results.questions.isNotEmpty()) {
                item { Text("بنك الأسئلة (${results.questions.size})", fontWeight = FontWeight.ExtraBold) }
                items(results.questions.take(15), key = { "q_${it.id}" }) { q ->
                    val opts = q.optionsList()
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.questionAr, fontWeight = FontWeight.Bold)
                            Text("الجواب الصحيح: ${opts.getOrElse(q.correctIndex) { "" }}", color = DzEmerald, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(q.explanationAr, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 6. BILINGUAL ARABIC-FRENCH DICTIONARY
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BilingualDictionaryScreen(
    terms: List<DictionaryTerm>,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("الكل") }
    val categories = remember(terms) { listOf("الكل") + terms.map { it.category }.distinct() }

    val filtered = remember(terms, query, selectedCat) {
        terms.filter {
            (selectedCat == "الكل" || it.category == selectedCat) &&
                (query.isBlank() || it.termAr.contains(query, true) || it.termFr.contains(query, true) || it.definitionAr.contains(query, true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("قاموس المصطلحات (عربي / Français)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث بالعربية أو الفرنسية (Priorité, Rond-point)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { c ->
                    FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c) })
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { t ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.termAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text(t.termFr, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(t.definitionAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 7. DRIVING LICENCE GUIDE & TRAFFIC VIOLATIONS SCREENS
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideChaptersScreen(
    screenTitle: String,
    chapters: List<GuideChapter>,
    canRequestAds: Boolean,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(chapters, key = { it.id }) { ch ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = ch.badgeOrRef,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(ch.titleAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text(ch.contentAr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                AdMobBannerSlot(canRequestAds = canRequestAds)
            }
        }
    }
}

// =============================================================================
// 8. OFFLINE AI DRIVING TEACHER (المعلم الذكي لقانون المرور)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiDrivingTeacherScreen(
    messages: List<AiChatMessage>,
    onSendQuestion: (String) -> Unit,
    onBack: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "من له الأولوية في الدوار؟",
        "ما الفرق بين التوقف والوقوف؟",
        "متى يسمح بالتجاوز؟",
        "ما هي حدود السرعة في المطر والرخصة الاختبارية؟",
        "ما الفرق بين قف وأترك المرور؟",
        "ما الأضواء الواجبة في الضباب؟",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("المعلم الذكي لقانون المرور") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("اكتب سؤالك حول قانون المرور الجزائري...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendQuestion(input)
                                input = ""
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال")
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { qp ->
                        AssistChip(
                            onClick = { onSendQuestion(qp) },
                            label = { Text(qp, fontSize = 12.sp) }
                        )
                    }
                }
            }

            items(messages) { msg ->
                val align = if (msg.isUser) Alignment.End else Alignment.Start
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = msg.text,
                                fontWeight = FontWeight.Bold,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (msg.legalNote.isNotBlank()) {
                                Text(
                                    text = msg.legalNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (msg.adviceNote.isNotBlank()) {
                                HorizontalDivider()
                                Text(
                                    text = msg.adviceNote,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 9. ACHIEVEMENTS & GAMIFICATION SCREEN (الإنجازات والمستويات)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    achievements: List<AchievementEntity>,
    xpPoints: Int,
    levelTitle: String,
    levelProgress: Float,
    streakDays: Int,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإنجازات والأوسمة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3730A3))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("المستوى الحالي: $levelTitle", color = DzGold, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                                Text("إجمالي النقاط: $xpPoints XP • السلسلة: $streakDays يوم", color = Color.White)
                            }
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = DzGold, modifier = Modifier.size(44.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                            color = DzGold,
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                }
            }

            items(achievements, key = { it.id }) { ach ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (ach.isUnlocked) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (ach.isUnlocked) DzGold else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (ach.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (ach.isUnlocked) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ach.titleAr, fontWeight = FontWeight.ExtraBold)
                                Text("+${ach.xpReward} XP", color = DzEmerald, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            Text(ach.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (ach.currentValue.toFloat() / ach.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = if (ach.isUnlocked) DzEmerald else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
