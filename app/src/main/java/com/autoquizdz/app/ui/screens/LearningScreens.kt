package com.autoquizdz.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.ads.AdMobBannerSlot
import com.autoquizdz.app.data.local.BookmarkEntity
import com.autoquizdz.app.data.local.LessonEntity
import com.autoquizdz.app.data.local.TrafficSignEntity
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.ui.components.TrafficSignIllustration
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzRoyalBlue
import com.autoquizdz.app.voice.VoicePlaybackState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningCenterScreen(
    lessons: List<LessonEntity>,
    bookmarks: List<BookmarkEntity>,
    canRequestAds: Boolean,
    onOpenLesson: (Int) -> Unit,
    onOpenRoadSituations: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenAiTeacher: () -> Unit,
) {
    val levels = listOf("الكل", "مبتدئ", "متوسط", "متقدم")
    var selectedLevel by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }

    val completedCount = remember(lessons) { lessons.count { it.isCompleted } }
    val filtered = remember(lessons, selectedLevel, searchQuery) {
        lessons.filter { lesson ->
            val levelOk = selectedLevel == "الكل" || lesson.level == selectedLevel
            val qOk = searchQuery.isBlank() ||
                lesson.titleAr.contains(searchQuery, ignoreCase = true) ||
                lesson.summary.contains(searchQuery, ignoreCase = true)
            levelOk && qOk
        }
    }
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.itemKey }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header banner
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "مركز التعلم — قانون المرور",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "أكملت $completedCount من أصل ${lessons.size} درساً منظماً",
                            color = Color.White.copy(alpha = 0.90f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (lessons.isEmpty()) "0%" else "${(completedCount * 100) / lessons.size}%",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث في الدروس الـ 24...") },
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

        // Level filter chips + Extra Learning tools row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(levels) { lvl ->
                FilterChip(
                    selected = selectedLevel == lvl,
                    onClick = { selectedLevel = lvl },
                    label = { Text(lvl, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedLevel == lvl) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
            item {
                AssistChip(
                    onClick = onOpenRoadSituations,
                    label = { Text("الوضعيات المصورة") },
                    leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(17.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenDictionary,
                    label = { Text("قاموس عربي/فرنسي") },
                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(17.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenAiTeacher,
                    label = { Text("المعلم الذكي") },
                    leadingIcon = { Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(17.dp)) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { lesson ->
                val isSaved = "LESSON:${lesson.id}" in bookmarkedKeys
                Card(
                    onClick = { onOpenLesson(lesson.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (lesson.isCompleted) DzEmerald.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (lesson.isCompleted) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DzEmerald)
                                } else {
                                    Text(
                                        text = "${lesson.orderIndex}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when (lesson.level) {
                                        "مبتدئ" -> Color(0xFFD1FAE5)
                                        "متوسط" -> Color(0xFFDBEAFE)
                                        else -> Color(0xFFFEF3C7)
                                    }
                                ) {
                                    Text(
                                        text = lesson.level,
                                        color = Color(0xFF0F172A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = CategoryCatalog.questionCategoryAr(lesson.category),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = lesson.titleAr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lesson.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSaved) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = "محفوظ",
                                tint = Color(0xFFEC4899),
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                AdMobBannerSlot(canRequestAds = canRequestAds)
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lesson: LessonEntity,
    totalLessons: Int,
    allSigns: List<TrafficSignEntity>,
    isBookmarked: Boolean,
    voiceState: VoicePlaybackState,
    voiceEnabled: Boolean,
    onBack: () -> Unit,
    onToggleCompleted: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onReplaySpeak: () -> Unit,
    onOpenSign: (String) -> Unit,
    onNavigateLesson: (Int) -> Unit,
    onStartLessonQuiz: (Int) -> Unit,
) {
    val relatedSigns = remember(lesson.relatedSignIds, allSigns) {
        val ids = lesson.relatedSignIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        allSigns.filter { it.id in ids }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "الدرس ${lesson.orderIndex}: ${lesson.titleAr}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        onStopSpeak()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "حفظ في المفضلة",
                            tint = if (isBookmarked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurface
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner for Lesson
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DzRoyalBlue, DzEmerald)))
                        .padding(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                            Text(
                                text = "المستوى: ${lesson.level}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                            Text(
                                text = CategoryCatalog.questionCategoryAr(lesson.category),
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = lesson.titleAr,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                }
            }

            // Voice Learning Toolbar (Play / Stop / Replay)
            if (voiceEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (voiceState == VoicePlaybackState.SPEAKING) "جارٍ القراءة الصوتية..."
                                else "الاستماع لشرح الدرس صوتياً",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Row {
                            if (voiceState == VoicePlaybackState.SPEAKING) {
                                IconButton(onClick = onStopSpeak) {
                                    Icon(Icons.Default.StopCircle, contentDescription = "إيقاف")
                                }
                            } else {
                                IconButton(onClick = {
                                    onSpeak("${lesson.titleAr}. ${lesson.summary}. ${lesson.detailedExplanation}. ${lesson.importantLegalNote}")
                                }) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = "تشغيل")
                                }
                            }
                            IconButton(onClick = onReplaySpeak) {
                                Icon(Icons.Default.Replay, contentDescription = "إعادة")
                            }
                        }
                    }
                }
            }

            // Detailed Educational Explanation Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("الشرح التفصيلي", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = lesson.detailedExplanation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Official Verified Algerian Rule Box (Clearly Distinguished)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "قاعدة قانونية ومعلومة مهمة (التشريع الجزائري)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lesson.importantLegalNote,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // Practical Road Example
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = DzEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("مثال تطبيقي من الطريق", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lesson.practicalExample,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Related Traffic Signs
            if (relatedSigns.isNotEmpty()) {
                Text(
                    text = "إشارات المرور المرتبطة بالدرس",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(relatedSigns, key = { it.id }) { sign ->
                        Card(
                            onClick = { onOpenSign(sign.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.width(150.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                TrafficSignIllustration(
                                    visualCode = sign.visualCode,
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = sign.nameAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Mark as Completed + Lesson Short Quiz Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onToggleCompleted(!lesson.isCompleted) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (lesson.isCompleted) DzEmerald else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(
                        if (lesson.isCompleted) Icons.Default.CheckCircle else Icons.Default.Done,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (lesson.isCompleted) "مكتمل ✓" else "تحديد كمكتمل")
                }

                Button(
                    onClick = { onStartLessonQuiz(lesson.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Quiz, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("اختبار الدرس")
                }
            }

            // Previous & Next Lesson Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { onNavigateLesson(lesson.id - 1) },
                    enabled = lesson.id > 1,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("الدرس السابق")
                }

                OutlinedButton(
                    onClick = { onNavigateLesson(lesson.id + 1) },
                    enabled = lesson.id < totalLessons,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("الدرس التالي")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(17.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
