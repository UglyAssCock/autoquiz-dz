package com.autoquizdz.app.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.BuildConfig
import com.autoquizdz.app.R
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.preferences.FontScaleMode
import com.autoquizdz.app.data.preferences.ThemeMode
import com.autoquizdz.app.data.preferences.UserSettingsAndProfile
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzGold
import com.autoquizdz.app.ui.theme.DzRoyalBlue

// =============================================================================
// 1. MY PROFILE & STATISTICS SCREEN (حسابي وإحصائياتي)
// =============================================================================
@Composable
fun ProfileAndStatsScreen(
    settings: UserSettingsAndProfile,
    userAnswers: List<UserAnswerEntity>,
    lessons: List<LessonEntity>,
    quizResults: List<QuizResultEntity>,
    simulatorResults: List<SimulatorResultEntity>,
    achievements: List<AchievementEntity>,
    categoryAccuracy: List<CategoryAccuracyTuple>,
    onUpdateProfile: (String, Int, Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onResetProgress: () -> Unit,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val totalAnswered = userAnswers.size
    val correctCount = remember(userAnswers) { userAnswers.count { it.isCorrect } }
    val wrongCount = (totalAnswered - correctCount).coerceAtLeast(0)
    val accuracyPct = if (totalAnswered > 0) (correctCount * 100) / totalAnswered else 0
    val completedLessons = remember(lessons) { lessons.count { it.isCompleted } }
    val bestExamScore = remember(quizResults) { quizResults.maxOfOrNull { it.scorePercent } ?: 0 }
    val unlockedBadges = remember(achievements) { achievements.count { it.isUnlocked } }

    val avatarEmojis = listOf("🚗", "🏁", "🛡️", "⭐", "🎓", "🚦")

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(settings.username) }
        var chosenAvatar by remember { mutableIntStateOf(settings.avatarIndex) }
        var goalInput by remember { mutableIntStateOf(settings.dailyGoalQuestions) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("الاسم أو اللقب") },
                        singleLine = true
                    )
                    Text("اختر الرمز الشخصي:", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        avatarEmojis.forEachIndexed { idx, emoji ->
                            Surface(
                                shape = CircleShape,
                                color = if (chosenAvatar == idx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { chosenAvatar = idx }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                    Text("الهدف اليومي للأسئلة: $goalInput سؤالاً", fontWeight = FontWeight.Bold)
                    Slider(
                        value = goalInput.toFloat(),
                        onValueChange = { goalInput = it.toInt() },
                        valueRange = 10f..60f,
                        steps = 4
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(nameInput, chosenAvatar, goalInput)
                    showEditDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تأكيد إعادة تعيين التقدم") },
            text = { Text("هل أنت متأكد من مسح كافة إجاباتك ونتائج الاختبارات ونقاط XP والبدء من الصفر؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DzCrimson)
                ) { Text("نعم، إعادة التعيين") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DzRoyalBlue, DzEmerald)))
                        .statusBarsPadding()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حسابي وإحصائياتي", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.background(Color.White.copy(alpha = 0.18f), CircleShape)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(avatarEmojis.getOrElse(settings.avatarIndex) { "🚗" }, fontSize = 30.sp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(settings.username, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "المستوى ${settings.levelInfo.levelNumber}: ${settings.levelInfo.titleAr} • ${settings.xpPoints} XP",
                                color = DzGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text("سلسلة التعلم: ${settings.dailyStreak} يوم (أفضل سلسلة: ${settings.bestStreak})", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                        }
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { settings.levelInfo.progressInLevel },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = DzGold,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }
        }

        // Core Metrics Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileMetricCard("الأسئلة المجابة", "$totalAnswered", Icons.Default.HelpOutline, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    ProfileMetricCard("نسبة النجاح", "$accuracyPct%", Icons.Default.Insights, DzEmerald, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileMetricCard("صحيحة / خاطئة", "$correctCount / $wrongCount", Icons.Default.CheckCircle, DzEmerald, Modifier.weight(1f))
                    ProfileMetricCard("أفضل نتيجة امتحان", "$bestExamScore%", Icons.Default.EmojiEvents, Color(0xFFD97706), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileMetricCard("الدروس المكتملة", "$completedLessons / ${lessons.size}", Icons.Default.MenuBook, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    ProfileMetricCard("الاختبارات والمحاكي", "${quizResults.size} / ${simulatorResults.size}", Icons.Default.DirectionsCar, Color(0xFF4F46E5), Modifier.weight(1f))
                }
            }
        }

        // Achievements shortcut
        item {
            Card(
                onClick = onOpenAchievements,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFFD97706))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("أوسمة الإنجاز المفتوحة", fontWeight = FontWeight.Bold)
                            Text("$unlockedBadges من أصل ${achievements.size} وسام", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
        }

        // Category performance
        if (categoryAccuracy.isNotEmpty()) {
            item {
                Text(
                    "أداؤك التفصيلي حسب الفئات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(categoryAccuracy, key = { it.category }) { ca ->
                val pct = if (ca.totalAnswered > 0) (ca.correctAnswered * 100) / ca.totalAnswered else 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(CategoryCatalog.questionCategoryAr(ca.category), fontWeight = FontWeight.SemiBold)
                            Text("$pct% (${ca.correctAnswered}/${ca.totalAnswered})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = if (pct >= 75) DzEmerald else DzCrimson
                        )
                    }
                }
            }
        }

        // Settings & Reset buttons
        item {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فتح إعدادات التطبيق والمظهر")
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DzCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إعادة تعيين التقدم والإحصائيات")
                }
            }
        }
    }
}

@Composable
private fun ProfileMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// =============================================================================
// 2. COMPREHENSIVE SETTINGS SCREEN (الإعدادات — Sections A, B, C, D)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettingsAndProfile,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleExitConfirm: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVoiceTts: (Boolean) -> Unit,
    onToggleFrenchTerms: (Boolean) -> Unit,
    onSelectFontScale: (FontScaleMode) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("سياسة الخصوصية وحماية البيانات") },
            text = {
                Text(
                    "• يعمل تطبيق أوتوكويز DZ (AutoQUIZ DZ) بدون اشتراط إنشاء حساب شخصي.\n" +
                        "• تُحفظ جميع إجاباتك، تقدمك في الدروس، وإعدادات المظهر محلياً على جهازك فقط.\n" +
                        "• يستخدم التطبيق حزمة Google AdMob الرسمية لعرض الإعلانات وفق سياسات الخصوصية والموافقة المعتمدة من Google.\n" +
                        "• عند نشر رابط سياسة الخصوصية الرسمي على الويب في إعداد الإصدار (PRIVACY_POLICY_URL) يفتح الرابط مباشرة في المتصفح."
                )
            },
            confirmButton = {
                if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) {
                    Button(onClick = {
                        showPrivacyDialog = false
                        openExternalUrlSafely(context, BuildConfig.PRIVACY_POLICY_URL)
                    }) { Text("فتح الرابط المنشور") }
                } else {
                    Button(onClick = { showPrivacyDialog = false }) { Text("حسناً") }
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_badge),
                        contentDescription = "AutoQUIZ DZ",
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("AutoQUIZ DZ — أوتوكويز DZ", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Text(
                    "منصة تعليمية جزائرية شاملة للتحضير للامتحان النظري لرخصة السياقة (قانون المرور، إشارات الطريق، الاختبارات، والمحاكي التفاعلي POV).\n\n" +
                        "الإصدار: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                        "الحزمة: ${context.packageName}\n" +
                        "تنويه: تطبيق تعليمي تدريبي مستقل يعتمد على قواعد قانون المرور الجزائري.\n" +
                        "© 2026 AutoQUIZ DZ. جميع الحقوق محفوظة.",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تأكيد إعادة تعيين التقدم") },
            text = { Text("سيتم تصفير سجل الإجابات والاختبارات ونقاط XP مع الاحتفاظ بإعدادات المظهر. هل أنت متأكد؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DzCrimson)
                ) { Text("تأكيد المسح") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات", fontWeight = FontWeight.ExtraBold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // -----------------------------------------------------------------
            // A. المظهر — Three-Way Theme Selector
            // -----------------------------------------------------------------
            item {
                SettingsSectionHeader("المظهر", Icons.Default.Palette)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "اختر مظهر التطبيق (يطبق فوراً ويُحفظ تلقائياً):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val options = listOf(
                            Triple(ThemeMode.SYSTEM, "تلقائي حسب النظام", Icons.Default.BrightnessAuto),
                            Triple(ThemeMode.LIGHT, "فاتح", Icons.Default.LightMode),
                            Triple(ThemeMode.DARK, "داكن", Icons.Default.DarkMode),
                        )
                        options.forEach { (mode, labelAr, icon) ->
                            val selected = settings.themeMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(mode) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = labelAr,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -----------------------------------------------------------------
            // B. التفضيلات — Preferences
            // -----------------------------------------------------------------
            item {
                SettingsSectionHeader("التفضيلات", Icons.Default.Tune)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        SettingsSwitchRow(
                            title = "إعدادات الإشعارات والتذكير اليومي",
                            subtitle = "تذكيرات محلية اختيارية للتحدي اليومي وسلسلة التعلم",
                            icon = Icons.Default.Notifications,
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(wantEnable)
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsSwitchRow(
                            title = "إعدادات الصوت والمؤثرات",
                            subtitle = "تفعيل المؤثرات التفاعلية داخل التطبيق",
                            icon = Icons.Default.VolumeUp,
                            checked = settings.soundEffectsEnabled,
                            onCheckedChange = onToggleSound
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsSwitchRow(
                            title = "التعلم الصوتي (قراءة الأسئلة والدروس)",
                            subtitle = "إظهار أزرار الاستماع الصوتي باللغة العربية",
                            icon = Icons.Default.RecordVoiceOver,
                            checked = settings.voiceTtsEnabled,
                            onCheckedChange = onToggleVoiceTts
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsSwitchRow(
                            title = "عرض المصطلحات الفرنسية المرادفة",
                            subtitle = "إظهار التسميات الفرنسية للإشارات والمصطلحات",
                            icon = Icons.Default.Translate,
                            checked = settings.showFrenchTerms,
                            onCheckedChange = onToggleFrenchTerms
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))

                        // Text size selector
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text("حجم النص", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FontScaleMode.entries.forEach { fm ->
                                    FilterChip(
                                        selected = settings.fontScaleMode == fm,
                                        onClick = { onSelectFontScale(fm) },
                                        label = { Text(fm.labelAr) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // -----------------------------------------------------------------
            // C. سلوك التطبيق — App Behavior (Exit Confirmation Toggle)
            // -----------------------------------------------------------------
            item {
                SettingsSectionHeader("سلوك التطبيق", Icons.Default.TouchApp)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsSwitchRow(
                            title = "تأكيد الخروج",
                            subtitle = "عرض رسالة تأكيد قبل الخروج من التطبيق.",
                            icon = Icons.Default.ExitToApp,
                            checked = settings.exitConfirmationEnabled,
                            onCheckedChange = onToggleExitConfirm
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsActionTile(
                            title = "إعادة تعيين بيانات التعلم",
                            subtitle = "مسح سجل الإجابات والاختبارات مع حفظ إعداداتك",
                            icon = Icons.Default.RestartAlt,
                            iconTint = DzCrimson,
                            onClick = { showResetConfirm = true }
                        )
                    }
                }
            }

            // -----------------------------------------------------------------
            // D. التطبيق — Application (Rate, Share, Privacy, About, Version)
            // -----------------------------------------------------------------
            item {
                SettingsSectionHeader("التطبيق", Icons.Default.Apps)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        // 1. تقييم التطبيق (Google Play market:// with HTTPS fallback using actual packageName)
                        SettingsActionTile(
                            title = "تقييم التطبيق",
                            subtitle = "هل أعجبك التطبيق؟ قيّمنا على متجر Google Play.",
                            icon = Icons.Default.StarRate,
                            iconTint = Color(0xFFF59E0B),
                            onClick = { launchGooglePlayRating(context) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))

                        // 2. مشاركة التطبيق
                        SettingsActionTile(
                            title = "مشاركة التطبيق",
                            subtitle = "شارك تطبيق أوتوكويز DZ مع أصدقائك المترشحين",
                            icon = Icons.Default.Share,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = { shareApplicationLink(context) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))

                        // 3. سياسة الخصوصية
                        SettingsActionTile(
                            title = "سياسة الخصوصية",
                            subtitle = "اطلع على سياسة حماية البيانات والخصوصية",
                            icon = Icons.Default.PrivacyTip,
                            iconTint = DzEmerald,
                            onClick = {
                                if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) {
                                    openExternalUrlSafely(context, BuildConfig.PRIVACY_POLICY_URL)
                                } else {
                                    showPrivacyDialog = true
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))

                        // 4. حول التطبيق
                        SettingsActionTile(
                            title = "حول التطبيق",
                            subtitle = "معلومات عن أوتوكويز DZ والمطور وحقوق النشر",
                            icon = Icons.Default.Info,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = { showAboutDialog = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))

                        // 5. إصدار التطبيق
                        SettingsActionTile(
                            title = "إصدار التطبيق",
                            subtitle = "الإصدار ${BuildConfig.VERSION_NAME} (البناء ${BuildConfig.VERSION_CODE}) • ${context.packageName}",
                            icon = Icons.Default.Verified,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.14f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

/**
 * Opens Google Play directly via market:// URI using the actual configured Android packageName,
 * falling back cleanly to the HTTPS Google Play listing if Play Store app is unavailable.
 */
fun buildGooglePlayUris(packageName: String): Pair<Uri, Uri> {
    val marketUri = Uri.parse("market://details?id=$packageName")
    val webUri = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
    return marketUri to webUri
}

fun launchGooglePlayRating(context: Context) {
    val (marketUri, webUri) = buildGooglePlayUris(context.packageName)
    try {
        val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        openExternalUrlSafely(context, webUri.toString())
    }
}

fun shareApplicationLink(context: Context) {
    val (_, webUri) = buildGooglePlayUris(context.packageName)
    val shareMessage = "حضّر لامتحان رخصة السياقة الجزائرية مع تطبيق أوتوكويز DZ (دروس، 120 إشارة، أكثر من 1000 سؤال، ومحاكي سياقة تفاعلي بدون إنترنت):\n$webUri"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "AutoQUIZ DZ — أوتوكويز DZ")
        putExtra(Intent.EXTRA_TEXT, shareMessage)
    }
    val chooser = Intent.createChooser(sendIntent, "مشاركة تطبيق أوتوكويز DZ").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chooser)
    } catch (_: Exception) {
    }
}

private fun openExternalUrlSafely(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
