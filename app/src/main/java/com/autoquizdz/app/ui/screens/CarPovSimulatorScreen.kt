package com.autoquizdz.app.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.data.local.SimulatorResultEntity
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzGold
import kotlin.math.abs
import kotlin.math.sin

enum class SimulatorMode(val key: String, val titleAr: String, val descAr: String) {
    LEARNING("learning", "وضع التعلم التفاعلي", "يتوقف عند النقاط الحرجة ويسألك عن القرار القانوني الصحيح"),
    FREE_DRIVE("free_drive", "القيادة الحرة", "تدرب بحرية على المقود، الغمّاز، الفرامل، والأضواء"),
    RULES_CHALLENGE("rules_challenge", "تحدي قواعد المرور", "تقييم فوري للسرعة، المسافة، فرامل اليد، والأضواء"),
    INTERSECTION_CHALLENGE("intersection", "تحدي التقاطعات والأولوية", "تركيز على الملتقيات، الدوارات، وإشارة قف"),
    SIGNS_CHALLENGE("signs_challenge", "تحدي إشارات المرور", "الامتثال العملي لإشارات الطريق أثناء السياقة"),
    EXAM_MODE("exam_mode", "امتحان السياقة الافتراضي", "اختبار تقييمي متكامل يحفظ نتيجتك في سجلك"),
}

data class DrivingScenario(
    val id: Int,
    val titleAr: String,
    val environment: String, // DAY, NIGHT, RAIN, FOG, HIGHWAY
    val speedLimitKmh: Int,
    val signLabel: String, // STOP, YIELD, LIGHT_RED, ROUNDABOUT, PEDESTRIAN, OVERTAKE, HIGHWAY, EMERGENCY, ROADWORKS, NONE
    val roadCurve: Float,
    val hasOncomingCar: Boolean,
    val hasLeadCar: Boolean,
    val hasPedestrian: Boolean,
    val hasEmergencyBehind: Boolean,
    val checkpointQuestionAr: String,
    val options: List<String>,
    val correctIndex: Int,
    val ruleExplanationAr: String,
    val requiredIndicator: Int = 0, // -1 left, +1 right, 0 none
    val requiresFullStop: Boolean = false,
    val requiresLightsOn: Boolean = false,
)

object SimulatorScenariosCatalog {
    val scenarios: List<DrivingScenario> = listOf(
        DrivingScenario(
            1, "1. السير في طريق عادي خارج المدينة", "DAY", 80, "80", 0.12f, true, false, false, false,
            "أنت تقود برخصة سياقة اختبارية على طريق وطني جاف؛ ما الحد الأقصى لسرعتك وموضعك؟",
            listOf("التزام المسلك الأيمن وعدم تجاوز 80 كم/سا", "السير وسط الطريق بسرعة 110 كم/سا", "إشعال أضواء الطريق العالية نهاراً"),
            0, "يلتزم السائق بالتزام اليمين، ولا يتجاوز حامل الرخصة الاختبارية 80 كم/سا خارج التجمعات العمرانية."
        ),
        DrivingScenario(
            2, "2. الاقتراب من إشارة قف (STOP)", "DAY", 50, "STOP", 0f, true, false, false, false,
            "وصلت إلى خط التوقف الأبيض أمام إشارة «قف»؛ ماذا يجب أن تفعل؟",
            listOf("التوقف التام (0 كم/سا) عند الخط الأبيض وفسح المرور لليمين واليسار", "تخفيض السرعة إلى 15 كم/سا والمرور دون سكون", "استعمال المنبه الصوتي والمرور بسرعة"),
            0, "إشارة قف تلزم بالتوقف التام عند الخط الأبيض في جميع الأحوال قبل التحقق من خلو التقاطع.",
            requiresFullStop = true
        ),
        DrivingScenario(
            3, "3. الاقتراب من إشارة ضوئية حمراء", "DAY", 50, "LIGHT_RED", 0f, false, false, true, false,
            "تحول الضوء أمامك إلى الأحمر الثابت عند مدخل التقاطع الحضري؛ ما التصرف الواجب؟",
            listOf("الفرملة التدريجية والتوقف التام قبل خط التوقف وممر الراجلين", "زيادة السرعة لعبور الملتقى قبل المركبات الأخرى", "الانعطاف يساراً بدون توقف"),
            0, "الضوء الأحمر الثابت أمر مطلق بالتوقف التام قبل خط التوقف أو ممر الراجلين.",
            requiresFullStop = true
        ),
        DrivingScenario(
            4, "4. الدخول إلى محور دوراني (دوار)", "DAY", 40, "ROUNDABOUT", -0.25f, true, false, false, false,
            "تقترب من مدخل دوار مجهز بإشارة «أترك المرور» وتوجد مركبة داخل الحلقة عن يسارك؛ لمن الأولوية؟",
            listOf("الأولوية للمركبة المتواجدة داخل حلقة الدوار ثم تدخل نحو اليمين", "تدخل مباشرة لأنك قادم من يمينها", "تدخل عكس عقارب الساعة نحو اليسار"),
            0, "في المحور الدوراني المزود بإشارة أترك المرور، الأولوية للمركبات السائرة داخل الحلقة القادمة من اليسار.",
            requiredIndicator = 1
        ),
        DrivingScenario(
            5, "5. الاقتراب من ملتقى طرق متكافئ", "DAY", 50, "X_PRIORITY", 0f, true, false, false, false,
            "ملتقى طرق بدون أضواء وتوجد إشارة تقاطع تطبق فيه الأولوية لليمين مع مركبة قادمة من يمينك؛ من يمر أولاً؟",
            listOf("تخفّض السرعة وتفسح الأولوية للمركبة القادمة من اليمين", "تمر أولاً لأنك تسير إلى الأمام", "تزيد السرعة لتسبقها"),
            0, "عند تساوي الطرق أو وجود إشارة (X)، تطبق القاعدة العامة في الجزائر: الأولوية للقادم من اليمين."
        ),
        DrivingScenario(
            6, "6. فسح الأولوية عند إشارة أترك المرور", "DAY", 50, "YIELD", 0f, true, false, false, false,
            "تقترب من طريق رئيسي ذي أولوية وأمامك مثلث «أترك المرور»؛ متى يلزمك التوقف؟",
            listOf("تخفّض السرعة وتتوقف إذا كانت هناك مركبات قادمة في الطريق الرئيسي", "تعبُر دون تخفيض للسرعة إطلاقاً", "تتوقف وسط التقاطع بعد تجاوز الخط"),
            0, "إشارة أترك المرور تلزم بتخفيض السرعة وفسح المجال، مع التوقف عند وجود مركبات في الطريق المتقاطع."
        ),
        DrivingScenario(
            7, "7. ممر عبور الراجلين", "DAY", 40, "PEDESTRIAN", 0f, false, false, true, false,
            "شرع راجل في عبور ممر الراجلين المخطط أمامك داخل المدينة؛ ماذا تفعل؟",
            listOf("تتوقف تماماً قبل الممر لتمكين الراجل من العبور الآمن دون تزمير", "تتجاوزه من المسلك الأيسر أثناء عبوره", "تنبهه بالكلاكسون ليركض بسرعة"),
            0, "للراجل في ممره القانوني حق الأولوية، ويحظر تجاوز المركبات أو مضايقة المشاة عند الممر.",
            requiresFullStop = true
        ),
        DrivingScenario(
            8, "8. تجاوز مركبة بطيئة في مقطع مسموح", "DAY", 90, "OVERTAKE", 0f, false, true, false, false,
            "أمامك مركبة بطيئة والخط متقطع والرؤية واضحة والمسلك المقابل خالٍ؛ ما خطوات التجاوز السليم؟",
            listOf("مراقبة المرايا والزاوية الميتة، تشغيل الغمّاز الأيسر، التجاوز بحذر ثم العودة بغمّاز اليمين", "التجاوز من الحاشية الترابية اليمنى", "الخروج فجأة لليسار بدون غمّاز ولا مرايا"),
            0, "الأصل في التجاوز أنه يتم من اليسار بعد التأكد من الرؤية والمرايا وتشغيل غمّاز اليسار دون تخطي السرعة القصوى.",
            requiredIndicator = -1
        ),
        DrivingScenario(
            9, "9. السياقة على الطريق السيار (Autoroute)", "HIGHWAY", 120, "HIGHWAY", 0.08f, false, true, false, false,
            "تسير على الطريق السيار في طقس جاف برخصة نهائية؛ ما السرعة القصوى ومسافة الأمان الواجبة؟",
            listOf("الحد الأقصى 120 كم/سا مع التزام المسلك الأيمن في السير العادي وترك مسافة ثانيتين على الأقل", "السير بسرعة 140 كم/سا في المسلك الأيسر دائماً", "التوقف على شريط الطوارئ لإجراء مكالمة"),
            0, "في الطريق السيار الجاف الحد الأقصى 120 كم/سا (100 مطر، 80 رخصة اختبارية) مع منع الوقوف والرجوع للخلف."
        ),
        DrivingScenario(
            10, "10. مناورة التوقف والركن الآمن", "DAY", 30, "PARKING", 0f, false, false, false, false,
            "تريد التوقف والاصطفاف القانوني على يمين الشارع المسموح؛ ماذا تفعل أولاً؟",
            listOf("مراقبة المرآة، تشغيل غمّاز اليمين، التباطؤ السلس، ثم شد فرامل اليد والوضع P بعد السكون", "الفرملة المفاجئة وسط المسلك دون غمّاز", "الركن فوق الرصيف المخصص للمشاة"),
            0, "كل توقف أو ركن يسبقه تفقد المرايا وتشغيل الغمّاز الأيمن والاصطفاف الموازي للرصيف دون عرقلة.",
            requiredIndicator = 1,
            requiresFullStop = true
        ),
        DrivingScenario(
            11, "11. القيادة أثناء تساقط المطر", "RAIN", 80, "SLIPPERY", 0.15f, true, true, false, false,
            "هطلت الأمطار على طريق وطني خارج المدينة؛ كيف تعدل قيادتك قانوناً؟",
            listOf("تخفيض السرعة القصوى إلى 80 كم/سا، إشعال أضواء التلاقي، ومضاعفة مسافة الأمان (4 ثوانٍ)", "الإبقاء على 100 كم/سا وإشعال أضواء الضباب الخلفية", "إطفاء الأضواء لتوفير البطارية"),
            0, "أثناء المطر خارج المدن تخفض السرعة من 100 إلى 80 كم/سا (وداخل المدن إلى 40، وفي الطريق السيار إلى 100) مع إشعال أضواء التلاقي.",
            requiresLightsOn = true
        ),
        DrivingScenario(
            12, "12. القيادة أثناء الليل والتلاقي", "NIGHT", 80, "LIGHTS", -0.10f, true, false, false, false,
            "تسير ليلاً واقتربت مركبة في الاتجاه المعاكس؛ أي أضواء تستعمل وأين توجه نظرك؟",
            listOf("أضواء التلاقي (الكود) لتفادي إبهار المقابل مع توجيه النظر نحو الحافة اليمنى للطريق", "أضواء الطريق العالية (الفار) في وجه السائق المقابل", "أضواء الوضعية وحدها مع إغماض العينين"),
            0, "يجب التحويل الفوري من أضواء الطريق إلى أضواء التلاقي عند التلاقي أو السير خلف مركبة أخرى ليلاً.",
            requiresLightsOn = true
        ),
        DrivingScenario(
            13, "13. القيادة في الضباب الكثيف", "FOG", 50, "FOG_50", 0f, false, true, false, false,
            "انخفض مدى الرؤية بسبب الضباب الكثيف إلى أقل من 50 متراً؛ ما السرعة والأضواء الواجبة؟",
            listOf("عدم تجاوز 50 كم/سا وإشعال أضواء التلاقي وأضواء الضباب (دون أضواء الطريق العالية)", "إشعال أضواء الطريق العالية والسير بـ 90 كم/سا", "التوقف وسط المسلك الأيسر وإطفاء الأضواء"),
            0, "في الضباب الكثيف (< 50 م) لا تتجاوز 50 كم/سا أبداً، ولا تشعل أضواء الطريق لأنها تنعكس كجدار أبيض يحجب الرؤية.",
            requiresLightsOn = true
        ),
        DrivingScenario(
            14, "14. مصادفة مركبة إسعاف استعجالية", "DAY", 50, "EMERGENCY", 0f, false, false, false, true,
            "تظهر في مرآتك العاكسة سيارة إسعاف للحماية المدنية تشغّل الصفارة والأضواء الدوارة؛ كيف تتصرف؟",
            listOf("تشغّل غمّاز اليمين، تخفّض السرعة وتنحاز لليمين لفتح ممر آمن لها فوراً", "تزيد السرعة أمامها ولا تتركها تتجاوز", "تتوقف فجأة في وسط المسلك الأيسر"),
            0, "مركبات التدخل الاستعجالي المشغلة لمنبهاتها تتمتع بالأولوية المطلقة ويجب إفساح الممر لها فوراً.",
            requiredIndicator = 1
        ),
        DrivingScenario(
            15, "15. المرور بمنطقة أشغال مؤقتة", "DAY", 40, "ROADWORKS", 0.18f, false, false, false, false,
            "أمامك مثلث أشغال أصفر ومخاريط تحدد السرعة المؤقتة بـ 40 كم/سا؛ ماذا تفعل؟",
            listOf("تخفّض السرعة إلى 40 كم/سا أو أقل وتلتزم المسار المحدد بالمخاريط بحذر شديد", "تتبع الخطوط البيضاء القديمة بسرعة 80 كم/سا", "تتجاوز الآليات داخل منطقة المخاريط"),
            0, "التشوير الأصفر المؤقت للأشغال يغلب التشوير الدائم ويلزم بتخفيض السرعة لحماية حياة العمال."
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarPovSimulatorScreen(
    pastResults: List<SimulatorResultEntity>,
    onSaveRun: (String, Int, String, Int, Int, Int, Int, Int) -> Unit,
    onSimulatorActiveChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    DisposableEffect(Unit) {
        onSimulatorActiveChanged(true)
        onDispose { onSimulatorActiveChanged(false) }
    }

    var selectedMode by remember { mutableStateOf(SimulatorMode.LEARNING) }
    var activeScenario by remember { mutableStateOf<DrivingScenario?>(null) }

    if (activeScenario == null) {
        SimulatorLobbyView(
            selectedMode = selectedMode,
            pastResults = pastResults,
            onSelectMode = { selectedMode = it },
            onLaunchScenario = { activeScenario = it },
            onBack = onBack,
        )
    } else {
        ActiveCockpitSimulatorView(
            mode = selectedMode,
            scenario = activeScenario!!,
            onFinishRun = { score, maxScore, mistakes, rulesPassed, elapsedSec ->
                val sc = activeScenario!!
                onSaveRun(selectedMode.key, sc.id, sc.titleAr, score, maxScore, mistakes, rulesPassed, elapsedSec)
                activeScenario = null
            },
            onExitToLobby = { activeScenario = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimulatorLobbyView(
    selectedMode: SimulatorMode,
    pastResults: List<SimulatorResultEntity>,
    onSelectMode: (SimulatorMode) -> Unit,
    onLaunchScenario: (DrivingScenario) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("محاكي السياقة التفاعلي (Car POV)") },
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
                Text("1. اختر وضع المحاكاة:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SimulatorMode.entries) { m ->
                        FilterChip(
                            selected = selectedMode == m,
                            onClick = { onSelectMode(m) },
                            label = { Text(m.titleAr, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                Text(
                    text = selectedMode.descAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (pastResults.isNotEmpty()) {
                item {
                    val best = pastResults.maxOf { it.score }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("جولاتك المكتملة: ${pastResults.size}", fontWeight = FontWeight.Bold)
                            Text("أفضل نتيجة: $best نقطة", color = DzEmerald, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "2. اختر سيناريو الطريق (15 وضعية تعليمية):",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            items(SimulatorScenariosCatalog.scenarios, key = { it.id }) { sc ->
                Card(
                    onClick = { onLaunchScenario(sc) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sc.titleAr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "الحد الأقصى: ${sc.speedLimitKmh} كم/سا • البيئة: ${
                                    when (sc.environment) {
                                        "RAIN" -> "ممطرة 🌧"
                                        "NIGHT" -> "ليلية 🌙"
                                        "FOG" -> "ضبابية 🌫"
                                        "HIGHWAY" -> "طريق سيار 🛣"
                                        else -> "نهارية جافة ☀"
                                    }
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalIconButton(onClick = { onLaunchScenario(sc) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "ابدأ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCockpitSimulatorView(
    mode: SimulatorMode,
    scenario: DrivingScenario,
    onFinishRun: (Int, Int, Int, Int, Int) -> Unit,
    onExitToLobby: () -> Unit,
) {
    // Real-time vehicle physics & control states
    var speedKmh by remember { mutableFloatStateOf(0f) }
    var distanceMeters by remember { mutableFloatStateOf(0f) }
    var lateralOffset by remember { mutableFloatStateOf(0.18f) } // +0.18 = right lane in Algeria!
    var steeringWheelDeg by remember { mutableFloatStateOf(0f) }

    var isAccelerating by remember { mutableStateOf(false) }
    var isBraking by remember { mutableStateOf(false) }
    var steerDir by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 center

    var gear by remember { mutableStateOf("D") } // P, D, R
    var handbrakeOn by remember { mutableStateOf(true) } // realistic: release handbrake before moving!
    var headlightsOn by remember { mutableStateOf(scenario.environment == "NIGHT") }
    var indicatorState by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 off
    var hornActive by remember { mutableStateOf(false) }

    var score by remember { mutableIntStateOf(100) }
    var mistakes by remember { mutableIntStateOf(0) }
    var rulesPassed by remember { mutableIntStateOf(0) }
    var feedbackBanner by remember {
        mutableStateOf("حرّر فرامل اليد (P) واضغط دواسة البنزين للانطلاق في المسلك الأيمن!")
    }
    var feedbackIsWarning by remember { mutableStateOf(false) }

    var checkpointTriggered by remember { mutableStateOf(false) }
    var showDecisionDialog by remember { mutableStateOf(false) }
    var decisionSelected by remember { mutableIntStateOf(-1) }
    var cameToFullStopNearLine by remember { mutableStateOf(false) }
    var runCompletedDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var blinkPhase by remember { mutableStateOf(false) }

    // 1-second timer & blinker tick
    LaunchedEffect(showDecisionDialog, runCompletedDialog) {
        while (!runCompletedDialog) {
            kotlinx.coroutines.delay(500L)
            blinkPhase = !blinkPhase
            if (!showDecisionDialog && blinkPhase) {
                elapsedSeconds++
            }
            if (hornActive) hornActive = false
        }
    }

    // ~60 FPS Driving Loop
    LaunchedEffect(scenario.id, mode) {
        var lastFrameNs = 0L
        var speedPenaltyCooldown = 0f
        var lightPenaltyChecked = false
        val targetCheckpointM = 175f
        val finishDistanceM = 280f

        while (true) {
            withFrameNanos { nowNs ->
                if (lastFrameNs == 0L) {
                    lastFrameNs = nowNs
                    return@withFrameNanos
                }
                val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNs = nowNs

                if (showDecisionDialog || runCompletedDialog) return@withFrameNanos

                // Steering dynamics
                val targetWheel = steerDir * 44f
                steeringWheelDeg += (targetWheel - steeringWheelDeg) * (dt * 9f)
                if (speedKmh > 1f) {
                    lateralOffset = (lateralOffset + steerDir * dt * 0.55f).coerceIn(-0.46f, 0.46f)
                }

                // Acceleration & Braking physics
                if (isAccelerating) {
                    if (handbrakeOn) {
                        feedbackBanner = "تنبيه: حرّر فرامل اليد أولاً قبل الانطلاق!"
                        feedbackIsWarning = true
                    } else if (gear == "P") {
                        feedbackBanner = "تنبيه: ضع علبة السرعة في الوضع (D) للانطلاق!"
                        feedbackIsWarning = true
                    } else {
                        speedKmh = (speedKmh + 34f * dt).coerceAtMost(135f)
                    }
                } else if (isBraking) {
                    speedKmh = (speedKmh - 65f * dt).coerceAtLeast(0f)
                } else {
                    // Engine braking drag
                    speedKmh = (speedKmh - 11f * dt).coerceAtLeast(0f)
                }

                val metersDelta = (speedKmh / 3.6f) * dt
                distanceMeters += metersDelta

                // Rule 1: Speed limit evaluation
                speedPenaltyCooldown = (speedPenaltyCooldown - dt).coerceAtLeast(0f)
                if (speedKmh > scenario.speedLimitKmh + 5f && speedPenaltyCooldown <= 0f) {
                    mistakes++
                    score = (score - 8).coerceAtLeast(0)
                    speedPenaltyCooldown = 3.5f
                    feedbackBanner = "تجاوزت السرعة القانونية (${scenario.speedLimitKmh} كم/سا)! خفّض سرعتك."
                    feedbackIsWarning = true
                }

                // Rule 2: Headlights in Rain / Fog / Night
                if (scenario.requiresLightsOn && distanceMeters > 35f && !lightPenaltyChecked) {
                    lightPenaltyChecked = true
                    if (!headlightsOn) {
                        mistakes++
                        score = (score - 10).coerceAtLeast(0)
                        feedbackBanner = "تنبيه قانوني: يجب إشعال أضواء التلاقي في هذه الظروف!"
                        feedbackIsWarning = true
                    } else {
                        rulesPassed++
                        feedbackBanner = "أحسنت! أضواء التلاقي مشتعلة وفق القانون."
                        feedbackIsWarning = false
                    }
                }

                // Rule 3: Track full stop near STOP / Red Light / Pedestrian zone (145m..185m)
                if (distanceMeters in 135f..188f && speedKmh < 1.5f) {
                    cameToFullStopNearLine = true
                }

                // Interactive Learning Checkpoint at 175m (except in pure Free Drive)
                if (!checkpointTriggered && distanceMeters >= targetCheckpointM) {
                    checkpointTriggered = true
                    if (scenario.requiresFullStop && !cameToFullStopNearLine && mode != SimulatorMode.FREE_DRIVE) {
                        mistakes++
                        score = (score - 15).coerceAtLeast(0)
                        feedbackBanner = "خطأ: لم تتوقف توقفاً تاماً قبل خط التوقف!"
                        feedbackIsWarning = true
                    } else if (scenario.requiresFullStop && cameToFullStopNearLine) {
                        rulesPassed++
                    }

                    if (scenario.requiredIndicator != 0 && mode != SimulatorMode.FREE_DRIVE) {
                        if (indicatorState == scenario.requiredIndicator) {
                            rulesPassed++
                        } else {
                            mistakes++
                            score = (score - 8).coerceAtLeast(0)
                            feedbackBanner = "تذكير: كان يجب تشغيل الغمّاز المناسب قبل المناورة."
                            feedbackIsWarning = true
                        }
                    }

                    if (mode != SimulatorMode.FREE_DRIVE) {
                        speedKmh = 0f
                        isAccelerating = false
                        showDecisionDialog = true
                    }
                }

                // Scenario Finish at 280m (in Free Drive loops smoothly until user exits/finishes)
                if (distanceMeters >= finishDistanceM) {
                    if (mode == SimulatorMode.FREE_DRIVE) {
                        distanceMeters = 0f
                        checkpointTriggered = false
                        cameToFullStopNearLine = false
                    } else {
                        speedKmh = 0f
                        rulesPassed++
                        runCompletedDialog = true
                    }
                }
            }
        }
    }

    // Educational Checkpoint Question Popup
    if (showDecisionDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("موقف مروري تفاعلي", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(scenario.checkpointQuestionAr, fontWeight = FontWeight.Bold)
                    scenario.options.forEachIndexed { idx, opt ->
                        val answered = decisionSelected >= 0
                        val bg = when {
                            !answered -> MaterialTheme.colorScheme.surfaceVariant
                            idx == scenario.correctIndex -> DzEmerald.copy(alpha = 0.22f)
                            idx == decisionSelected -> DzCrimson.copy(alpha = 0.22f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !answered) {
                                    decisionSelected = idx
                                    if (idx == scenario.correctIndex) {
                                        score += 20
                                        rulesPassed++
                                        feedbackBanner = "قرار ممتاز! واصل السياقة حتى نهاية المقطع."
                                        feedbackIsWarning = false
                                    } else {
                                        mistakes++
                                        score = (score - 10).coerceAtLeast(0)
                                        feedbackBanner = "انتبه للقاعدة المرورية ثم واصل السياقة."
                                        feedbackIsWarning = true
                                    }
                                }
                        ) {
                            Text(opt, modifier = Modifier.padding(11.dp), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (decisionSelected >= 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "القاعدة القانونية: ${scenario.ruleExplanationAr}",
                                modifier = Modifier.padding(10.dp),
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDecisionDialog = false },
                    enabled = decisionSelected >= 0
                ) {
                    Text("متابعة القيادة")
                }
            }
        )
    }

    if (runCompletedDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("اكتمل سيناريو السياقة!", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(scenario.titleAr, fontWeight = FontWeight.Bold)
                    Text("النتيجة النهائية: $score / 120 نقطة", color = DzEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("قواعد مطبقة بنجاح: $rulesPassed • الأخطاء المرصودة: $mistakes")
                    Text("القاعدة المستفادة: ${scenario.ruleExplanationAr}", fontSize = 13.sp)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onFinishRun(score, 120, mistakes, rulesPassed, elapsedSeconds.coerceAtLeast(5))
                }) {
                    Text("حفظ التقدم والعودة")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1120))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top HUD Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111827))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitToLobby, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "خروج", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(scenario.titleAr, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "المسافة: ${distanceMeters.toInt()}/280 م • النقاط: $score • الأخطاء: $mistakes",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.size(38.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(DzCrimson),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(26.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${scenario.speedLimitKmh}", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Live Educational Feedback Strip
        Surface(
            color = if (feedbackIsWarning) Color(0xFF7F1D1D) else Color(0xFF064E3B),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = feedbackBanner,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // =====================================================================
        // FIRST-PERSON CAR POV WINDSHIELD, MIRRORS, DASHBOARD & STEERING WHEEL
        // =====================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawFirstPersonCarPov(
                    scenario = scenario,
                    distanceM = distanceMeters,
                    speedKmh = speedKmh,
                    lateralOffset = lateralOffset,
                    wheelAngleDeg = steeringWheelDeg,
                    headlightsOn = headlightsOn,
                    indicator = indicatorState,
                    blinkOn = blinkPhase,
                    handbrakeOn = handbrakeOn,
                    gear = gear,
                    hornActive = hornActive,
                )
            }
        }

        // =====================================================================
        // TOUCH DRIVING CONTROLS PANEL
        // =====================================================================
        Surface(
            color = Color(0xFF0F172A),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Auxiliary switches (Left Indicator, Right Indicator, Headlights, Horn, Gear, Handbrake)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CockpitToggleChip(
                        label = "غمّاز ◀",
                        active = indicatorState == +1, // RTL: right button / clear Arabic label
                        activeColor = DzEmerald,
                        onClick = { indicatorState = if (indicatorState == 1) 0 else 1 },
                        modifier = Modifier.weight(1f),
                        displayText = "يمين ↱"
                    )
                    CockpitToggleChip(
                        label = "غمّاز ▶",
                        active = indicatorState == -1,
                        activeColor = DzEmerald,
                        onClick = { indicatorState = if (indicatorState == -1) 0 else -1 },
                        modifier = Modifier.weight(1f),
                        displayText = "يسار ↰"
                    )
                    CockpitToggleChip(
                        label = "أضواء",
                        active = headlightsOn,
                        activeColor = Color(0xFF38BDF8),
                        onClick = { headlightsOn = !headlightsOn },
                        modifier = Modifier.weight(0.9f),
                        displayText = if (headlightsOn) "💡 شغالة" else "💡 أضواء"
                    )
                    CockpitToggleChip(
                        label = "منبه",
                        active = hornActive,
                        activeColor = DzGold,
                        onClick = {
                            hornActive = true
                            feedbackBanner = "تنبيه: لا تستعمل المنبه الصوتي داخل المدن إلا لخطر فوري!"
                        },
                        modifier = Modifier.weight(0.8f),
                        displayText = "📯"
                    )
                    CockpitToggleChip(
                        label = "السرعة",
                        active = gear == "D",
                        activeColor = Color(0xFF6366F1),
                        onClick = {
                            if (speedKmh < 2f) {
                                gear = if (gear == "D") "P" else "D"
                            }
                        },
                        modifier = Modifier.weight(0.75f),
                        displayText = gear
                    )
                    CockpitToggleChip(
                        label = "فرامل اليد",
                        active = handbrakeOn,
                        activeColor = DzCrimson,
                        onClick = {
                            handbrakeOn = !handbrakeOn
                            if (!handbrakeOn) {
                                feedbackBanner = "تم تحرير فرامل اليد. انطلق بحذر!"
                                feedbackIsWarning = false
                            }
                        },
                        modifier = Modifier.weight(1.1f),
                        displayText = if (handbrakeOn) "(P) مشدودة" else "(P) محررة"
                    )
                }

                // Row 2: Primary Touch Pedals & Steering Controls (Hold-to-steer / Hold-to-accelerate & brake)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Steering Right & Left (Recall RTL layout: first item appears on RIGHT, second on LEFT!)
                    HoldControlPad(
                        title = "توجيه يمين ↱",
                        bgColor = Color(0xFF1E293B),
                        onPressChanged = { pressed -> steerDir = if (pressed) +1 else if (steerDir == +1) 0 else steerDir },
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                    )
                    HoldControlPad(
                        title = "↰ توجيه يسار",
                        bgColor = Color(0xFF1E293B),
                        onPressChanged = { pressed -> steerDir = if (pressed) -1 else if (steerDir == -1) 0 else steerDir },
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                    )
                    HoldControlPad(
                        title = "فرامل ■",
                        bgColor = Color(0xFF991B1B),
                        onPressChanged = { pressed ->
                            isBraking = pressed
                            if (pressed) isAccelerating = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                    )
                    HoldControlPad(
                        title = "بنزين ▲",
                        bgColor = Color(0xFF15803D),
                        onPressChanged = { pressed ->
                            isAccelerating = pressed
                            if (pressed) isBraking = false
                        },
                        modifier = Modifier
                            .weight(1.15f)
                            .height(58.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CockpitToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    displayText: String = label,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor else Color(0xFF1E293B),
        modifier = modifier
            .height(36.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = displayText,
                color = if (active && activeColor == DzGold) Color.Black else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HoldControlPad(
    title: String,
    bgColor: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDown by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDown) bgColor.copy(alpha = 0.72f) else bgColor,
        shadowElevation = if (isDown) 1.dp else 4.dp,
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isDown = true
                    onPressChanged(true)
                    tryAwaitRelease()
                    isDown = false
                    onPressChanged(false)
                }
            )
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp
            )
        }
    }
}

private fun DrawScope.drawFirstPersonCarPov(
    scenario: DrivingScenario,
    distanceM: Float,
    speedKmh: Float,
    lateralOffset: Float,
    wheelAngleDeg: Float,
    headlightsOn: Boolean,
    indicator: Int,
    blinkOn: Boolean,
    handbrakeOn: Boolean,
    gear: String,
    hornActive: Boolean,
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.37f
    val dashTopY = h * 0.73f

    // 1. Sky & Environment (Day / Night / Rain / Fog / Highway)
    val skyBrush = when (scenario.environment) {
        "NIGHT" -> Brush.verticalGradient(listOf(Color(0xFF020617), Color(0xFF0F172A)), 0f, horizonY)
        "RAIN" -> Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF64748B)), 0f, horizonY)
        "FOG" -> Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1)), 0f, horizonY)
        else -> Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF7DD3FC)), 0f, horizonY)
    }
    drawRect(skyBrush, topLeft = Offset.Zero, size = Size(w, horizonY))

    // Ground
    val groundColor = when (scenario.environment) {
        "NIGHT" -> Color(0xFF062016)
        "FOG" -> Color(0xFF64748B)
        else -> Color(0xFF14532D)
    }
    drawRect(groundColor, topLeft = Offset(0f, horizonY), size = Size(w, dashTopY - horizonY))

    // Maqam Echahid silhouette on horizon
    val vanishX = w * (0.5f + scenario.roadCurve * 0.35f - lateralOffset * 0.25f)
    val maqamX = vanishX - w * 0.16f
    val maqam = Path().apply {
        moveTo(maqamX - 16f, horizonY)
        lineTo(maqamX - 3f, horizonY - 42f)
        lineTo(maqamX + 3f, horizonY - 42f)
        lineTo(maqamX + 16f, horizonY)
        close()
    }
    drawPath(maqam, if (scenario.environment == "NIGHT") Color(0xFFFDE68A).copy(alpha = 0.55f) else Color(0xFFE2E8F0))

    // 2. Perspective Road Trapezoid
    val roadBottomCenter = w * (0.5f - lateralOffset * 0.48f)
    val roadTopHalf = w * (if (scenario.environment == "HIGHWAY") 0.11f else 0.075f)
    val roadBottomHalf = w * 0.52f

    val roadPath = Path().apply {
        moveTo(vanishX - roadTopHalf, horizonY)
        lineTo(vanishX + roadTopHalf, horizonY)
        lineTo(roadBottomCenter + roadBottomHalf, dashTopY)
        lineTo(roadBottomCenter - roadBottomHalf, dashTopY)
        close()
    }
    drawPath(roadPath, if (scenario.environment == "RAIN") Color(0xFF1E293B) else Color(0xFF334155))

    // Headlight cone illumination at night / fog / rain
    if (headlightsOn && scenario.environment in setOf("NIGHT", "FOG", "RAIN")) {
        val beam = Path().apply {
            moveTo(w * 0.35f, dashTopY)
            lineTo(vanishX - roadTopHalf * 1.4f, horizonY + 12f)
            lineTo(vanishX + roadTopHalf * 1.4f, horizonY + 12f)
            lineTo(w * 0.65f, dashTopY)
            close()
        }
        drawPath(beam, Color(0xFFFEF08A).copy(alpha = 0.18f))
    }

    // Road Edge Lines
    drawLine(Color.White, Offset(vanishX - roadTopHalf, horizonY), Offset(roadBottomCenter - roadBottomHalf * 0.92f, dashTopY), strokeWidth = 4f)
    drawLine(Color.White, Offset(vanishX + roadTopHalf, horizonY), Offset(roadBottomCenter + roadBottomHalf * 0.92f, dashTopY), strokeWidth = 4f)

    // Animated Perspective Center Dashed Line
    val phase = (distanceM % 12f) / 12f
    for (i in 0..6) {
        val t1 = ((i + phase) / 7f).coerceIn(0f, 1f)
        val t2 = ((i + phase + 0.45f) / 7f).coerceIn(0f, 1f)
        // Perspective quadratic depth
        val p1 = t1 * t1
        val p2 = t2 * t2
        val y1 = horizonY + (dashTopY - horizonY) * p1
        val y2 = horizonY + (dashTopY - horizonY) * p2
        val x1 = vanishX + (roadBottomCenter - vanishX) * p1
        val x2 = vanishX + (roadBottomCenter - vanishX) * p2
        drawLine(Color(0xFFF8FAFC), Offset(x1, y1), Offset(x2, y2), strokeWidth = 2f + 6f * p2)
    }

    // 3. Approaching Checkpoint Element (175m target: visible from 75m..185m)
    val distToCheckpoint = 175f - distanceM
    if (distToCheckpoint in -8f..110f) {
        val progress = (1f - (distToCheckpoint.coerceAtLeast(0f) / 110f)).coerceIn(0.05f, 1f)
        val depth = progress * progress
        val elemY = horizonY + (dashTopY - horizonY) * (0.12f + 0.78f * depth)
        val roadHalfAtElem = roadTopHalf + (roadBottomHalf - roadTopHalf) * depth
        val centerAtElem = vanishX + (roadBottomCenter - vanishX) * depth

        // STOP line or Zebra crosswalk on road
        if (scenario.requiresFullStop) {
            if (scenario.signLabel == "PEDESTRIAN") {
                for (stripe in -4..4) {
                    val sx = centerAtElem + stripe * (roadHalfAtElem * 0.18f)
                    drawRect(
                        Color.White,
                        topLeft = Offset(sx - 5f * progress, elemY),
                        size = Size(10f * progress, 16f * progress)
                    )
                }
            } else {
                drawLine(
                    Color.White,
                    Offset(centerAtElem, elemY),
                    Offset(centerAtElem + roadHalfAtElem * 0.9f, elemY),
                    strokeWidth = (10f * progress).coerceAtLeast(3f)
                )
            }
        }

        // Roadside Traffic Sign / Traffic Light on Right edge
        val signX = centerAtElem + roadHalfAtElem * 1.05f
        val signScale = (26f + 62f * depth)
        drawLine(Color.LightGray, Offset(signX, elemY), Offset(signX, elemY - signScale * 1.2f), strokeWidth = 4f * progress + 1.5f)
        val badgeCenter = Offset(signX, elemY - signScale * 1.35f)
        when (scenario.signLabel) {
            "STOP" -> {
                drawCircle(Color(0xFFDC2626), signScale * 0.45f, badgeCenter)
                drawSimText("STOP", badgeCenter.x, badgeCenter.y + signScale * 0.12f, signScale * 0.25f, android.graphics.Color.WHITE)
            }
            "LIGHT_RED" -> {
                drawRoundRect(
                    Color(0xFF111827),
                    Offset(badgeCenter.x - signScale * 0.22f, badgeCenter.y - signScale * 0.48f),
                    Size(signScale * 0.44f, signScale * 0.96f),
                    CornerRadius(8f, 8f)
                )
                drawCircle(Color(0xFFEF4444), signScale * 0.13f, Offset(badgeCenter.x, badgeCenter.y - signScale * 0.26f))
                drawCircle(Color(0xFF3F3416), signScale * 0.12f, badgeCenter)
                drawCircle(Color(0xFF143822), signScale * 0.12f, Offset(badgeCenter.x, badgeCenter.y + signScale * 0.26f))
            }
            "ROADWORKS" -> {
                drawCircle(Color(0xFFFACC15), signScale * 0.45f, badgeCenter)
                drawSimText("40", badgeCenter.x, badgeCenter.y + signScale * 0.12f, signScale * 0.30f, android.graphics.Color.BLACK)
            }
            else -> {
                drawCircle(Color.White, signScale * 0.44f, badgeCenter)
                drawCircle(Color(0xFFDC2626), signScale * 0.40f, badgeCenter, style = Stroke(width = signScale * 0.09f))
                drawSimText(scenario.signLabel.take(4), badgeCenter.x, badgeCenter.y + signScale * 0.11f, signScale * 0.22f, android.graphics.Color.BLACK)
            }
        }

        // Crossing Pedestrian if applicable
        if (scenario.hasPedestrian) {
            val pedX = centerAtElem + sin(distanceM * 0.08f) * roadHalfAtElem * 0.35f
            drawCircle(Color(0xFFFDE68A), 9f * progress + 3f, Offset(pedX, elemY - 28f * progress))
            drawLine(Color(0xFF38BDF8), Offset(pedX, elemY - 20f * progress), Offset(pedX, elemY - 4f * progress), strokeWidth = 6f * progress + 2f)
        }
    }

    // Other Vehicles (Lead car in right lane / Oncoming car in left lane)
    if (scenario.hasLeadCar) {
        val carY = horizonY + (dashTopY - horizonY) * 0.48f
        val carX = vanishX + (roadBottomCenter - vanishX) * 0.48f + w * 0.09f
        drawRoundRect(Color(0xFFF59E0B), Offset(carX - 28f, carY - 22f), Size(56f, 36f), CornerRadius(8f, 8f))
        drawRect(Color(0xFF1E293B), Offset(carX - 21f, carY - 18f), Size(42f, 12f))
        drawCircle(Color(0xFFEF4444), 4.5f, Offset(carX - 20f, carY + 6f))
        drawCircle(Color(0xFFEF4444), 4.5f, Offset(carX + 20f, carY + 6f))
    }
    if (scenario.hasOncomingCar) {
        val oncT = ((distanceM % 140f) / 140f).coerceIn(0.15f, 0.85f)
        val carY = horizonY + (dashTopY - horizonY) * (oncT * oncT)
        val carX = vanishX + (roadBottomCenter - vanishX) * (oncT * oncT) - w * (0.04f + 0.14f * oncT)
        val sc = 0.5f + oncT
        drawRoundRect(Color(0xFFE2E8F0), Offset(carX - 22f * sc, carY - 16f * sc), Size(44f * sc, 28f * sc), CornerRadius(7f, 7f))
        drawCircle(Color(0xFFFEF08A), 4f * sc, Offset(carX - 14f * sc, carY + 4f * sc))
        drawCircle(Color(0xFFFEF08A), 4f * sc, Offset(carX + 14f * sc, carY + 4f * sc))
    }

    // Weather Overlays (Rain Streaks or Fog Veil)
    if (scenario.environment == "RAIN") {
        for (r in 0..22) {
            val rx = ((r * 57f + distanceM * 19f) % w)
            val ry = ((r * 41f + distanceM * 33f) % dashTopY)
            drawLine(Color(0xFFBAE6FD).copy(alpha = 0.5f), Offset(rx, ry), Offset(rx - 8f, ry + 22f), strokeWidth = 2f)
        }
    } else if (scenario.environment == "FOG") {
        drawRect(Color(0xFFE2E8F0).copy(alpha = 0.42f), Offset.Zero, Size(w, dashTopY))
    }

    // 4. Rear-View Mirror (Top Center) & Left/Right Side Mirrors
    val mirrorW = w * 0.30f
    val mirrorH = 38f
    drawRoundRect(
        Color(0xFF1E293B),
        topLeft = Offset(w * 0.5f - mirrorW / 2f, 10f),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        Color(0xFF94A3B8),
        topLeft = Offset(w * 0.5f - mirrorW / 2f, 10f),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 2.5f)
    )
    if (scenario.hasEmergencyBehind) {
        val flashCol = if (blinkOn) Color(0xFFEF4444) else Color(0xFF3B82F6)
        drawCircle(flashCol, 9f, Offset(w * 0.5f, 29f))
        drawSimText("إسعاف 🚑", w * 0.5f, 33f, 18f, android.graphics.Color.WHITE)
    } else {
        drawSimText("المرآة الخلفية", w * 0.5f, 33f, 16f, android.graphics.Color.LTGRAY)
    }

    // Side Mirrors
    drawRoundRect(Color(0xFF1E293B), Offset(6f, dashTopY - 48f), Size(48f, 34f), CornerRadius(10f, 10f))
    drawRoundRect(Color(0xFF64748B), Offset(6f, dashTopY - 48f), Size(48f, 34f), CornerRadius(10f, 10f), style = Stroke(2f))
    drawRoundRect(Color(0xFF1E293B), Offset(w - 54f, dashTopY - 48f), Size(48f, 34f), CornerRadius(10f, 10f))
    drawRoundRect(Color(0xFF64748B), Offset(w - 54f, dashTopY - 48f), Size(48f, 34f), CornerRadius(10f, 10f), style = Stroke(2f))

    // 5. Car Hood & Cockpit Dashboard Panel
    val hood = Path().apply {
        moveTo(w * 0.14f, dashTopY)
        lineTo(w * 0.28f, dashTopY - 14f)
        lineTo(w * 0.72f, dashTopY - 14f)
        lineTo(w * 0.86f, dashTopY)
        close()
    }
    drawPath(hood, Color(0xFFE2E8F0))

    drawRoundRect(
        Color(0xFF0F172A),
        topLeft = Offset(0f, dashTopY - 4f),
        size = Size(w, h - dashTopY + 8f),
        cornerRadius = CornerRadius(28f, 28f)
    )

    // Instrument Cluster (Speedometer, Blinkers, Gear, Lights, Handbrake)
    val clusterCenter = Offset(w * 0.5f, dashTopY + (h - dashTopY) * 0.46f)
    drawRoundRect(
        Color(0xFF1E293B),
        topLeft = Offset(w * 0.22f, dashTopY + 10f),
        size = Size(w * 0.56f, (h - dashTopY) - 18f),
        cornerRadius = CornerRadius(20f, 20f)
    )

    val overLimit = speedKmh > scenario.speedLimitKmh + 2f
    drawSimText(
        "${speedKmh.toInt()} كم/سا",
        clusterCenter.x,
        clusterCenter.y + 4f,
        32f,
        if (overLimit) android.graphics.Color.RED else android.graphics.Color.WHITE
    )
    drawSimText(
        "السرعة: $gear  ${if (handbrakeOn) "• (P)" else ""}  ${if (headlightsOn) "• 💡" else ""}  ${if (hornActive) "• 📯" else ""}",
        clusterCenter.x,
        clusterCenter.y + 28f,
        17f,
        android.graphics.Color.CYAN
    )

    // Left & Right Turn Indicator Arrows on Dashboard
    if (indicator == -1 && blinkOn) {
        drawSimText("◀", w * 0.28f, clusterCenter.y + 4f, 28f, android.graphics.Color.GREEN)
    }
    if (indicator == 1 && blinkOn) {
        drawSimText("▶", w * 0.72f, clusterCenter.y + 4f, 28f, android.graphics.Color.GREEN)
    }

    // 6. Rotating First-Person Steering Wheel
    val wheelCenter = Offset(w * 0.24f, h - 18f)
    val wheelRadius = (h - dashTopY) * 0.72f
    rotate(wheelAngleDeg, wheelCenter) {
        drawCircle(
            Color(0xFF334155),
            radius = wheelRadius,
            center = wheelCenter,
            style = Stroke(width = 16f)
        )
        drawLine(Color(0xFF475569), Offset(wheelCenter.x - wheelRadius, wheelCenter.y), Offset(wheelCenter.x + wheelRadius, wheelCenter.y), strokeWidth = 12f)
        drawLine(Color(0xFF475569), wheelCenter, Offset(wheelCenter.x, wheelCenter.y + wheelRadius), strokeWidth = 12f)
        drawCircle(Color(0xFF1E293B), radius = 20f, center = wheelCenter)
        drawSimText("DZ", wheelCenter.x, wheelCenter.y + 5f, 15f, android.graphics.Color.YELLOW)
    }
}

private fun DrawScope.drawSimText(text: String, x: Float, y: Float, sizePx: Float, colorInt: Int) {
    drawContext.canvas.nativeCanvas.apply {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawText(text, x, y, p)
    }
}
