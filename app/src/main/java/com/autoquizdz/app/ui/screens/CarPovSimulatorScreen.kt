package com.autoquizdz.app.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.R
import com.autoquizdz.app.data.local.SimulatorResultEntity
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.ui.theme.DzEmerald
import com.autoquizdz.app.ui.theme.DzGold
import kotlin.math.cos
import kotlin.math.sin

enum class SimulatorMode(val key: String, val titleAr: String, val descAr: String) {
    LEARNING("learning", "وضع التعلم التفاعلي", "يتوقف عند النقاط الحرجة ويسألك عن القرار القانوني الصحيح"),
    FREE_DRIVE("free_drive", "القيادة الحرة", "تدرب بحرية على المقود، الغمّاز، الدواسات الثلاث، والأضواء"),
    RULES_CHALLENGE("rules_challenge", "تحدي قواعد المرور", "تقييم فوري للسرعة، المسافة، حزام الأمان، فرامل اليد، والأضواء"),
    INTERSECTION_CHALLENGE("intersection", "تحدي التقاطعات والأولوية", "تركيز على الملتقيات، الدوارات، وإشارة قف"),
    SIGNS_CHALLENGE("signs_challenge", "تحدي إشارات المرور", "الامتثال العملي لإشارات الطريق أثناء السياقة"),
    EXAM_MODE("exam_mode", "امتحان السياقة الافتراضي", "اختبار تقييمي متكامل يحفظ نتيجتك في سجلك"),
}

data class DrivingScenario(
    val id: Int,
    val titleAr: String,
    val environment: String, // DAY, NIGHT, RAIN, FOG, HIGHWAY
    val speedLimitKmh: Int,
    val signLabel: String, // STOP, YIELD, LIGHT_RED, ROUNDABOUT, PEDESTRIAN, OVERTAKE, HIGHWAY, EMERGENCY, ROADWORKS, 80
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
            listOf("التوقف التام (0 كم/سا) بالضغط على الفرامل والواصل وفسح المرور لليمين واليسار", "تخفيض السرعة إلى 15 كم/سا والمرور دون سكون", "استعمال المنبه الصوتي والمرور بسرعة"),
            0, "إشارة قف تلزم بالتوقف التام عند الخط الأبيض في جميع الأحوال قبل التحقق من خلو التقاطع.",
            requiresFullStop = true
        ),
        DrivingScenario(
            3, "3. التوقف عند الإشارة الضوئية الحمراء والعبور", "DAY", 30, "LIGHT_RED", 0f, false, false, true, false,
            "الإشارة الضوئية حمراء أمامك ويعبر راجل ممر الراجلين؛ ما التصرف الواجب؟",
            listOf("اضغط الفرامل والواصل (اللومبرياج) وتوقف تماماً قبل خط التوقف وممر الراجلين", "زيادة السرعة لعبور الملتقى قبل المركبات الأخرى", "الانعطاف يساراً بدون توقف"),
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
            7, "7. ممر عبور الراجلين", "DAY", 30, "PEDESTRIAN", 0f, false, false, true, false,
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
            listOf("مراقبة المرآة، تشغيل غمّاز اليمين، التباطؤ السلس، ثم شد فرامل اليد والوضع المحايد بعد السكون", "الفرملة المفاجئة وسط المسلك دون غمّاز", "الركن فوق الرصيف المخصص للمشاة"),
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
                title = { Text("محاكي السياقة التفاعلي (Car POV)", fontWeight = FontWeight.ExtraBold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero POV Artwork Card using the user's supplied POV driving image
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_pov_hero_preview),
                            contentDescription = "مقصورة القيادة من منظور السائق",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xDD0B1120))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "أكاديمية السياقة التفاعلية — منظور المقصورة",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "تحكم كامل بالمقود، الدواسات الثلاث (الواصل، الفرامل، البنزين)، الغمّاز والأضواء",
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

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
                val envInfo: Pair<String, ImageVector> = when (sc.environment) {
                    "RAIN" -> "ممطرة" to Icons.Default.WaterDrop
                    "NIGHT" -> "ليلية" to Icons.Default.NightsStay
                    "FOG" -> "ضبابية" to Icons.Default.Cloud
                    "HIGHWAY" -> "طريق سيار" to Icons.Default.AddRoad
                    else -> "نهارية جافة" to Icons.Default.WbSunny
                }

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
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = envInfo.second,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "الحد الأقصى: ${sc.speedLimitKmh} كم/سا • البيئة: ${envInfo.first}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
    var speedKmh by remember { mutableFloatStateOf(0f) }
    var distanceMeters by remember { mutableFloatStateOf(0f) }
    var lateralOffset by remember { mutableFloatStateOf(0.16f) }
    var steeringWheelDeg by remember { mutableFloatStateOf(0f) }

    var isClutchPressed by remember { mutableStateOf(false) }
    var isBraking by remember { mutableStateOf(false) }
    var isAccelerating by remember { mutableStateOf(false) }
    var steerDir by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 center

    var gear by remember { mutableStateOf("D") } // N, D, R
    var seatbeltOn by remember { mutableStateOf(true) }
    var hazardLightsOn by remember { mutableStateOf(false) }
    var handbrakeOn by remember { mutableStateOf(true) }
    var headlightsOn by remember { mutableStateOf(scenario.environment == "NIGHT") }
    var indicatorState by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 off
    var hornActive by remember { mutableStateOf(false) }

    var score by remember { mutableIntStateOf(100) }
    var mistakes by remember { mutableIntStateOf(0) }
    var rulesPassed by remember { mutableIntStateOf(0) }
    var feedbackBanner by remember {
        mutableStateOf("حرّر فرامل اليد الحمراء واضغط دواسة البنزين للانطلاق في المسلك الأيمن")
    }

    var checkpointTriggered by remember { mutableStateOf(false) }
    var showDecisionDialog by remember { mutableStateOf(false) }
    var decisionSelected by remember { mutableIntStateOf(-1) }
    var cameToFullStopNearLine by remember { mutableStateOf(false) }
    var runCompletedDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var blinkPhase by remember { mutableStateOf(false) }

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

    // ~60 FPS Driving Engine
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

                val targetWheel = steerDir * 44f
                steeringWheelDeg += (targetWheel - steeringWheelDeg) * (dt * 9f)
                if (speedKmh > 1f) {
                    lateralOffset = (lateralOffset + steerDir * dt * 0.55f).coerceIn(-0.46f, 0.46f)
                }

                if (isAccelerating) {
                    if (handbrakeOn) {
                        feedbackBanner = "تنبيه: حرّر فرامل اليد أولاً من الزر الأحمر على اليمين!"
                    } else if (!seatbeltOn) {
                        feedbackBanner = "تنبيه السلامة: اربط حزام الأمان أولاً قبل الانطلاق!"
                    } else if (gear == "N") {
                        feedbackBanner = "تنبيه: بدّل السرعة من الوضع المحايد (N) إلى (D) للانطلاق!"
                    } else {
                        speedKmh = (speedKmh + 34f * dt).coerceAtMost(135f)
                    }
                } else if (isBraking) {
                    speedKmh = (speedKmh - 68f * dt).coerceAtLeast(0f)
                } else {
                    speedKmh = (speedKmh - 11f * dt).coerceAtLeast(0f)
                }

                distanceMeters += (speedKmh / 3.6f) * dt

                speedPenaltyCooldown = (speedPenaltyCooldown - dt).coerceAtLeast(0f)
                if (speedKmh > scenario.speedLimitKmh + 5f && speedPenaltyCooldown <= 0f) {
                    mistakes++
                    score = (score - 8).coerceAtLeast(0)
                    speedPenaltyCooldown = 3.5f
                    feedbackBanner = "تجاوزت السرعة المحددة (${scenario.speedLimitKmh} كم/سا)! خفّض سرعتك فوراً."
                }

                if (scenario.requiresLightsOn && distanceMeters > 35f && !lightPenaltyChecked) {
                    lightPenaltyChecked = true
                    if (!headlightsOn) {
                        mistakes++
                        score = (score - 10).coerceAtLeast(0)
                        feedbackBanner = "تنبيه قانوني: شغّل أضواء التلاقي في هذه الظروف!"
                    } else {
                        rulesPassed++
                        feedbackBanner = "ممتاز! أضواء التلاقي مشتعلة وفق القانون."
                    }
                }

                if (distanceMeters in 135f..188f && speedKmh < 1.5f) {
                    cameToFullStopNearLine = true
                }

                if (!checkpointTriggered && distanceMeters >= targetCheckpointM) {
                    checkpointTriggered = true
                    if (scenario.requiresFullStop && !cameToFullStopNearLine && mode != SimulatorMode.FREE_DRIVE) {
                        mistakes++
                        score = (score - 15).coerceAtLeast(0)
                        feedbackBanner = "خطأ: لم تتوقف توقفاً تاماً قبل خط التوقف!"
                    } else if (scenario.requiresFullStop && cameToFullStopNearLine) {
                        rulesPassed++
                    }

                    if (scenario.requiredIndicator != 0 && mode != SimulatorMode.FREE_DRIVE) {
                        if (indicatorState == scenario.requiredIndicator) {
                            rulesPassed++
                        } else {
                            mistakes++
                            score = (score - 8).coerceAtLeast(0)
                            feedbackBanner = "تذكير: شغّل إشارة تغيير الاتجاه (الغمّاز) قبل المناورة."
                        }
                    }

                    if (mode != SimulatorMode.FREE_DRIVE) {
                        speedKmh = 0f
                        isAccelerating = false
                        showDecisionDialog = true
                    }
                }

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
                                        feedbackBanner = "قرار قانوني سليم! واصل القيادة حتى نهاية المقطع."
                                    } else {
                                        mistakes++
                                        score = (score - 10).coerceAtLeast(0)
                                        feedbackBanner = "راجع القاعدة المرورية ثم أكمل المقطع بحذر."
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

    val scorePct = ((score * 100) / 120).coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E293B))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // =====================================================================
        // 1. TOP ACADEMY HUD CARD (Faithful to Gemini_Generated_Image_asuy6zasuy6zasuy.jpeg)
        // =====================================================================
        Card(
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(14.dp))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF1E3A5F), Color(0xFF2B5282))))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExitToLobby, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "خروج", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "أكاديمية تعليم السياقة — أوتوكويز DZ",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "النتيجة: $scorePct%",
                        color = DzGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF17314F))
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = scenario.titleAr,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${distanceMeters.toInt()}/280 م",
                        color = Color(0xFFBAE6FD),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Crisp White Coaching Instruction Strip with Real Drawn Mini Traffic Signal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEFF6FF))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    MiniTrafficLightGraphic(
                        redOn = scenario.requiresFullStop,
                        yellowOn = !scenario.requiresFullStop && speedKmh > scenario.speedLimitKmh,
                        greenOn = !scenario.requiresFullStop && speedKmh <= scenario.speedLimitKmh
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = feedbackBanner,
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // =====================================================================
        // 2. LIVE CAR POV WINDSHIELD, MIRRORS, DUAL GAUGES, GPS & STEERING WHEEL
        // =====================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Dynamic Windshield + Cabin + Dashboard Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRealisticCabinAndWindshield(
                    scenario = scenario,
                    distanceM = distanceMeters,
                    speedKmh = speedKmh,
                    lateralOffset = lateralOffset,
                    wheelAngleDeg = steeringWheelDeg,
                    headlightsOn = headlightsOn,
                    indicator = indicatorState,
                    hazardOn = hazardLightsOn,
                    blinkOn = blinkPhase,
                    handbrakeOn = handbrakeOn,
                    seatbeltOn = seatbeltOn,
                    gear = gear,
                )
            }
        }

        // =====================================================================
        // 3. COCKPIT FLOOR CONTROLS: LEFT/RIGHT ICON COLUMNS + 3D METALLIC PEDALS
        //    (Matching Gemini_Generated_Image_asuy6zasuy6zasuy.jpeg — ZERO Emojis!)
        // =====================================================================
        Surface(
            color = Color(0xFF1F2733),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Side Stack 1: Right/Left Turn Arrows, Headlights, Horn (Real Vector Icons)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CockpitVectorButton(
                        active = indicatorState == 1,
                        activeBg = Color(0xFF22C55E),
                        inactiveBg = Color(0xFF2E7D32),
                        onClick = { indicatorState = if (indicatorState == 1) 0 else 1 },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "غمّاز يمين", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    CockpitVectorButton(
                        active = indicatorState == -1,
                        activeBg = Color(0xFF22C55E),
                        inactiveBg = Color(0xFF2E7D32),
                        onClick = { indicatorState = if (indicatorState == -1) 0 else -1 },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "غمّاز يسار", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    CockpitVectorButton(
                        active = headlightsOn,
                        activeBg = Color(0xFF0284C7),
                        inactiveBg = Color(0xFF374151),
                        onClick = { headlightsOn = !headlightsOn },
                    ) {
                        HeadlightVectorGlyph(modifier = Modifier.size(22.dp))
                    }
                    CockpitVectorButton(
                        active = hornActive,
                        activeBg = Color(0xFFD97706),
                        inactiveBg = Color(0xFF374151),
                        onClick = {
                            hornActive = true
                            feedbackBanner = "تنبيه: يمنع استعمال المنبه الصوتي داخل المدن إلا لخطر فوري!"
                        },
                    ) {
                        HornVectorGlyph(modifier = Modifier.size(22.dp))
                    }
                }

                // Center Area: Steering Wheel Touch Pads + 3 Metallic Ribbed Foot Pedals (Clutch / Brake / Accel)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Responsive Left / Right Steering Touch Pads
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SteeringTouchPad(
                            label = "توجيه يمين",
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            onPressChanged = { down -> steerDir = if (down) +1 else if (steerDir == +1) 0 else steerDir },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        )
                        SteeringTouchPad(
                            label = "توجيه يسار",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onPressChanged = { down -> steerDir = if (down) -1 else if (steerDir == -1) 0 else steerDir },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        )
                    }

                    // 3D Metallic Foot Pedals with Rubber Ribs & Golden Glow (الواصل / فرامل / بنزين)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        MetallicFootPedal(
                            labelAr = "الواصل",
                            isTallAccel = false,
                            onPressChanged = { down ->
                                isClutchPressed = down
                            },
                            modifier = Modifier
                                .weight(0.9f)
                                .height(86.dp)
                        )
                        MetallicFootPedal(
                            labelAr = "فرامل",
                            isTallAccel = false,
                            onPressChanged = { down ->
                                isBraking = down
                                if (down) isAccelerating = false
                            },
                            modifier = Modifier
                                .weight(1.05f)
                                .height(86.dp)
                        )
                        MetallicFootPedal(
                            labelAr = "بنزين",
                            isTallAccel = true,
                            onPressChanged = { down ->
                                isAccelerating = down
                                if (down) isBraking = false
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .height(98.dp)
                        )
                    }
                }

                // Side Stack 2: Seatbelt, Hazard Warning Triangle, Handbrake Lever, Gear Shift (N/D)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CockpitVectorButton(
                        active = seatbeltOn,
                        activeBg = Color(0xFF059669),
                        inactiveBg = Color(0xFF475569),
                        onClick = { seatbeltOn = !seatbeltOn },
                    ) {
                        Icon(Icons.Default.AirlineSeatReclineNormal, contentDescription = "حزام الأمان", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    CockpitVectorButton(
                        active = hazardLightsOn,
                        activeBg = Color(0xFFF59E0B),
                        inactiveBg = Color(0xFFB45309),
                        onClick = { hazardLightsOn = !hazardLightsOn },
                    ) {
                        HazardTriangleGlyph(modifier = Modifier.size(22.dp))
                    }
                    CockpitVectorButton(
                        active = handbrakeOn,
                        activeBg = Color(0xFFDC2626),
                        inactiveBg = Color(0xFF374151),
                        onClick = {
                            handbrakeOn = !handbrakeOn
                            if (!handbrakeOn) {
                                feedbackBanner = "تم تحرير فرامل اليد. انطلق بحذر في المسلك الأيمن!"
                            }
                        },
                    ) {
                        HandbrakeLeverGlyph(modifier = Modifier.size(22.dp))
                    }
                    CockpitVectorButton(
                        active = gear == "D",
                        activeBg = Color(0xFF2563EB),
                        inactiveBg = Color(0xFF475569),
                        onClick = {
                            if (speedKmh < 2f || isClutchPressed) {
                                gear = if (gear == "D") "N" else "D"
                            }
                        },
                    ) {
                        Text(gear, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CockpitVectorButton(
    active: Boolean,
    activeBg: Color,
    inactiveBg: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeBg else inactiveBg,
        shadowElevation = 3.dp,
        modifier = Modifier
            .size(42.dp)
            .border(1.5.dp, Color.White.copy(alpha = if (active) 0.75f else 0.25f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun SteeringTouchPad(
    label: String,
    icon: ImageVector,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (pressed) Color(0xFF2563EB) else Color(0xFF334155),
        modifier = modifier
            .border(1.dp, Color(0xFF64748B), RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MetallicFootPedal(
    labelAr: String,
    isTallAccel: Boolean,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    onPressChanged(true)
                    tryAwaitRelease()
                    pressed = false
                    onPressChanged(false)
                }
            )
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val w = size.width
            val h = size.height
            // Stem arm from firewall
            drawLine(Color(0xFF0F172A), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.25f), strokeWidth = 10f)

            val padTop = if (isTallAccel) h * 0.08f else h * 0.20f
            val padH = h - padTop - 4f
            // Golden active glow matching reference image
            if (pressed) {
                drawRoundRect(
                    Color(0xFFFACC15).copy(alpha = 0.48f),
                    topLeft = Offset(2f, padTop - 4f),
                    size = Size(w - 4f, padH + 8f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
            // Metallic brushed bezel
            drawRoundRect(
                color = if (pressed) Color(0xFFE2E8F0) else Color(0xFF94A3B8),
                topLeft = Offset(6f, padTop),
                size = Size(w - 12f, padH),
                cornerRadius = CornerRadius(11f, 11f)
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(10f, padTop + 4f),
                size = Size(w - 20f, padH - 8f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Horizontal rubber tread ribs
            val ribCount = if (isTallAccel) 5 else 3
            for (r in 0 until ribCount) {
                val ry = padTop + 12f + r * ((padH - 22f) / ribCount.coerceAtLeast(1))
                drawRoundRect(
                    Color(0xFFCBD5E1),
                    topLeft = Offset(16f, ry),
                    size = Size(w - 32f, 5f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        Text(
            text = labelAr,
            color = if (pressed) DzGold else Color(0xFFE2E8F0),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp
        )
    }
}

@Composable
private fun MiniTrafficLightGraphic(redOn: Boolean, yellowOn: Boolean, greenOn: Boolean) {
    Canvas(modifier = Modifier.size(width = 16.dp, height = 30.dp)) {
        drawRoundRect(Color(0xFF1E293B), Offset.Zero, size, CornerRadius(5f, 5f))
        val cx = size.width / 2f
        drawCircle(if (redOn) Color(0xFFEF4444) else Color(0xFF475569), 3.6f, Offset(cx, 6.5f))
        drawCircle(if (yellowOn) Color(0xFFFACC15) else Color(0xFF475569), 3.6f, Offset(cx, 15f))
        drawCircle(if (greenOn) Color(0xFF22C55E) else Color(0xFF475569), 3.6f, Offset(cx, 23.5f))
    }
}

@Composable
private fun HeadlightVectorGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dome = Path().apply {
            moveTo(w * 0.45f, h * 0.22f)
            cubicTo(w * 0.08f, h * 0.22f, w * 0.08f, h * 0.78f, w * 0.45f, h * 0.78f)
            close()
        }
        drawPath(dome, Color.White)
        for (i in 0..3) {
            val y = h * (0.28f + i * 0.14f)
            drawLine(Color.White, Offset(w * 0.55f, y), Offset(w * 0.90f, y + h * 0.08f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun HornVectorGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(Color.White, Offset(w * 0.14f, h * 0.52f), Offset(w * 0.62f, h * 0.52f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        val bell = Path().apply {
            moveTo(w * 0.58f, h * 0.45f)
            lineTo(w * 0.88f, h * 0.26f)
            lineTo(w * 0.88f, h * 0.76f)
            lineTo(w * 0.58f, h * 0.58f)
            close()
        }
        drawPath(bell, Color.White)
    }
}

@Composable
private fun HazardTriangleGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.5f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.82f)
            lineTo(w * 0.12f, h * 0.82f)
            close()
        }
        drawPath(tri, Color.White, style = Stroke(width = 3f, join = StrokeJoin.Round))
    }
}

@Composable
private fun HandbrakeLeverGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(Color.White, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.82f, h * 0.78f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.30f, h * 0.74f), Offset(w * 0.76f, h * 0.28f), strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
}

// =============================================================================
// FULL FIRST-PERSON CABIN, WINDSHIELD CITYSCAPE, MIRRORS, GAUGES & STEERING WHEEL
// =============================================================================
private fun DrawScope.drawRealisticCabinAndWindshield(
    scenario: DrivingScenario,
    distanceM: Float,
    speedKmh: Float,
    lateralOffset: Float,
    wheelAngleDeg: Float,
    headlightsOn: Boolean,
    indicator: Int,
    hazardOn: Boolean,
    blinkOn: Boolean,
    handbrakeOn: Boolean,
    seatbeltOn: Boolean,
    gear: String,
) {
    val w = size.width
    val h = size.height
    val roofBottomY = h * 0.07f
    val horizonY = h * 0.38f
    val dashTopY = h * 0.61f

    // 1. Sky & Clouds
    val skyBrush = when (scenario.environment) {
        "NIGHT" -> Brush.verticalGradient(listOf(Color(0xFF020617), Color(0xFF1E293B)), roofBottomY, horizonY)
        "RAIN" -> Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF94A3B8)), roofBottomY, horizonY)
        "FOG" -> Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0)), roofBottomY, horizonY)
        else -> Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE)), roofBottomY, horizonY)
    }
    drawRect(skyBrush, topLeft = Offset(0f, roofBottomY), size = Size(w, horizonY - roofBottomY))

    if (scenario.environment == "DAY" || scenario.environment == "HIGHWAY") {
        drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(w * 0.24f, horizonY - 65f), Size(85f, 18f), CornerRadius(12f, 12f))
        drawRoundRect(Color.White.copy(alpha = 0.70f), Offset(w * 0.56f, horizonY - 82f), Size(95f, 20f), CornerRadius(12f, 12f))
    }

    val vanishX = w * (0.5f + scenario.roadCurve * 0.30f - lateralOffset * 0.24f)

    // 2. City Apartment Buildings & Trees on Both Sides of the Road
    val sidewalkColor = if (scenario.environment == "NIGHT") Color(0xFF1E293B) else Color(0xFF94A3B8)
    drawRect(sidewalkColor, Offset(0f, horizonY), Size(w, dashTopY - horizonY))

    // Distant & mid-ground buildings (warm terracotta/cream/blue-grey urban Algerian facade style)
    if (scenario.environment != "HIGHWAY") {
        val leftBuildings = listOf(
            Triple(0.08f, 0.22f, Color(0xFFD99B78)),
            Triple(0.21f, 0.27f, Color(0xFFCBD5E1)),
            Triple(0.30f, 0.17f, Color(0xFFE2B091)),
        )
        leftBuildings.forEach { (xf, hf, col) ->
            val bx = w * xf
            val bh = h * hf
            val shade = if (scenario.environment == "NIGHT") col.copy(alpha = 0.45f) else col
            drawRect(shade, Offset(bx, horizonY - bh + 18f), Size(w * 0.11f, bh))
            for (wy in 0..2) {
                drawRect(Color(0xFF475569).copy(alpha = 0.55f), Offset(bx + 8f, horizonY - bh + 28f + wy * 16f), Size(10f, 10f))
                drawRect(Color(0xFF475569).copy(alpha = 0.55f), Offset(bx + 24f, horizonY - bh + 28f + wy * 16f), Size(10f, 10f))
            }
        }
        val rightBuildings = listOf(
            Triple(0.68f, 0.20f, Color(0xFFBFD4E0)),
            Triple(0.76f, 0.25f, Color(0xFFD8B892)),
            Triple(0.87f, 0.22f, Color(0xFFD99B78)),
        )
        rightBuildings.forEach { (xf, hf, col) ->
            val bx = w * xf
            val bh = h * hf
            val shade = if (scenario.environment == "NIGHT") col.copy(alpha = 0.45f) else col
            drawRect(shade, Offset(bx, horizonY - bh + 18f), Size(w * 0.11f, bh))
            for (wy in 0..2) {
                drawRect(Color(0xFF475569).copy(alpha = 0.55f), Offset(bx + 8f, horizonY - bh + 28f + wy * 16f), Size(10f, 10f))
                drawRect(Color(0xFF475569).copy(alpha = 0.55f), Offset(bx + 24f, horizonY - bh + 28f + wy * 16f), Size(10f, 10f))
            }
        }
    }

    // Lush Green Roadside Trees
    val treeGreen = if (scenario.environment == "NIGHT") Color(0xFF14532D) else Color(0xFF4D9A48)
    for (tx in listOf(w * 0.13f, w * 0.34f, w * 0.67f, w * 0.92f)) {
        drawRect(Color(0xFF78350F), Offset(tx - 3f, horizonY - 10f), Size(6f, 26f))
        drawCircle(treeGreen, 22f, Offset(tx, horizonY - 22f))
        drawCircle(treeGreen.copy(alpha = 0.9f), 16f, Offset(tx - 10f, horizonY - 16f))
    }

    // 3. Perspective Asphalt Road, Double Yellow Divider & White Lane Dashes
    val roadBottomCenter = w * (0.5f - lateralOffset * 0.46f)
    val roadTopHalf = w * 0.08f
    val roadBottomHalf = w * 0.56f

    val roadPath = Path().apply {
        moveTo(vanishX - roadTopHalf, horizonY)
        lineTo(vanishX + roadTopHalf, horizonY)
        lineTo(roadBottomCenter + roadBottomHalf, dashTopY)
        lineTo(roadBottomCenter - roadBottomHalf, dashTopY)
        close()
    }
    drawPath(roadPath, if (scenario.environment == "NIGHT") Color(0xFF1E293B) else Color(0xFF475569))

    if (headlightsOn && scenario.environment in setOf("NIGHT", "FOG", "RAIN")) {
        val beam = Path().apply {
            moveTo(w * 0.32f, dashTopY)
            lineTo(vanishX - roadTopHalf * 1.5f, horizonY + 10f)
            lineTo(vanishX + roadTopHalf * 1.5f, horizonY + 10f)
            lineTo(w * 0.68f, dashTopY)
            close()
        }
        drawPath(beam, Color(0xFFFEF08A).copy(alpha = 0.20f))
    }

    // White curb edge lines
    drawLine(Color.White, Offset(vanishX - roadTopHalf, horizonY), Offset(roadBottomCenter - roadBottomHalf * 0.92f, dashTopY), strokeWidth = 4f)
    drawLine(Color.White, Offset(vanishX + roadTopHalf, horizonY), Offset(roadBottomCenter + roadBottomHalf * 0.92f, dashTopY), strokeWidth = 4f)

    // Double yellow median line on left + white dashed lane divider on right (matching POV reference!)
    val yellowTopX = vanishX - roadTopHalf * 0.16f
    val yellowBotX = roadBottomCenter - roadBottomHalf * 0.18f
    drawLine(Color(0xFFEAB308), Offset(yellowTopX - 1.5f, horizonY), Offset(yellowBotX - 5f, dashTopY), strokeWidth = 3f)
    drawLine(Color(0xFFEAB308), Offset(yellowTopX + 1.5f, horizonY), Offset(yellowBotX + 3f, dashTopY), strokeWidth = 3f)

    val phase = (distanceM % 12f) / 12f
    for (i in 0..5) {
        val t1 = ((i + phase) / 6f).coerceIn(0f, 1f)
        val t2 = ((i + phase + 0.45f) / 6f).coerceIn(0f, 1f)
        val p1 = t1 * t1
        val p2 = t2 * t2
        val y1 = horizonY + (dashTopY - horizonY) * p1
        val y2 = horizonY + (dashTopY - horizonY) * p2
        val x1 = (vanishX + roadTopHalf * 0.30f) + ((roadBottomCenter + roadBottomHalf * 0.28f) - (vanishX + roadTopHalf * 0.30f)) * p1
        val x2 = (vanishX + roadTopHalf * 0.30f) + ((roadBottomCenter + roadBottomHalf * 0.28f) - (vanishX + roadTopHalf * 0.30f)) * p2
        drawLine(Color.White, Offset(x1, y1), Offset(x2, y2), strokeWidth = 2f + 5f * p2)
    }

    // 4. Approaching Intersection Gantry, Real Road Signs, Pedestrian & Traffic Cones
    val distToCheckpoint = 175f - distanceM
    if (distToCheckpoint in -8f..115f) {
        val progress = (1f - (distToCheckpoint.coerceAtLeast(0f) / 115f)).coerceIn(0.08f, 1f)
        val depth = progress * progress
        val elemY = horizonY + (dashTopY - horizonY) * (0.14f + 0.76f * depth)
        val roadHalfAtElem = roadTopHalf + (roadBottomHalf - roadTopHalf) * depth
        val centerAtElem = vanishX + (roadBottomCenter - vanishX) * depth

        // Zebra Crosswalk stripes
        for (stripe in -5..5) {
            val sx = centerAtElem + stripe * (roadHalfAtElem * 0.16f)
            drawRect(Color.White, Offset(sx - 5f * progress, elemY), Size(10f * progress, 12f * progress))
        }

        // Walking human pedestrian on crosswalk (real striding silhouette, NO emoji)
        if (scenario.hasPedestrian) {
            val pedX = centerAtElem + sin(distanceM * 0.07f) * roadHalfAtElem * 0.28f
            val ph = 34f * progress + 12f
            drawCircle(Color(0xFFFDE68A), ph * 0.13f, Offset(pedX, elemY - ph * 0.88f))
            drawLine(Color(0xFF334155), Offset(pedX, elemY - ph * 0.73f), Offset(pedX, elemY - ph * 0.36f), strokeWidth = ph * 0.16f, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E3A8A), Offset(pedX, elemY - ph * 0.36f), Offset(pedX - ph * 0.16f, elemY), strokeWidth = ph * 0.12f, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E3A8A), Offset(pedX, elemY - ph * 0.36f), Offset(pedX + ph * 0.16f, elemY), strokeWidth = ph * 0.12f, cap = StrokeCap.Round)
        }

        // Overhanging Cantilever Traffic Light Gantry (matching POV reference image!)
        val poleX = centerAtElem + roadHalfAtElem * 0.85f
        val gantryTopY = elemY - 110f * progress - 24f
        drawLine(Color(0xFF64748B), Offset(poleX, elemY), Offset(poleX, gantryTopY), strokeWidth = 5f * progress + 2f)
        drawLine(Color(0xFF64748B), Offset(poleX, gantryTopY), Offset(centerAtElem + roadHalfAtElem * 0.15f, gantryTopY), strokeWidth = 4f * progress + 1.5f)
        val tlX = centerAtElem + roadHalfAtElem * 0.15f
        val tlS = 24f * progress + 12f
        drawRoundRect(Color(0xFF1E293B), Offset(tlX - tlS * 0.26f, gantryTopY - tlS * 0.5f), Size(tlS * 0.52f, tlS), CornerRadius(6f, 6f))
        val isRedSignal = scenario.signLabel == "LIGHT_RED" || scenario.requiresFullStop
        drawCircle(if (isRedSignal) Color(0xFFEF4444) else Color(0xFF451A1A), tlS * 0.13f, Offset(tlX, gantryTopY - tlS * 0.28f))
        drawCircle(Color(0xFFFACC15).copy(alpha = 0.35f), tlS * 0.13f, Offset(tlX, gantryTopY))
        drawCircle(if (!isRedSignal) Color(0xFF22C55E) else Color(0xFF143822), tlS * 0.13f, Offset(tlX, gantryTopY + tlS * 0.28f))

        // Right-side Real Road Sign on Pole (STOP octagon / Blue Crosswalk / Speed Limit circle)
        val signPoleX = centerAtElem + roadHalfAtElem * 1.04f
        val sc = 24f + 44f * depth
        drawLine(Color(0xFF64748B), Offset(signPoleX, elemY + 6f), Offset(signPoleX, elemY - sc * 1.2f), strokeWidth = 4f * progress + 1.5f)
        val sCenter = Offset(signPoleX, elemY - sc * 1.38f)
        if (scenario.signLabel == "STOP") {
            drawCircle(Color.White, sc * 0.44f, sCenter)
            drawCircle(Color(0xFFDC2626), sc * 0.40f, sCenter)
            drawPovText("STOP", sCenter.x, sCenter.y + sc * 0.10f, sc * 0.22f, android.graphics.Color.WHITE)
        } else {
            drawCircle(Color.White, sc * 0.43f, sCenter)
            drawCircle(Color(0xFFDC2626), sc * 0.38f, sCenter, style = Stroke(sc * 0.09f))
            drawPovText("${scenario.speedLimitKmh}", sCenter.x, sCenter.y + sc * 0.11f, sc * 0.26f, android.graphics.Color.BLACK)
        }

        // Orange-and-white striped traffic cone on right curb (matching POV reference!)
        val coneX = centerAtElem + roadHalfAtElem * 0.96f
        val coneH = 24f * progress + 8f
        val conePath = Path().apply {
            moveTo(coneX - 3f, elemY + 12f - coneH)
            lineTo(coneX + 3f, elemY + 12f - coneH)
            lineTo(coneX + coneH * 0.42f, elemY + 12f)
            lineTo(coneX - coneH * 0.42f, elemY + 12f)
            close()
        }
        drawPath(conePath, Color(0xFFEA580C))
        drawLine(Color.White, Offset(coneX - coneH * 0.22f, elemY + 12f - coneH * 0.45f), Offset(coneX + coneH * 0.22f, elemY + 12f - coneH * 0.45f), strokeWidth = 3f * progress + 1f)
    }

    // Lead / Oncoming Vehicles
    if (scenario.hasLeadCar) {
        val carY = horizonY + (dashTopY - horizonY) * 0.50f
        val carX = vanishX + (roadBottomCenter - vanishX) * 0.50f + w * 0.11f
        drawRoundRect(Color(0xFF334155), Offset(carX - 26f, carY - 20f), Size(52f, 34f), CornerRadius(8f, 8f))
        drawRect(Color(0xFF94A3B8), Offset(carX - 19f, carY - 16f), Size(38f, 11f))
        drawCircle(Color(0xFFEF4444), 4.2f, Offset(carX - 18f, carY + 6f))
        drawCircle(Color(0xFFEF4444), 4.2f, Offset(carX + 18f, carY + 6f))
    }

    if (scenario.environment == "RAIN") {
        for (r in 0..22) {
            val rx = ((r * 57f + distanceM * 19f) % w)
            val ry = roofBottomY + ((r * 41f + distanceM * 33f) % (dashTopY - roofBottomY))
            drawLine(Color(0xFFBAE6FD).copy(alpha = 0.52f), Offset(rx, ry), Offset(rx - 8f, ry + 20f), strokeWidth = 2f)
        }
    } else if (scenario.environment == "FOG") {
        drawRect(Color(0xFFE2E8F0).copy(alpha = 0.42f), Offset(0f, roofBottomY), Size(w, dashTopY - roofBottomY))
    }

    // =========================================================================
    // 5. CABIN INTERIOR FRAMING: ROOF HEADLINER, A-PILLAR, SIDE & REAR MIRRORS
    // =========================================================================
    // Roof headliner
    val headliner = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, roofBottomY + 16f)
        quadraticTo(w * 0.5f, roofBottomY - 4f, 0f, roofBottomY + 22f)
        close()
    }
    drawPath(headliner, Color(0xFF475569))

    // Left slanted A-pillar & Left Side Mirror
    val aPillar = Path().apply {
        moveTo(0f, 0f)
        lineTo(w * 0.11f, roofBottomY + 12f)
        lineTo(w * 0.22f, dashTopY + 10f)
        lineTo(0f, dashTopY + 25f)
        close()
    }
    drawPath(aPillar, Color(0xFF334155))

    // Left Side Mirror Bezel
    drawRoundRect(Color(0xFF1E293B), Offset(0f, dashTopY - 66f), Size(w * 0.10f, 58f), CornerRadius(14f, 14f))
    drawRoundRect(Color(0xFF93C5FD), Offset(3f, dashTopY - 61f), Size(w * 0.085f, 48f), CornerRadius(10f, 10f))
    drawLine(Color(0xFFEAB308), Offset(8f, dashTopY - 15f), Offset(w * 0.06f, dashTopY - 38f), strokeWidth = 2.5f)

    // Top-Right Panoramic Rear-View Mirror (matching POV reference position!)
    val rvmLeft = w * 0.63f
    val rvmTop = roofBottomY + 14f
    val rvmW = w * 0.33f
    val rvmH = 54f
    drawRect(Color(0xFF1E293B), Offset(rvmLeft + rvmW * 0.45f, roofBottomY), Size(14f, 16f))
    drawRoundRect(Color(0xFF1E293B), Offset(rvmLeft - 4f, rvmTop - 4f), Size(rvmW + 8f, rvmH + 8f), CornerRadius(16f, 16f))
    drawRoundRect(Color(0xFFBAE6FD), Offset(rvmLeft, rvmTop), Size(rvmW, rvmH), CornerRadius(12f, 12f))
    // Road & trailing vehicle inside Rear-View Mirror
    drawRect(Color(0xFF475569), Offset(rvmLeft + 4f, rvmTop + rvmH * 0.55f), Size(rvmW - 8f, rvmH * 0.42f))
    val mirrorCarX = rvmLeft + rvmW * 0.62f
    val mirrorCarY = rvmTop + rvmH * 0.52f
    drawRoundRect(
        if (scenario.hasEmergencyBehind) Color.White else Color(0xFF334155),
        Offset(mirrorCarX - 18f, mirrorCarY - 8f),
        Size(36f, 22f),
        CornerRadius(5f, 5f)
    )
    if (scenario.hasEmergencyBehind) {
        val lightBar = if (blinkOn) Color(0xFFEF4444) else Color(0xFF3B82F6)
        drawRect(lightBar, Offset(mirrorCarX - 10f, mirrorCarY - 12f), Size(20f, 4f))
    }

    // =========================================================================
    // 6. FULL DASHBOARD CONSOLE, DUAL ANALOG GAUGES, CENTER GPS & STEERING WHEEL
    // =========================================================================
    drawRoundRect(
        Color(0xFF27303F),
        topLeft = Offset(0f, dashTopY),
        size = Size(w, h - dashTopY + 12f),
        cornerRadius = CornerRadius(24f, 24f)
    )

    // Left Instrument Binnacle (Dual Analog Gauges: Speedometer + RPM Tachometer + Center Gear/Blinkers)
    val binnacleLeft = w * 0.16f
    val binnacleW = w * 0.42f
    val binnacleTop = dashTopY + 12f
    val binnacleH = (h - dashTopY) * 0.58f
    drawRoundRect(
        Color(0xFF0F172A),
        topLeft = Offset(binnacleLeft, binnacleTop),
        size = Size(binnacleW, binnacleH),
        cornerRadius = CornerRadius(22f, 22f)
    )

    val dialR = minOf(binnacleW * 0.20f, binnacleH * 0.40f)
    val speedDialC = Offset(binnacleLeft + binnacleW * 0.25f, binnacleTop + binnacleH * 0.54f)
    val rpmDialC = Offset(binnacleLeft + binnacleW * 0.75f, binnacleTop + binnacleH * 0.54f)

    // Analog Speedometer Dial
    drawCircle(Color(0xFF1E293B), dialR, speedDialC)
    drawCircle(Color(0xFF64748B), dialR, speedDialC, style = Stroke(2.5f))
    val speedAngle = Math.toRadians((140.0 + (speedKmh.coerceIn(0f, 180f) / 180f) * 240.0))
    drawLine(
        Color(0xFFEF4444),
        speedDialC,
        Offset(speedDialC.x + (dialR * 0.82f * cos(speedAngle)).toFloat(), speedDialC.y + (dialR * 0.82f * sin(speedAngle)).toFloat()),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )
    drawPovText("${speedKmh.toInt()}", speedDialC.x, speedDialC.y + dialR * 0.55f, 16f, android.graphics.Color.WHITE)

    // Center Gear & Indicator LEDs
    val midGaugeX = binnacleLeft + binnacleW * 0.50f
    drawPovText(gear, midGaugeX, binnacleTop + binnacleH * 0.56f, 22f, android.graphics.Color.GREEN)
    if ((indicator == -1 || hazardOn) && blinkOn) {
        drawTriangleArrow(Offset(midGaugeX - 20f, binnacleTop + binnacleH * 0.24f), left = true, Color(0xFF22C55E))
    }
    if ((indicator == 1 || hazardOn) && blinkOn) {
        drawTriangleArrow(Offset(midGaugeX + 20f, binnacleTop + binnacleH * 0.24f), left = false, Color(0xFF22C55E))
    }
    if (!seatbeltOn) {
        drawCircle(Color(0xFFEF4444), 4.5f, Offset(midGaugeX, binnacleTop + binnacleH * 0.24f))
    }
    if (handbrakeOn) {
        drawPovText("(P)", midGaugeX, binnacleTop + binnacleH * 0.84f, 13f, android.graphics.Color.RED)
    }

    // Analog RPM Dial
    drawCircle(Color(0xFF1E293B), dialR, rpmDialC)
    drawCircle(Color(0xFF64748B), dialR, rpmDialC, style = Stroke(2.5f))
    val rpmRatio = if (gear == "N") 0.12f else (0.15f + (speedKmh % 45f) / 60f).coerceIn(0.12f, 0.88f)
    val rpmAngle = Math.toRadians(140.0 + rpmRatio * 240.0)
    drawLine(
        Color(0xFFEF4444),
        rpmDialC,
        Offset(rpmDialC.x + (dialR * 0.82f * cos(rpmAngle)).toFloat(), rpmDialC.y + (dialR * 0.82f * sin(rpmAngle)).toFloat()),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )

    // Right Center Infotainment GPS Navigation Screen + AC Vents (matching POV reference!)
    val gpsLeft = w * 0.63f
    val gpsTop = dashTopY + 14f
    val gpsW = w * 0.31f
    val gpsH = (h - dashTopY) * 0.44f
    drawRoundRect(Color(0xFF111827), Offset(gpsLeft - 5f, gpsTop - 4f), Size(gpsW + 10f, gpsH + 8f), CornerRadius(12f, 12f))
    drawRoundRect(Color(0xFFE2E8F0), Offset(gpsLeft, gpsTop), Size(gpsW, gpsH), CornerRadius(8f, 8f))
    // GPS Map green blocks, yellow avenue & blue route arrow
    drawRect(Color(0xFFBBF7D0), Offset(gpsLeft + 4f, gpsTop + 4f), Size(gpsW * 0.35f, gpsH * 0.45f))
    drawLine(Color(0xFFFACC15), Offset(gpsLeft + gpsW * 0.28f, gpsTop + gpsH), Offset(gpsLeft + gpsW * 0.38f, gpsTop), strokeWidth = 6f)
    val navRoute = Path().apply {
        moveTo(gpsLeft + gpsW * 0.52f, gpsTop + gpsH - 3f)
        lineTo(gpsLeft + gpsW * 0.52f, gpsTop + gpsH * 0.48f)
        lineTo(gpsLeft + gpsW * 0.82f, gpsTop + gpsH * 0.48f)
    }
    drawPath(navRoute, Color(0xFF2563EB), style = Stroke(width = 6f, cap = StrokeCap.Round))

    // AC Vents + Red Hazard Button below GPS
    val ventY = gpsTop + gpsH + 10f
    drawRoundRect(Color(0xFF1E293B), Offset(gpsLeft, ventY), Size(gpsW, 20f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFDC2626), Offset(gpsLeft + gpsW * 0.43f, ventY + 3f), Size(gpsW * 0.14f, 14f), CornerRadius(3f, 3f))

    // Rotating 3-Spoke Contoured Steering Wheel with Horn Hub Emblem
    val wheelCenter = Offset(w * 0.37f, h - 10f)
    val wheelR = (h - dashTopY) * 0.72f
    rotate(wheelAngleDeg, wheelCenter) {
        drawCircle(Color(0xFF1E293B), radius = wheelR, center = wheelCenter, style = Stroke(width = 20f))
        drawCircle(Color(0xFF475569), radius = wheelR, center = wheelCenter, style = Stroke(width = 4f))
        // Left, Right, and Bottom silver-trimmed spokes
        drawLine(Color(0xFF94A3B8), Offset(wheelCenter.x - wheelR * 0.92f, wheelCenter.y), Offset(wheelCenter.x - wheelR * 0.25f, wheelCenter.y), strokeWidth = 16f)
        drawLine(Color(0xFF94A3B8), Offset(wheelCenter.x + wheelR * 0.25f, wheelCenter.y), Offset(wheelCenter.x + wheelR * 0.92f, wheelCenter.y), strokeWidth = 16f)
        drawLine(Color(0xFF94A3B8), Offset(wheelCenter.x, wheelCenter.y + wheelR * 0.25f), Offset(wheelCenter.x, wheelCenter.y + wheelR * 0.92f), strokeWidth = 16f)
        // Center Airbag Horn Hub
        drawCircle(Color(0xFF334155), radius = wheelR * 0.34f, center = wheelCenter)
        drawCircle(Color(0xFF94A3B8), radius = wheelR * 0.20f, center = wheelCenter, style = Stroke(2.5f))
        // Mini horn trumpet vector inside hub
        drawLine(Color(0xFFCBD5E1), Offset(wheelCenter.x - 10f, wheelCenter.y), Offset(wheelCenter.x + 6f, wheelCenter.y), strokeWidth = 3f)
        val hubBell = Path().apply {
            moveTo(wheelCenter.x + 4f, wheelCenter.y - 3f)
            lineTo(wheelCenter.x + 12f, wheelCenter.y - 7f)
            lineTo(wheelCenter.x + 12f, wheelCenter.y + 7f)
            lineTo(wheelCenter.x + 4f, wheelCenter.y + 3f)
            close()
        }
        drawPath(hubBell, Color(0xFFCBD5E1))
    }
}

private fun DrawScope.drawTriangleArrow(center: Offset, left: Boolean, color: Color) {
    val dir = if (left) -1f else 1f
    val p = Path().apply {
        moveTo(center.x + dir * 7f, center.y)
        lineTo(center.x - dir * 4f, center.y - 6f)
        lineTo(center.x - dir * 4f, center.y + 6f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawPovText(text: String, x: Float, y: Float, sizePx: Float, colorInt: Int) {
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
