package com.autoquizdz.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.data.repository.QuizModeType
import com.autoquizdz.app.ui.components.RoadSituationIllustration
import com.autoquizdz.app.ui.components.TrafficSignIllustration
import com.autoquizdz.app.ui.theme.*
import com.autoquizdz.app.viewmodel.ActiveQuizSession
import com.autoquizdz.app.voice.VoicePlaybackState
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsHubScreen(
    lessons: List<LessonEntity>,
    wrongQuestionsCount: Int,
    bonusHintsCount: Int,
    todayChallenge: DailyChallengeEntity?,
    recentResults: List<QuizResultEntity>,
    onStartMode: (QuizModeType, Int, String, Int, Int, String) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onOpenWrongAnswersReview: () -> Unit,
    onOpenSmartRevision: () -> Unit,
) {
    var showLessonPicker by remember { mutableStateOf(false) }
    var showDifficultyPicker by remember { mutableStateOf(false) }
    var showExamSimConfig by remember { mutableStateOf(false) }

    if (showLessonPicker) {
        AlertDialog(
            onDismissRequest = { showLessonPicker = false },
            title = { Text("اختر الدرس للاختبار") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(lessons, key = { it.id }) { les ->
                        ListItem(
                            headlineContent = { Text("${les.orderIndex}. ${les.titleAr}") },
                            supportingContent = { Text("المستوى: ${les.level}") },
                            modifier = Modifier.clickable {
                                showLessonPicker = false
                                onStartMode(
                                    QuizModeType.BY_LESSON,
                                    les.id,
                                    "",
                                    12,
                                    0,
                                    "اختبار: ${les.titleAr}"
                                )
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLessonPicker = false }) { Text("إلغاء") }
            }
        )
    }

    if (showDifficultyPicker) {
        AlertDialog(
            onDismissRequest = { showDifficultyPicker = false },
            title = { Text("اختر مستوى الصعوبة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "سهل" to "أسئلة أساسية ومباشرة لبناء الثقة",
                        "متوسط" to "وضعيات قياسية مطابقة لمستوى الامتحان",
                        "صعب" to "تقاطعات مركبة وحالات استثنائية دقيقة"
                    ).forEach { (diff, desc) ->
                        Card(
                            onClick = {
                                showDifficultyPicker = false
                                onStartMode(QuizModeType.BY_DIFFICULTY, -1, diff, 15, 720, "اختبار مستوى: $diff")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("مستوى $diff", fontWeight = FontWeight.Bold)
                                Text(desc, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDifficultyPicker = false }) { Text("إلغاء") }
            }
        )
    }

    if (showExamSimConfig) {
        ExamSimulatorBriefingDialog(
            onDismiss = { showExamSimConfig = false },
            onStartSimulation = { qCount, minutes ->
                showExamSimConfig = false
                onStartMode(
                    QuizModeType.FINAL_EXAM_SIM,
                    -1,
                    "",
                    qCount,
                    minutes * 60,
                    "محاكاة الامتحان ($qCount سؤالاً)"
                )
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = Color(0xFF4338CA),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "مركز الاختبارات والمحاكاة",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "16 وضع تدريب ومحاكاة من بنك يضم أكثر من 1,000 سؤال جزائري",
                        color = Color.White.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))

                    // Primary Official Exam Simulator Card
                    Card(
                        onClick = { showExamSimConfig = true },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEEF2FF),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = Color(0xFF4338CA))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اختبار المحاكاة النهائية (امتحان تجريبي)",
                                    color = Color(0xFF1E1B4B),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp
                                )
                                Text(
                                    text = "واجهة امتحان خالية من المشتتات مع مؤقت وتصحيح نهائي شامل",
                                    color = Color(0xFF475569),
                                    fontSize = 12.sp
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFF4338CA))
                        }
                    }
                }
            }
        }

        // Voluntary Rewarded Ad Bonus Hints Card (100% Optional)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تلميحات المساعدة المتاحة: $bonusHintsCount تلميح",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "اختياري: شاهد إعلاناً قصيراً للحصول على +3 تلميحات إضافية و+40 XP",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onWatchRewardedAd,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مكافأة")
                    }
                }
            }
        }

        // Quick Smart Revision & Wrong Answers strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSmartRevision,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("المراجعة الذكية")
                }
                OutlinedButton(
                    onClick = onOpenWrongAnswersReview,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("أخطائي ($wrongQuestionsCount)")
                }
            }
        }

        // All 16 Quiz Modes List
        items(QuizModeType.entries) { mode ->
            Card(
                onClick = {
                    when (mode) {
                        QuizModeType.BY_LESSON -> showLessonPicker = true
                        QuizModeType.BY_DIFFICULTY -> showDifficultyPicker = true
                        QuizModeType.FINAL_EXAM_SIM -> showExamSimConfig = true
                        else -> onStartMode(mode, -1, "", -1, -1, mode.titleAr)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (mode.isOfficialSim) Color(0xFF4338CA).copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (mode) {
                                    QuizModeType.SIGNS_ONLY -> Icons.Default.Traffic
                                    QuizModeType.PRIORITY_ONLY, QuizModeType.INTERSECTIONS -> Icons.Default.CompareArrows
                                    QuizModeType.MECHANICS -> Icons.Default.Build
                                    QuizModeType.SAFETY -> Icons.Default.HealthAndSafety
                                    QuizModeType.WRONG_PREV -> Icons.Default.Replay
                                    QuizModeType.DAILY_CHALLENGE -> Icons.Default.EmojiEvents
                                    QuizModeType.FINAL_EXAM_SIM -> Icons.Default.AssignmentTurnedIn
                                    else -> Icons.Default.Quiz
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = mode.titleAr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (mode == QuizModeType.DAILY_CHALLENGE && todayChallenge?.isClaimed == true) {
                                Spacer(Modifier.width(8.dp))
                                Surface(color = DzEmerald.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DzEmerald, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "مكتمل اليوم",
                                            color = DzEmerald,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = mode.subtitleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${mode.defaultCount} س",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (recentResults.isNotEmpty()) {
            item {
                Text(
                    text = "آخر نتائج اختباراتك",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            items(recentResults.take(4), key = { it.id }) { res ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(res.modeTitleAr, fontWeight = FontWeight.Bold)
                            Text(
                                "صحيح: ${res.correctCount}/${res.totalQuestions} • المدة: ${formatDurationSeconds(res.durationSeconds)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${res.scorePercent}%",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = if (res.scorePercent >= 75) DzEmerald else DzCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamSimulatorBriefingDialog(
    onDismiss: () -> Unit,
    onStartSimulation: (Int, Int) -> Unit,
) {
    var selectedConfig by remember { mutableIntStateOf(0) }
    val configs = listOf(
        Triple(30, 25, "محاكاة قياسية (30 سؤالاً — 25 دقيقة)"),
        Triple(40, 35, "محاكاة شاملة مكثفة (40 سؤالاً — 35 دقيقة)"),
        Triple(20, 15, "محاكاة سريعة مركزة (20 سؤالاً — 15 دقيقة)"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعليمات محاكي الامتحان النظري", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "• هذه محاكاة تدريبية مصممة لإعدادك لظروف الامتحان النظري بدون أي إعلانات أو مشتتات.\n" +
                        "• لا يظهر التصحيح الفوري أثناء الإجابة؛ بل تحسب النتيجة التفصيلية عند التسليم النهائي.\n" +
                        "• يمكنك وضع علامة (مراجعة لاحقاً) على أي سؤال والتنقل بحرية قبل التسليم.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text("اختر إعداد المحاكاة التدريبية:", fontWeight = FontWeight.Bold)
                configs.forEachIndexed { idx, (_, _, label) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedConfig == idx) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedConfig = idx }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedConfig == idx, onClick = { selectedConfig = idx })
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cfg = configs[selectedConfig]
                onStartSimulation(cfg.first, cfg.second)
            }) {
                Text("بدء الامتحان الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveQuizScreen(
    session: ActiveQuizSession,
    allSigns: List<TrafficSignEntity>,
    bookmarks: List<BookmarkEntity>,
    bonusHintsCount: Int,
    voiceState: VoicePlaybackState,
    voiceEnabled: Boolean,
    onSelectOption: (Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onToggleFlag: () -> Unit,
    onUseHint: () -> Unit,
    onToggleBookmarkQuestion: (QuestionEntity) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSubmitQuiz: () -> Unit,
    onExitAndClose: () -> Unit,
    onRetrySameMode: () -> Unit,
    onPracticeWrongAnswers: () -> Unit,
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showQuestionGrid by remember { mutableStateOf(false) }

    BackHandler(enabled = !session.isCompleted) {
        showExitConfirm = true
    }

    if (session.isCompleted && session.finishedResult != null) {
        QuizResultsSummaryView(
            session = session,
            result = session.finishedResult,
            onRetry = onRetrySameMode,
            onReviewMistakesQuiz = onPracticeWrongAnswers,
            onDone = onExitAndClose,
        )
        return
    }

    val currentQ = session.currentQuestion ?: return
    val options = currentQ.optionsList()
    val chosenIdx = session.selectedAnswers[currentQ.id]
    val hasAnswered = chosenIdx != null
    val eliminatedIdx = session.eliminatedOptionForQuestion[currentQ.id]
    val isFlagged = currentQ.id in session.flaggedQuestionIds
    val isBookmarked = remember(bookmarks, currentQ.id) {
        bookmarks.any { it.itemKey == "QUESTION:${currentQ.id}" }
    }
    val linkedSign = remember(currentQ.signId, allSigns) {
        if (currentQ.signId.isBlank()) null else allSigns.firstOrNull { it.id == currentQ.signId }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("إنهاء الاختبار الحالي؟") },
            text = { Text("إذا غادرت الآن قبل التسليم فلن يتم احتساب نتيجة هذا الاختبار. هل تريد المغادرة؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onExitAndClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DzCrimson)
                ) { Text("مغادرة الاختبار") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("متابعة الإجابة") }
            }
        )
    }

    if (showSubmitConfirm) {
        val unansweredCount = session.questions.size - session.selectedAnswers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("تأكيد تسليم الإجابات") },
            text = {
                Text(
                    buildString {
                        append("أجبت عن ${session.selectedAnswers.size} من أصل ${session.questions.size} سؤالاً.")
                        if (unansweredCount > 0) {
                            append("\nتنبيه: لديك $unansweredCount سؤال بدون إجابة!")
                        }
                        if (session.flaggedQuestionIds.isNotEmpty()) {
                            append("\nلديك ${session.flaggedQuestionIds.size} سؤال معلّم للمراجعة.")
                        }
                        append("\nهل تريد إنهاء الاختبار وعرض النتيجة؟")
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    onSubmitQuiz()
                }) { Text("تسليم وعرض النتيجة") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("مراجعة الأسئلة") }
            }
        )
    }

    if (showQuestionGrid) {
        ModalBottomSheet(onDismissRequest = { showQuestionGrid = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("خريطة الأسئلة (${session.selectedAnswers.size}/${session.questions.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    itemsIndexed(session.questions) { idx, q ->
                        val ans = session.selectedAnswers[q.id]
                        val flagged = q.id in session.flaggedQuestionIds
                        val bg = when {
                            idx == session.currentIndex -> MaterialTheme.colorScheme.primary
                            flagged -> Color(0xFFF59E0B)
                            ans != null -> DzEmerald
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (idx == session.currentIndex || flagged || ans != null) Color.White else MaterialTheme.colorScheme.onSurface
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            modifier = Modifier
                                .height(44.dp)
                                .clickable {
                                    showQuestionGrid = false
                                    onNavigateQuestion(idx)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${idx + 1}", color = fg, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(session.titleAr, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "السؤال ${session.currentIndex + 1} من ${session.questions.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showExitConfirm = true }) {
                        Icon(Icons.Default.Close, contentDescription = "خروج")
                    }
                },
                actions = {
                    if (session.totalTimeSeconds > 0) {
                        val urgent = session.remainingSeconds <= 60
                        Surface(
                            color = if (urgent) DzCrimson.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = if (urgent) DzCrimson else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatDurationSeconds(session.remainingSeconds),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = if (urgent) DzCrimson else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showQuestionGrid = true }) {
                        Icon(Icons.Default.GridView, contentDescription = "خريطة الأسئلة")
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigateQuestion(session.currentIndex - 1) },
                        enabled = session.currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.42f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("السابق")
                    }

                    val isLast = session.currentIndex == session.questions.lastIndex
                    Button(
                        onClick = {
                            if (isLast) {
                                showSubmitConfirm = true
                            } else {
                                onNavigateQuestion(session.currentIndex + 1)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLast) DzEmerald else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isLast) "إنهاء وتسليم الاختبار" else "السؤال التالي",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (isLast) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (session.currentIndex + 1).toFloat() / session.questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = DzEmerald
            )

            // Action Toolbar: Category + Difficulty + Flag + Bookmark + Hint + Voice TTS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            text = CategoryCatalog.questionCategoryAr(currentQ.category),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                        Text(
                            text = currentQ.difficulty,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Row {
                    IconButton(onClick = onToggleFlag) {
                        Icon(
                            if (isFlagged) Icons.Default.Flag else Icons.Default.OutlinedFlag,
                            contentDescription = "تعليم للمراجعة",
                            tint = if (isFlagged) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onToggleBookmarkQuestion(currentQ) }) {
                        Icon(
                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "حفظ السؤال",
                            tint = if (isBookmarked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (session.isPracticeImmediateFeedback && !hasAnswered && bonusHintsCount > 0 && eliminatedIdx == null) {
                        IconButton(onClick = onUseHint) {
                            Icon(Icons.Default.Lightbulb, contentDescription = "تلميح حذف إجابة خاطئة", tint = Color(0xFFD97706))
                        }
                    }
                    if (voiceEnabled) {
                        IconButton(onClick = {
                            if (voiceState == VoicePlaybackState.SPEAKING) {
                                onStopSpeak()
                            } else {
                                val fullRead = buildString {
                                    append(currentQ.questionAr)
                                    options.forEachIndexed { idx, opt ->
                                        append(". الخيار ${idx + 1}: $opt")
                                    }
                                }
                                onSpeak(fullRead)
                            }
                        }) {
                            Icon(
                                if (voiceState == VoicePlaybackState.SPEAKING) Icons.Default.StopCircle else Icons.Default.VolumeUp,
                                contentDescription = "قراءة السؤال صوتياً",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Resolve Sign or Photorealistic Road Test Illustration for Visual & Situational Questions
            val inferredDiagram = remember(currentQ.id, currentQ.diagramType, currentQ.signId) {
                when {
                    currentQ.diagramType.isNotBlank() -> currentQ.diagramType
                    currentQ.signId.isNotBlank() -> ""
                    currentQ.questionAr.contains("عون") && (currentQ.questionAr.contains("ضوء") || currentQ.questionAr.contains("ملتقى")) -> "POLICE_VS_GREEN_LIGHT"
                    currentQ.questionAr.contains("دوار") || currentQ.questionAr.contains("محور دوراني") -> "ROUNDABOUT_YIELD"
                    currentQ.questionAr.contains("إسعاف") || currentQ.questionAr.contains("تدخل استعجالي") -> "EMERGENCY_VEHICLE"
                    currentQ.questionAr.contains("ممر الراجلين") || currentQ.questionAr.contains("عبور الراجلين") -> "PEDESTRIAN_CROSSING"
                    currentQ.questionAr.contains("مسلك التسارع") || currentQ.category == "highway" -> "HIGHWAY_MERGE"
                    currentQ.questionAr.contains("ضباب") -> "FOG_DRIVING_LIGHTS"
                    currentQ.category == "overtaking" -> "OVERTAKE_MIXED_LINE"
                    currentQ.category == "intersections" || currentQ.category == "priority" -> "CROSS_RIGHT_PRIORITY_2"
                    else -> ""
                }
            }

            if (linkedSign != null || inferredDiagram.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (linkedSign != null) MaterialTheme.colorScheme.surface else Color(0xFF0E1B33)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (linkedSign != null) 16.dp else 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (linkedSign != null) {
                            TrafficSignIllustration(
                                visualCode = linkedSign.visualCode,
                                modifier = Modifier.size(if (linkedSign.visualCode.startsWith("PO_")) 168.dp else 132.dp)
                            )
                        } else {
                            RoadSituationIllustration(
                                diagramType = inferredDiagram,
                                height = 188.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Question Prompt Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentQ.questionAr,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(18.dp)
                )
            }

            // Options List
            val arabicLetters = listOf("أ", "ب", "ج", "د")
            options.forEachIndexed { idx, optText ->
                val isEliminated = eliminatedIdx == idx
                val showImmediateResult = session.isPracticeImmediateFeedback && hasAnswered
                val isChosen = chosenIdx == idx
                val isRightOption = idx == currentQ.correctIndex

                val containerColor = when {
                    showImmediateResult && isRightOption -> DzEmerald.copy(alpha = 0.18f)
                    showImmediateResult && isChosen && !isRightOption -> DzCrimson.copy(alpha = 0.18f)
                    !showImmediateResult && isChosen -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    showImmediateResult && isRightOption -> DzEmerald
                    showImmediateResult && isChosen && !isRightOption -> DzCrimson
                    !showImmediateResult && isChosen -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = containerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable(enabled = !isEliminated && (!session.isPracticeImmediateFeedback || !hasAnswered)) {
                            onSelectOption(idx)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = borderColor.copy(alpha = 0.22f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = arabicLetters.getOrElse(idx) { "${idx + 1}" },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isChosen || (showImmediateResult && isRightOption)) FontWeight.Bold else FontWeight.Normal,
                            textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (isEliminated) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (showImmediateResult && isRightOption) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DzEmerald)
                        } else if (showImmediateResult && isChosen && !isRightOption) {
                            Icon(Icons.Default.Cancel, contentDescription = null, tint = DzCrimson)
                        }
                    }
                }
            }

            // Immediate Explanation in Practice Mode
            if (session.isPracticeImmediateFeedback && hasAnswered) {
                val gotItRight = chosenIdx == currentQ.correctIndex
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (gotItRight) DzEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (gotItRight) "إجابة صحيحة! أحسنت" else "توضيح القاعدة الصحيحة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (gotItRight) DzEmerald else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            if (voiceEnabled) {
                                IconButton(onClick = { onSpeak(currentQ.explanationAr) }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = "سماع الشرح")
                                }
                            }
                        }
                        Text(
                            text = currentQ.explanationAr,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            if (!session.isPracticeImmediateFeedback) {
                TextButton(
                    onClick = { showSubmitConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسليم الامتحان الآن")
                }
            }
        }
    }
}

@Composable
private fun QuizResultsSummaryView(
    session: ActiveQuizSession,
    result: QuizResultEntity,
    onRetry: () -> Unit,
    onReviewMistakesQuiz: () -> Unit,
    onDone: () -> Unit,
) {
    var showOnlyMistakes by remember { mutableStateOf(false) }
    val categoryBreakdown = remember(result.categoryBreakdownJson) {
        val list = mutableListOf<Pair<String, String>>()
        try {
            val obj = JSONObject(result.categoryBreakdownJson)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                list.add(CategoryCatalog.questionCategoryAr(k) to obj.getString(k))
            }
        } catch (_: Exception) {
        }
        list
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (result.scorePercent >= 75) listOf(DzEmeraldDark, DzEmerald)
                                else listOf(Color(0xFFB45309), Color(0xFFDC2626))
                            )
                        )
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = result.modeTitleAr,
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${result.scorePercent}%",
                        color = Color.White,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = when {
                            result.scorePercent >= 90 -> "أداء ممتاز! جاهزيتك عالية جداً"
                            result.scorePercent >= 75 -> "نتيجة جيدة جداً! واصل تثبيت المعلومات"
                            else -> "تحتاج لمراجعة الأخطاء وإعادة المحاولة"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    if (result.isOfficialSim) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "(نتيجة محاكاة تدريبية — راجع أخطاءك بالأسفل)",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResultStatBox("صحيحة", "${result.correctCount}")
                        ResultStatBox("خاطئة", "${result.wrongCount}")
                        ResultStatBox("غير مجاب", "${result.unansweredCount}")
                        ResultStatBox("الوقت", formatDurationSeconds(result.durationSeconds))
                    }
                }
            }
        }

        // Category Performance Breakdown
        if (categoryBreakdown.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("الأداء حسب المحاور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        categoryBreakdown.forEach { (catAr, ratio) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(catAr, style = MaterialTheme.typography.bodyMedium)
                                Text(ratio, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة الاختبار")
                }
                if (result.wrongCount > 0) {
                    Button(
                        onClick = onReviewMistakesQuiz,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اختبار أخطائي")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("العودة إلى قائمة الاختبارات")
            }
        }

        // Answer Review Filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مراجعة الأسئلة والشروحات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = showOnlyMistakes,
                    onClick = { showOnlyMistakes = !showOnlyMistakes },
                    label = { Text("الأخطاء وغير المجاب فقط") }
                )
            }
        }

        val reviewList = session.questions.filter { q ->
            val sel = session.selectedAnswers[q.id]
            !showOnlyMistakes || sel == null || sel != q.correctIndex
        }

        items(reviewList, key = { it.id }) { q ->
            val sel = session.selectedAnswers[q.id]
            val opts = q.optionsList()
            val isOk = sel == q.correctIndex
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(q.questionAr, fontWeight = FontWeight.Bold)
                    Text(
                        text = "إجابتك: ${if (sel != null && sel in opts.indices) opts[sel] else "بدون إجابة"}",
                        color = if (isOk) DzEmerald else DzCrimson,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    if (!isOk) {
                        Text(
                            text = "الإجابة الصحيحة: ${opts.getOrElse(q.correctIndex) { "" }}",
                            color = DzEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "الشرح: ${q.explanationAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp)
    }
}

fun formatDurationSeconds(totalSec: Int): String {
    val m = (totalSec / 60).coerceAtLeast(0)
    val s = (totalSec % 60).coerceAtLeast(0)
    return "%02d:%02d".format(java.util.Locale.US, m, s)
}
