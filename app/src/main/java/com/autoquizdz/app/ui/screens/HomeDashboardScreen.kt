package com.autoquizdz.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.R
import com.autoquizdz.app.ads.AdMobBannerSlot
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.preferences.UserSettingsAndProfile
import com.autoquizdz.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    settings: UserSettingsAndProfile,
    totalBankQuestions: Int,
    userAnswers: List<UserAnswerEntity>,
    wrongCount: Int,
    bookmarksCount: Int,
    lessons: List<LessonEntity>,
    recentLessons: List<LessonEntity>,
    quizResults: List<QuizResultEntity>,
    achievements: List<AchievementEntity>,
    todayChallenge: DailyChallengeEntity?,
    canRequestAds: Boolean,
    onOpenExamSim: () -> Unit,
    onOpenQuickQuiz: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenLessonDetail: (Int) -> Unit,
    onOpenSigns: () -> Unit,
    onOpenWrongAnswers: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSmartRevision: () -> Unit,
    onOpenDailyChallenge: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSimulator: () -> Unit,
    onOpenRoadSituations: () -> Unit,
    onOpenLicenceGuide: () -> Unit,
    onOpenViolations: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenAiTeacher: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    // Live calculated statistics from actual user activity
    val totalAnswered = userAnswers.size
    val correctAnswers = remember(userAnswers) { userAnswers.count { it.isCorrect } }
    val incorrectAnswers = (totalAnswered - correctAnswers).coerceAtLeast(0)
    val accuracyPercent = if (totalAnswered > 0) ((correctAnswers * 100f) / totalAnswered).toInt() else 0
    val completedLessonsCount = remember(lessons) { lessons.count { it.isCompleted } }
    val lessonProgressPercent = if (lessons.isNotEmpty()) ((completedLessonsCount * 100f) / lessons.size).toInt() else 0

    // Exam Readiness Score combining accuracy (50%), question coverage (25%), and lessons completed (25%)
    val coverageRatio = (totalAnswered.toFloat() / 200f).coerceIn(0f, 1f)
    val lessonsRatio = if (lessons.isNotEmpty()) completedLessonsCount.toFloat() / lessons.size else 0f
    val accuracyRatio = accuracyPercent / 100f
    val readinessPercent = if (totalAnswered == 0 && completedLessonsCount == 0) {
        0
    } else {
        ((accuracyRatio * 50f) + (coverageRatio * 25f) + (lessonsRatio * 25f)).toInt().coerceIn(1, 100)
    }

    // Today's answered count for Daily Learning Goal
    val todayStartMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val answeredToday = remember(userAnswers, todayStartMs) {
        userAnswers.count { it.lastAnsweredAt >= todayStartMs }
    }
    val dailyGoalProgress = (answeredToday.toFloat() / settings.dailyGoalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val unlockedAchievementsCount = remember(achievements) { achievements.count { it.isUnlocked } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // =====================================================================
        // 1. HERO HEADER (Faithful to AutoQUIZ DZ Driving Prep Dashboard.png)
        // =====================================================================
        DashboardHeroBanner(
            username = settings.username,
            streak = settings.dailyStreak,
            xpPoints = settings.xpPoints,
            levelTitle = settings.levelInfo.titleAr,
            onOpenSettings = onOpenSettings,
            onOpenSearch = onOpenSearch,
            onOpenProfile = onOpenProfile,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // =================================================================
            // 2. FEATURED CAR POV SIMULATOR & CONTINUE LEARNING CTA
            // =================================================================
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSimulator),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(GradSimCyan))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = DzGold,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "تفاعلي ثلاثي الأبعاد POV",
                                    color = Color(0xFF0F172A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "محاكي السياقة من منظور السائق",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "اجلس خلف المقود وتدرّب على 15 وضعية سير جزائرية مع تقييم فوري",
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.img_pov_hero_preview),
                            contentDescription = "محاكي السياقة POV",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 88.dp, height = 74.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            // =================================================================
            // 3. VIBRANT 2-COLUMN FEATURE GRID (Matching Reference Dashboard)
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DashboardGradientCard(
                    title = "امتحان تجريبي",
                    subtitle = "اختبر نفسك الآن",
                    icon = Icons.Default.FactCheck,
                    gradient = GradExamPurple,
                    onClick = onOpenExamSim,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "تعلم قانون المرور",
                    subtitle = "$completedLessonsCount/${lessons.size} درس مكتمل",
                    icon = Icons.Default.MenuBook,
                    gradient = GradLearnBlue,
                    onClick = onOpenLearning,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DashboardGradientCard(
                    title = "مكتبة إشارات المرور",
                    subtitle = "120 إشارة مع الشرح",
                    icon = Icons.Default.Traffic,
                    gradient = GradSignsGreen,
                    onClick = onOpenSigns,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "الأسئلة الخاطئة",
                    subtitle = if (wrongCount > 0) "راجع $wrongCount خطأ" else "راجع أخطاءك",
                    icon = Icons.Default.Rule,
                    gradient = GradWrongOrange,
                    badgeText = if (wrongCount > 0) "$wrongCount" else null,
                    onClick = onOpenWrongAnswers,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DashboardGradientCard(
                    title = "المفضلة",
                    subtitle = "$bookmarksCount عنصر محفوظ",
                    icon = Icons.Default.Star,
                    gradient = GradFavPink,
                    onClick = onOpenFavorites,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "المراجعة الذكية",
                    subtitle = "تحليل نقاط ضعفك",
                    icon = Icons.Default.TrendingUp,
                    gradient = GradStatsTeal,
                    onClick = onOpenSmartRevision,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                val dailyDone = todayChallenge?.isClaimed == true
                DashboardGradientCard(
                    title = "تحدي اليوم",
                    subtitle = if (dailyDone) "مكتمل (${todayChallenge?.scorePercent ?: 0}%)" else "10 أسئلة يومياً",
                    icon = Icons.Default.EmojiEvents,
                    gradient = GradDailyForest,
                    badgeText = if (dailyDone) "مكتمل" else "جديد",
                    onClick = onOpenDailyChallenge,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "الإنجازات",
                    subtitle = "$unlockedAchievementsCount/${achievements.size.coerceAtLeast(12)} وسام مفتوح",
                    icon = Icons.Default.WorkspacePremium,
                    gradient = GradAchieveIndigo,
                    onClick = onOpenAchievements,
                    modifier = Modifier.weight(1f)
                )
            }

            // =================================================================
            // 4. READINESS SCORE & LEVEL CARD (Matching Reference Trophy Banner)
            // =================================================================
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Readiness side
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1.25f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFEF3C7),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "جاهزيتك ونسبة النجاح",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$readinessPercent%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LinearProgressIndicator(
                                    progress = { readinessPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = DzEmerald,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))
                        VerticalDivider(modifier = Modifier.height(52.dp))
                        Spacer(Modifier.width(12.dp))

                        // Current Level side
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onOpenProfile)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "المستوى ${settings.levelInfo.levelNumber}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = settings.levelInfo.titleAr,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DzEmerald
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFEF08A),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.MilitaryTech,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    // Live Question Stats Row + Quick Quiz CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStatPill("المجاب عنها", "$totalAnswered/$totalBankQuestions", MaterialTheme.colorScheme.primary)
                        MiniStatPill("إجابات صحيحة", "$correctAnswers", DzEmerald)
                        MiniStatPill("إجابات خاطئة", "$incorrectAnswers", DzCrimson)
                        MiniStatPill("الدقة", "$accuracyPercent%", Color(0xFFD97706))
                    }
                }
            }

            // =================================================================
            // 5. DAILY LEARNING GOAL & 7-DAY WEEKLY PERFORMANCE CHART
            // =================================================================
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الهدف اليومي وملخص الأسبوع",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$answeredToday / ${settings.dailyGoalQuestions} سؤال اليوم",
                            style = MaterialTheme.typography.labelLarge,
                            color = DzEmerald
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { dailyGoalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )

                    Spacer(Modifier.height(14.dp))
                    WeeklyPerformanceChart(quizResults = quizResults)

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenQuickQuiz,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختبار سريع (10)")
                        }
                        OutlinedButton(
                            onClick = onOpenLearning,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("متابعة التعلم ($lessonProgressPercent%)")
                        }
                    }
                }
            }

            // =================================================================
            // 6. RECENTLY STUDIED / RECOMMENDED LESSONS
            // =================================================================
            val displayLessons = remember(recentLessons, lessons) {
                recentLessons.ifEmpty { lessons.filter { !it.isCompleted }.take(4).ifEmpty { lessons.take(4) } }
            }
            if (displayLessons.isNotEmpty()) {
                Text(
                    text = if (recentLessons.isNotEmpty()) "دروس درستها مؤخراً" else "دروس مقترحة للبدء",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(displayLessons, key = { it.id }) { lesson ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onOpenLessonDetail(lesson.id) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الدرس ${lesson.orderIndex} • ${lesson.level}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (lesson.isCompleted) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = DzEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = lesson.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = lesson.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 7. ROAD SITUATIONS, DICTIONARY, AI TEACHER, LICENCE GUIDE & VIOLATIONS
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DashboardGradientCard(
                    title = "وضعيات الطريق المصورة",
                    subtitle = "16 وضعية أولوية وتقاطع",
                    icon = Icons.Default.Map,
                    gradient = listOf(Color(0xFF0284C7), Color(0xFF1D4ED8)),
                    onClick = onOpenRoadSituations,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "المعلم الذكي (AI)",
                    subtitle = "اسأل عن أي قاعدة مرورية",
                    icon = Icons.Default.SmartToy,
                    gradient = listOf(Color(0xFF7C3AED), Color(0xFF4C1D95)),
                    onClick = onOpenAiTeacher,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DashboardGradientCard(
                    title = "دليل رخصة السياقة",
                    subtitle = "الشروط، الأصناف والنصائح",
                    icon = Icons.Default.Description,
                    gradient = GradGuideNavy,
                    onClick = onOpenLicenceGuide,
                    modifier = Modifier.weight(1f)
                )
                DashboardGradientCard(
                    title = "المخالفات والقاموس",
                    subtitle = "التشريع + عربي/فرنسي",
                    icon = Icons.Default.Gavel,
                    gradient = GradDailyForest,
                    onClick = onOpenViolations,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedCard(
                onClick = onOpenDictionary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("قاموس مصطلحات السياقة (عربي — Français)", style = MaterialTheme.typography.titleMedium)
                            Text("65 مصطلحاً أساسياً متداولاً في مدارس تعليم السياقة الجزائرية", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }

            // Policy-compliant non-obstructive Banner Ad
            AdMobBannerSlot(canRequestAds = canRequestAds)

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DashboardHeroBanner(
    username: String,
    streak: Int,
    xpPoints: Int,
    levelTitle: String,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1730), Color(0xFF0F2A57), Color(0xFF1546A0))
                    )
                )
        ) {
            // Subtle Algerian Highway + Maqam Echahid Horizon Vector Illustration
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
            ) {
                val w = size.width
                val h = size.height
                // Sun glow + Maqam Echahid on left/horizon
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.14f), radius = h * 0.45f, center = Offset(w * 0.22f, h * 0.45f))
                val maqam = Path().apply {
                    moveTo(w * 0.17f, h * 0.68f)
                    lineTo(w * 0.21f, h * 0.32f)
                    lineTo(w * 0.23f, h * 0.32f)
                    lineTo(w * 0.27f, h * 0.68f)
                    close()
                }
                drawPath(maqam, Color(0xFFFDE68A).copy(alpha = 0.38f))
                // Curved highway ribbon at bottom
                val road = Path().apply {
                    moveTo(0f, h)
                    lineTo(w * 0.32f, h * 0.68f)
                    lineTo(w * 0.54f, h * 0.68f)
                    lineTo(w, h)
                    close()
                }
                drawPath(road, Color(0xFF0F172A).copy(alpha = 0.35f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Bar: Settings & Search + Brand Title + Algerian Emblem
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.14f), CircleShape)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Color.White)
                        }
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.14f), CircleShape)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "البحث الشامل", tint = Color.White)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("AutoQUIZ ")
                                }
                                withStyle(SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.ExtraBold)) {
                                    append("DZ")
                                }
                            },
                            fontSize = 25.sp,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "تعلّم  •  تدرّب  •  انجح",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Algerian Flag Emblem Circle
                    AlgerianEmblemBadge(modifier = Modifier.clickable(onClick = onOpenProfile))
                }

                Spacer(Modifier.height(14.dp))

                // Middle Row: Brand Badge + Slogan Pill ("معاً نحو رخصة السياقة في الجزائر")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0B6E31).copy(alpha = 0.92f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = "معاً نحو رخصة السياقة",
                                color = DzGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = DzGold, shape = RoundedCornerShape(50)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "في الجزائر",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        com.autoquizdz.app.ui.components.CheckeredFlagGraphic(
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "مرحباً، $username",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Image(
                        painter = painterResource(id = R.drawable.app_logo_badge),
                        contentDescription = "AutoQUIZ DZ",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenProfile)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Bottom User Gamification Strip (Streak, XP, Level)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfile)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFB923C), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("سلسلة: $streak يوم", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = DzGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$xpPoints XP", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Stars, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("المستوى: $levelTitle", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlgerianEmblemBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(40.dp)) {
        val r = size.minDimension / 2f
        // Right half White, Left half Green (Algerian flag)
        drawArc(
            color = Color(0xFF007A3D),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            size = Size(r * 2f, r * 2f)
        )
        drawArc(
            color = Color.White,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            size = Size(r * 2f, r * 2f)
        )
        // Red Crescent + Star
        drawCircle(Color(0xFFD21034), radius = r * 0.46f, center = Offset(r, r))
        drawCircle(Color.White, radius = r * 0.35f, center = Offset(r * 1.12f, r))
        drawCircle(Color(0xFFD21034), radius = r * 0.14f, center = Offset(r * 1.18f, r))
    }
}

@Composable
private fun DashboardGradientCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    Card(
        modifier = modifier
            .height(106.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradient))
                .padding(13.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFDC2626),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.20f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeeklyPerformanceChart(quizResults: List<QuizResultEntity>) {
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val arDays = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    val points = remember(quizResults) {
        val cal = Calendar.getInstance()
        (6 downTo 0).map { daysAgo ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = dayFmt.format(c.time)
            val dayLabel = arDays[c.get(Calendar.DAY_OF_WEEK) - 1].take(6)
            val dayExams = quizResults.filter { dayFmt.format(it.completedAt) == key }
            val avg = if (dayExams.isEmpty()) 0 else dayExams.map { it.scorePercent }.average().toInt()
            dayLabel to avg
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { (label, pct) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (pct > 0) "$pct%" else "-",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                val barFraction = (pct / 100f).coerceAtLeast(0.08f)
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height((44 * barFraction).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            if (pct >= 75) DzEmerald
                            else if (pct > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
