package com.autoquizdz.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.R
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzGold
import com.autoquizdz.app.ui.theme.DzNavyHeader
import com.autoquizdz.app.ui.theme.DzRoyalBlue
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val pageIndex: Int,
    val titleAr: String,
    val descriptionAr: String,
    val highlights: List<Pair<ImageVector, String>>,
    val accentColors: List<Color>,
)

@Composable
fun OnboardingScreen(
    onFinishedOrSkipped: () -> Unit,
    onOnboardingActiveChanged: (Boolean) -> Unit,
) {
    LaunchedEffect(Unit) {
        onOnboardingActiveChanged(true)
    }

    val pages = listOf(
        OnboardingPageData(
            pageIndex = 0,
            titleAr = "مرحباً بك في أوتوكويز DZ",
            descriptionAr = "تطبيقك الشامل للتحضير لاجتياز امتحان رخصة السياقة في الجزائر.",
            highlights = listOf(
                Icons.Default.Verified to "محتوى مخصص لقانون المرور الجزائري",
                Icons.Default.WifiOff to "يعمل بالكامل بدون اتصال بالإنترنت",
                Icons.Default.Translate to "باللغة العربية مع المصطلحات الفرنسية",
            ),
            accentColors = listOf(DzNavyHeader, DzRoyalBlue, DzEmerald),
        ),
        OnboardingPageData(
            pageIndex = 1,
            titleAr = "تعلّم قانون المرور بسهولة",
            descriptionAr = "تعلم قواعد المرور وإشارات الطريق بطريقة سهلة وتفاعلية.",
            highlights = listOf(
                Icons.Default.MenuBook to "24 درساً منظماً من المبتدئ إلى المتقدم",
                Icons.Default.Traffic to "مكتبة شاملة لـ 120 إشارة مرور في 12 فئة",
                Icons.Default.RecordVoiceOver to "شروحات مفصلة مدعومة بالقراءة الصوتية",
                Icons.Default.Language to "قاموس المصطلحات المرورية عربي — فرنسي",
            ),
            accentColors = listOf(Color(0xFF0369A1), Color(0xFF1D4ED8)),
        ),
        OnboardingPageData(
            pageIndex = 2,
            titleAr = "تدرّب واختبر معلوماتك",
            descriptionAr = "اختبر معلوماتك وتدرب على مختلف وضعيات السياقة.",
            highlights = listOf(
                Icons.Default.Quiz to "أكثر من 1,000 سؤال في 16 وضع اختبار متنوع",
                Icons.Default.AssignmentTurnedIn to "محاكي امتحان نهائي بواجهة احترافية",
                Icons.Default.DirectionsCar to "محاكي سياقة تفاعلي من منظور السائق (Car POV)",
                Icons.Default.CompareArrows to "وضعيات تقاطعات وإشارات مصورة تفاعلية",
            ),
            accentColors = listOf(Color(0xFF047857), DzEmerald),
        ),
        OnboardingPageData(
            pageIndex = 3,
            titleAr = "تابع تقدمك بذكاء",
            descriptionAr = "تابع تقدمك واكتشف نقاط قوتك وضعفك.",
            highlights = listOf(
                Icons.Default.Bolt to "نقاط XP و6 مستويات من مبتدئ إلى محترف",
                Icons.Default.EmojiEvents to "تحديات يومية وشارات إنجاز تحفيزية",
                Icons.Default.Psychology to "نظام مراجعة ذكي يركز على أخطائك السابقة",
                Icons.Default.BarChart to "إحصائيات دقيقة ومؤشر الجاهزية للامتحان",
            ),
            accentColors = listOf(Color(0xFF4338CA), Color(0xFF6D28D9)),
        ),
        OnboardingPageData(
            pageIndex = 4,
            titleAr = "أنت مستعد للانطلاق!",
            descriptionAr = "ابدأ رحلتك نحو النجاح في امتحان رخصة السياقة.",
            highlights = listOf(
                Icons.Default.CheckCircle to "لا يتطلب إنشاء حساب للبدء فوراً",
                Icons.Default.Save to "حفظ تلقائي لتقدمك وإعداداتك محلياً",
                Icons.Default.Star to "معاً نحو رخصة السياقة في الجزائر!",
            ),
            accentColors = listOf(DzEmerald, DzRoyalBlue),
        ),
    )

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == pages.lastIndex

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${currentPage + 1} / ${pages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                if (!isLastPage) {
                    TextButton(onClick = onFinishedOrSkipped) {
                        Text(
                            text = "تخطي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Page indicator dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        pages.indices.forEach { idx ->
                            val selected = idx == currentPage
                            val width by animateDpAsState(if (selected) 28.dp else 9.dp, label = "dotW")
                            val color by animateColorAsState(
                                if (selected) DzEmerald else MaterialTheme.colorScheme.outline,
                                label = "dotC"
                            )
                            Box(
                                modifier = Modifier
                                    .height(9.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(currentPage - 1)
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.42f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("السابق", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinishedOrSkipped()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(currentPage + 1)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLastPage) DzEmerald else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = if (isLastPage) "ابدأ الآن" else "التالي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = if (isLastPage) Icons.Default.RocketLaunch else Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { pageIdx ->
            val page = pages[pageIdx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Illustration Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp),
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(page.accentColors)),
                        contentAlignment = Alignment.Center
                    ) {
                        OnboardingHeroArtwork(pageIdx = pageIdx)
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = page.titleAr,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = page.descriptionAr,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Feature Highlights
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    page.highlights.forEach { (icon, label) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeroArtwork(pageIdx: Int) {
    when (pageIdx) {
        0, 4 -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo_badge),
                    contentDescription = "شعار أوتوكويز DZ",
                    modifier = Modifier
                        .size(124.dp)
                        .clip(RoundedCornerShape(26.dp))
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = DzGold,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (pageIdx == 0) "AutoQUIZ DZ • الجزائر" else "رخصة السياقة الجزائرية",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }
        }
        else -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Decorative glowing circles
                drawCircle(Color.White.copy(alpha = 0.08f), radius = h * 0.48f, center = Offset(w * 0.8f, h * 0.25f))
                drawCircle(Color.White.copy(alpha = 0.06f), radius = h * 0.35f, center = Offset(w * 0.2f, h * 0.75f))

                // Perspective highway road
                val road = Path().apply {
                    moveTo(w * 0.40f, h * 0.42f)
                    lineTo(w * 0.60f, h * 0.42f)
                    lineTo(w * 0.92f, h)
                    lineTo(w * 0.08f, h)
                    close()
                }
                drawPath(road, Color(0xFF1E293B).copy(alpha = 0.85f))
                // Dashed center line
                for (i in 0..3) {
                    val y1 = h * (0.48f + i * 0.13f)
                    val y2 = y1 + h * 0.07f
                    drawLine(DzGold, Offset(w * 0.5f, y1), Offset(w * 0.5f, y2), strokeWidth = 6f + i * 2f)
                }
                // Maqam Echahid silhouette at horizon
                val maqam = Path().apply {
                    moveTo(w * 0.47f, h * 0.42f)
                    lineTo(w * 0.495f, h * 0.14f)
                    lineTo(w * 0.505f, h * 0.14f)
                    lineTo(w * 0.53f, h * 0.42f)
                    close()
                }
                drawPath(maqam, Color(0xFFFDE68A))

                if (pageIdx == 1) {
                    // Floating STOP & Warning signs
                    drawCircle(Color(0xFFDC2626), radius = 34f, center = Offset(w * 0.24f, h * 0.44f))
                    drawRoundRect(Color(0xFF2563EB), Offset(w * 0.70f, h * 0.30f), Size(64f, 64f), CornerRadius(12f, 12f))
                } else if (pageIdx == 2) {
                    // Steering wheel silhouette
                    drawCircle(Color.White, radius = 48f, center = Offset(w * 0.5f, h * 0.72f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 11f))
                    drawCircle(DzGold, radius = 14f, center = Offset(w * 0.5f, h * 0.72f))
                } else {
                    // Progress bar charts
                    val bars = listOf(0.32f, 0.48f, 0.64f, 0.84f)
                    bars.forEachIndexed { i, bh ->
                        val bx = w * (0.28f + i * 0.13f)
                        val barH = h * bh * 0.55f
                        drawRoundRect(
                            if (i == 3) DzGold else Color(0xFF34D399),
                            topLeft = Offset(bx, h * 0.78f - barH),
                            size = Size(w * 0.08f, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
            }
        }
    }
}
