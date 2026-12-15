package com.autoquizdz.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.autoquizdz.app.data.local.SimulatorResultEntity
import com.autoquizdz.app.ui.simulator.DrivingSimulatorScreen

/**
 * Historic driving scenarios. They are kept as the question bank of the simulator's guided
 * learning lessons: lesson N of [com.autoquizdz.app.simulator.SimTrackFactory.learningLessons]
 * stops at a decision point and asks the checkpoint question of scenario N.
 */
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

/**
 * Navigation entry for the driving simulator. The interactive first-person simulator lives in
 * [com.autoquizdz.app.ui.simulator]; this wrapper keeps the route signature and tells the ad
 * manager when the simulator is active.
 */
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
    DrivingSimulatorScreen(pastResults = pastResults, onSaveRun = onSaveRun, onBack = onBack)
}
