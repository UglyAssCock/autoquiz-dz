package com.autoquizdz.app.ui.situations

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.autoquizdz.app.ui.graphics.TopVehicleKind
import com.autoquizdz.app.ui.situations.Lanes.E_RIGHT
import com.autoquizdz.app.ui.situations.Lanes.N_UP
import com.autoquizdz.app.ui.situations.Lanes.RB_C
import com.autoquizdz.app.ui.situations.Lanes.RB_LANE
import com.autoquizdz.app.ui.situations.Lanes.S_DOWN
import com.autoquizdz.app.ui.situations.Lanes.W_LEFT

/** Vehicle colours used consistently in every diagram (the learner's car is always blue). */
object SceneColors {
    val Player = Color(0xFF1E63D6)
    val Red = Color(0xFFD32F2F)
    val White = Color(0xFFF2F2F2)
    val Yellow = Color(0xFFF4B400)
    val Green = Color(0xFF2E9E4F)
    val Grey = Color(0xFF8D99A6)
    val Orange = Color(0xFFEF6C00)
}

/**
 * Builds the interactive top-down scene for each `diagramType` stored in the road-situations
 * database. Unknown types fall back to a neutral equal-priority junction.
 */
object SituationCatalog {

    private const val TEE_Y = 30f        // centre of the main road in TEE layouts
    private const val TEE_E = 33.5f      // east-bound lane on that road
    private const val TEE_W = 26.5f      // west-bound lane on that road

    private fun v(
        id: String, label: String, color: Color, p: ScenePath, waitAt: Offset?, order: Int, intent: String,
        kind: TopVehicleKind = TopVehicleKind.CAR, player: Boolean = false, indicator: Int = 0, endAt: Offset? = null,
        siren: Boolean = false, kerb: Boolean = false,
    ) = SceneVehicle(
        id, label, color, p, waitAt?.let { p.fractionNear(it) } ?: 0f, order, intent, kind, player, indicator,
        endAt?.let { p.fractionNear(it) } ?: 1f, siren, kerb,
    )

    private fun me(p: ScenePath, waitAt: Offset?, order: Int, intent: String, indicator: Int = 0, endAt: Offset? = null, kerb: Boolean = false) =
        v("me", "أنت", SceneColors.Player, p, waitAt, order, intent, player = true, indicator = indicator, endAt = endAt, kerb = kerb)

    fun sceneFor(diagramType: String): SituationScene = when (diagramType) {
        "CROSS_RIGHT_PRIORITY_2" -> SituationScene(
            SceneLayout.CROSS, "تقاطعات متكافئة",
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 55f), 1, "تسير مستقيماً"),
                v("red", "A", SceneColors.Red, Lanes.eastStraight(), Offset(67f, W_LEFT), 0, "تسير مستقيماً قادمة من يمينك"),
            ),
            priorityOrder = listOf(setOf("red"), setOf("me")),
            stepsAr = listOf(
                "السيارة الحمراء تمر أولاً: هي على يمينك والملتقى خالٍ من الإشارات.",
                "بعد خلو الملتقى تواصل سيارتك سيرها.",
            ),
        )

        "CROSS_3_CARS" -> SituationScene(
            SceneLayout.CROSS, "تقاطعات متعددة المركبات",
            vehicles = listOf(
                v("yellow", "A", SceneColors.Yellow, Lanes.eastStraight(), Offset(67f, W_LEFT), 0, "يمينها خالٍ"),
                me(Lanes.southStraight(), Offset(N_UP, 55f), 1, "الصفراء على يمينك"),
                v("green", "B", SceneColors.Green, Lanes.westStraight(), Offset(33f, E_RIGHT), 2, "سيارتك الزرقاء على يمينها"),
            ),
            priorityOrder = listOf(setOf("yellow"), setOf("me"), setOf("green")),
            stepsAr = listOf(
                "الصفراء أولاً: لا توجد أي مركبة على يمينها.",
                "بعد مرورها يصبح يمينك خالياً فتمر سيارتك الزرقاء.",
                "تمر الخضراء أخيراً.",
            ),
        )

        "ROUNDABOUT_YIELD" -> SituationScene(
            SceneLayout.ROUNDABOUT, "الدوارات",
            vehicles = listOf(
                v("white", "A", SceneColors.White, roundaboutPath(165f, 12f, exitEast = true), null, 0, "داخل الحلقة قادمة من يسارك"),
                me(roundaboutFromSouth(toAngle = -68f, exit = 'N'), Offset(N_UP, 62f), 1, "تنتظر عند مدخل الدوار"),
            ),
            signs = roundaboutApproachSigns(),
            marks = mapOf('S' to ApproachMark.YIELD_LINE),
            priorityOrder = listOf(setOf("white"), setOf("me")),
            stepsAr = listOf(
                "إشارة «أترك المرور» عند المدخل: السيارة البيضاء داخل الحلقة تمر أولاً.",
                "تدخل بعد خلو الحلقة نحو اليمين وتدور بعكس اتجاه عقارب الساعة.",
            ),
        )

        "STOP_INTERSECTION" -> SituationScene(
            SceneLayout.TEE, "علامات قف",
            vehicles = listOf(
                v("white", "A", SceneColors.White, path(-10f, TEE_E) { line(110f, TEE_E) }, Offset(22f, TEE_E), 0, "على الطريق الرئيسي"),
                me(path(N_UP, 82f) { line(N_UP, 42f); quad(N_UP, TEE_E, 63f, TEE_E); line(110f, TEE_E) }, Offset(N_UP, 47f), 1, "توقف تام عند الخط ثم انعطاف يميناً", indicator = 1),
            ),
            signs = listOf(SceneSign("PR_STOP", Offset(63f, 49f))),
            marks = mapOf('S' to ApproachMark.STOP_LINE),
            priorityOrder = listOf(setOf("white"), setOf("me")),
            stepsAr = listOf(
                "تتوقف توقفاً تاماً عند الخط الأبيض وتترك المرور للسيارة البيضاء.",
                "بعد التأكد من خلو الطريق من الجهتين تنطلق.",
            ),
        )

        "PEDESTRIAN_CROSSING" -> SituationScene(
            SceneLayout.STRAIGHT, "ممرات الراجلين",
            vehicles = listOf(me(path(N_UP, 82f) { line(N_UP, -10f) }, Offset(N_UP, 50f), 1, "تتوقف قبل الممر")),
            pedestrians = listOf(ScenePedestrian(path(63f, 33f) { line(36f, 33f) }, 0f, 0)),
            signs = listOf(SceneSign("G_PED_CROSSING", Offset(64f, 46f))),
            marks = mapOf('S' to ApproachMark.CROSSWALK),
            stepsAr = listOf("الراجل شرع في العبور: تتوقف تماماً قبل الممر حتى يكمل عبوره.", "بعد وصوله إلى الرصيف تواصل السير."),
        )

        "MOUNTAIN_MEETING" -> SituationScene(
            SceneLayout.MOUNTAIN, "الأولوية في المنحدرات",
            vehicles = listOf(
                v("down", "B", SceneColors.Red, path(47.5f, -10f) { line(47.5f, 18f); quad(47.5f, 24f, 40f, 27f); line(40f, 31f) }, Offset(47.5f, 10f), 0, "نازلة: تتوقف في المتسع وتفسح المجال"),
                me(path(52.5f, 82f) { line(52.5f, -10f) }, Offset(52.5f, 58f), 1, "صاعدة"),
            ),
            signs = listOf(SceneSign("D_STEEP_UP", Offset(63f, 62f))),
            priorityOrder = listOf(setOf("me"), setOf("down")),
            stepsAr = listOf(
                "المركبة النازلة تتوقف في المتسّع على يمينها وتفسح المجال.",
                "المركبة الصاعدة تواصل صعودها دون أن تضطر إلى التوقف في المنحدر.",
            ),
        )

        "OVERTAKE_MIXED_LINE" -> SituationScene(
            SceneLayout.STRAIGHT_RURAL, "التجاوز",
            centreLine = CentreLine.MIXED_DASHED_RIGHT,
            vehicles = listOf(
                v("truck", "A", SceneColors.Grey, path(N_UP, 40f) { line(N_UP, 26f) }, null, 0, "شاحنة بطيئة", kind = TopVehicleKind.TRUCK),
                me(path(N_UP, 66f) { line(N_UP, 56f); quad(N_UP, 50f, S_DOWN, 46f); line(S_DOWN, 22f); quad(S_DOWN, 16f, N_UP, 12f); line(N_UP, -10f) }, null, 0, "تتجاوز: الخط المتقطع من جهتك", indicator = -1),
            ),
            stepsAr = listOf("بعد التأكد من خلو الاتجاه المقابل والمرآة، تشغّل الغمّاز الأيسر وتتجاوز ثم تعود إلى يمينك."),
        )

        "TRAFFIC_LIGHT_YELLOW" -> SituationScene(
            SceneLayout.CROSS, "التقاطعات بإشارات ضوئية",
            vehicles = listOf(me(Lanes.southStraight(), Offset(N_UP, 66f), 0, "تتوقف قبل الخط", endAt = Offset(N_UP, 52f))),
            lights = listOf(SceneLight(Offset(62f, 50f), LightState.YELLOW), SceneLight(Offset(38f, 22f), LightState.YELLOW)),
            marks = mapOf('S' to ApproachMark.LIGHT_LINE, 'N' to ApproachMark.LIGHT_LINE),
            stepsAr = listOf("الضوء أصفر ثابت والمسافة كافية: تتوقف بهدوء قبل خط التوقف."),
        )

        "HIGHWAY_MERGE" -> SituationScene(
            SceneLayout.HIGHWAY_MERGE, "دخول الطريق الرئيسي",
            vehicles = listOf(
                v("car", "A", SceneColors.White, path(46.5f, 82f) { line(46.5f, -10f) }, Offset(46.5f, 60f), 0, "على المسلك الأيمن للطريق السيار"),
                me(path(54f, 82f) { line(54f, 34f); quad(54f, 26f, 46.5f, 20f); line(46.5f, -10f) }, Offset(54f, 52f), 1, "تندمج من مسلك التسارع", indicator = -1),
            ),
            signs = listOf(SceneSign("PR_YIELD", Offset(64f, 30f))),
            priorityOrder = listOf(setOf("car"), setOf("me")),
            stepsAr = listOf("المركبة على الطريق السيار تمر أولاً بينما تكيّف سرعتك في مسلك التسارع.", "تندمج بعد إيجاد فجوة آمنة مع الغمّاز الأيسر."),
        )

        "LEFT_TURN_ONCOMING" -> SituationScene(
            SceneLayout.CROSS, "التقاطعات بإشارات ضوئية",
            vehicles = listOf(
                v("opp", "A", SceneColors.White, Lanes.northStraight(), Offset(S_DOWN, 18f), 0, "مقابلة تسير مستقيماً"),
                me(Lanes.southLeft(), Offset(N_UP, 50f), 1, "تنعطف يساراً", indicator = -1),
            ),
            lights = listOf(SceneLight(Offset(62f, 50f), LightState.GREEN), SceneLight(Offset(38f, 22f), LightState.GREEN)),
            marks = mapOf('S' to ApproachMark.LIGHT_LINE, 'N' to ApproachMark.LIGHT_LINE),
            priorityOrder = listOf(setOf("opp"), setOf("me")),
            stepsAr = listOf("المركبة المقابلة السائرة مستقيماً تمر أولاً.", "تكمل انعطافك يساراً بعد مرورها."),
        )

        "POLICE_VS_GREEN_LIGHT" -> SituationScene(
            SceneLayout.CROSS, "أعوان المرور",
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 64f), 0, "تتوقف رغم الضوء الأخضر", endAt = Offset(N_UP, 52f)),
                v("side", "A", SceneColors.Red, Lanes.eastStraight(), Offset(70f, W_LEFT), 0, "حركة الجانب يسمح لها العون بالمرور"),
            ),
            officer = SceneOfficer(Offset(50f, 36f), armUp = false),
            lights = listOf(SceneLight(Offset(62f, 50f), LightState.GREEN)),
            marks = mapOf('S' to ApproachMark.LIGHT_LINE),
            stepsAr = listOf("العون مواجه لك بذراعين ممدودتين: تتوقف رغم الضوء الأخضر، بينما تمر الحركة الجانبية."),
        )

        "EMERGENCY_VEHICLE" -> SituationScene(
            SceneLayout.STRAIGHT, "مركبات الاستعجال",
            vehicles = listOf(
                me(path(N_UP, 44f) { quad(N_UP, 36f, 56.5f, 30f); line(56.5f, 24f) }, null, 0, "تنحاز يميناً وتتمهل", indicator = 1),
                v("amb", "إسعاف", SceneColors.White, path(51f, 82f) { line(51f, -14f) }, Offset(51f, 61f), 1, "سيارة إسعاف في مهمة", kind = TopVehicleKind.AMBULANCE, siren = true),
            ),
            priorityOrder = listOf(setOf("amb"), setOf("me")),
            stepsAr = listOf("تشغّل الغمّاز الأيمن وتنحاز نحو اليمين لفتح الممر.", "تعبر سيارة الإسعاف بأمان ثم تعود إلى مسلكك."),
        )

        "OVERTAKE_RIGHT_EXCEPTION" -> SituationScene(
            SceneLayout.CROSS, "التجاوز",
            vehicles = listOf(
                v("left", "A", SceneColors.Red, path(51f, 50f) { line(51f, 44f); quad(51f, W_LEFT, 40f, W_LEFT); line(-10f, W_LEFT) }, null, 1, "تنتظر للانعطاف يساراً", indicator = -1),
                me(path(55.5f, 82f) { line(55.5f, 44f); quad(55.5f, 36f, N_UP, 28f); line(N_UP, -10f) }, Offset(55.5f, 66f), 0, "تتجاوزها من اليمين بحذر"),
            ),
            stepsAr = listOf("السيارة الحمراء أعلنت انعطافها يساراً وتموضعت قرب المحور: تتجاوزها من يمينها داخل القارعة.", "تنعطف الحمراء يساراً بعد خلو الاتجاه المقابل."),
        )

        "FOG_DRIVING_LIGHTS" -> SituationScene(
            SceneLayout.STRAIGHT_RURAL, "ظروف الرؤية",
            fog = true,
            vehicles = listOf(
                v("ahead", "A", SceneColors.White, path(N_UP, 18f) { line(N_UP, -10f) }, null, 0, "مركبة أمامك بالكاد تُرى"),
                me(path(N_UP, 64f) { line(N_UP, -10f) }, null, 0, "أضواء التلاقي وسرعة ≤ 50 كم/سا"),
            ),
            signs = listOf(SceneSign("P_SPEED_50", Offset(64f, 58f))),
            stepsAr = listOf("تشعل أضواء التلاقي وأضواء الضباب، وتخفض السرعة إلى 50 كم/سا أو أقل مع مضاعفة مسافة الأمان."),
        )

        "BLINKING_YELLOW_YIELD" -> SituationScene(
            SceneLayout.CROSS, "إعطاء الأولوية",
            vehicles = listOf(
                v("white", "A", SceneColors.White, Lanes.westStraight(), Offset(30f, E_RIGHT), 0, "على الطريق المتقاطع من يسارك"),
                me(Lanes.southStraight(), Offset(N_UP, 54f), 1, "تطبق «أترك المرور»"),
            ),
            lights = listOf(SceneLight(Offset(62f, 50f), LightState.YELLOW_BLINK)),
            signs = listOf(SceneSign("PR_YIELD", Offset(62f, 62f))),
            marks = mapOf('S' to ApproachMark.YIELD_LINE),
            priorityOrder = listOf(setOf("white"), setOf("me")),
            stepsAr = listOf("الضوء الأصفر الغمّاز لا يلغي إشارة «أترك المرور»: السيارة البيضاء تمر أولاً رغم أنها على يسارك.", "تعبر بعد خلو الطريق المتقاطع."),
        )

        "PARKING_DOWNHILL" -> SituationScene(
            SceneLayout.STRAIGHT, "التوقف والركن",
            slopeDown = true,
            vehicles = listOf(me(path(56.5f, 40f) { line(56.5f, 30f) }, null, -1, "مركونة والعجلات نحو الرصيف", kerb = true)),
            signs = listOf(SceneSign("D_STEEP_DOWN", Offset(64f, 60f))),
            stepsAr = listOf("فرامل اليد مشدودة، نسبة الرجوع للخلف معشّقة، والعجلات الأمامية موجهة نحو الرصيف."),
        )

        // ------------------------------------------------------------------------- new situations
        "PRIORITY_ROAD_CROSS" -> SituationScene(
            SceneLayout.CROSS, "تقاطعات غير متكافئة",
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 56f), 0, "على الطريق ذي الأولوية"),
                v("red", "A", SceneColors.Red, Lanes.eastStraight(), Offset(66f, W_LEFT), 1, "تواجه إشارة «أترك المرور»"),
            ),
            signs = listOf(SceneSign("PR_PRIORITY_ROAD", Offset(63f, 58f)), SceneSign("PR_YIELD", Offset(66f, 21f))),
            marks = mapOf('E' to ApproachMark.YIELD_LINE, 'W' to ApproachMark.YIELD_LINE),
            priorityOrder = listOf(setOf("me"), setOf("red")),
            stepsAr = listOf("أنت على الطريق ذي الأولوية (المعيّن الأصفر): تمر أولاً مع الحذر.", "السيارة الحمراء تمر بعدك لأن إشارة «أترك المرور» تلزمها بذلك."),
        )

        "T_RIGHT_PRIORITY" -> SituationScene(
            SceneLayout.TEE_SIDE, "الأولوية على اليمين",
            vehicles = listOf(
                v("yellow", "A", SceneColors.Yellow, path(110f, W_LEFT) { line(62f, W_LEFT); quad(N_UP, W_LEFT, N_UP, 24f); line(N_UP, -10f) }, Offset(68f, W_LEFT), 0, "تخرج من الطريق الفرعي على يمينك"),
                me(path(N_UP, 82f) { line(N_UP, -10f) }, Offset(N_UP, 56f), 1, "تسير مستقيماً على الطريق الأعرض"),
            ),
            priorityOrder = listOf(setOf("yellow"), setOf("me")),
            stepsAr = listOf("الملتقى غير مُشوَّر: السيارة القادمة من اليمين لها الأولوية رغم أن طريقها أضيق.", "تواصل سيرك بعد انعطافها."),
        )

        "YIELD_JUNCTION" -> SituationScene(
            SceneLayout.TEE, "إعطاء الأولوية",
            vehicles = listOf(
                v("white", "A", SceneColors.White, path(-10f, TEE_E) { line(110f, TEE_E) }, Offset(24f, TEE_E), 0, "على الطريق الرئيسي من يسارك"),
                me(path(N_UP, 82f) { line(N_UP, 42f); quad(N_UP, TEE_E, 63f, TEE_E); line(110f, TEE_E) }, Offset(N_UP, 48f), 1, "تتمهل وتفسح المجال", indicator = 1),
            ),
            signs = listOf(SceneSign("PR_YIELD", Offset(63f, 50f))),
            marks = mapOf('S' to ApproachMark.YIELD_LINE),
            priorityOrder = listOf(setOf("white"), setOf("me")),
            stepsAr = listOf("تخفض السرعة عند الخط المتقطع وتترك السيارة البيضاء تمر.", "تنعطف بعد خلو الطريق، دون أن يكون التوقف إلزامياً لو كان الطريق خالياً."),
        )

        "ROUNDABOUT_ENTRY" -> SituationScene(
            SceneLayout.ROUNDABOUT, "الدخول إلى الدوار",
            vehicles = listOf(me(roundaboutFromSouth(toAngle = -166f, exit = 'W'), Offset(N_UP, 64f), 0, "نحو المخرج الثالث (يساراً)", indicator = 0)),
            signs = roundaboutApproachSigns(),
            marks = mapOf('S' to ApproachMark.YIELD_LINE),
            stepsAr = listOf("تدخل نحو اليمين، وتدور حول الجزيرة بعكس عقارب الساعة متجاوزاً المخرجين الأول والثاني، ثم تخرج من الثالث."),
        )

        "ROUNDABOUT_EXIT" -> SituationScene(
            SceneLayout.ROUNDABOUT, "الخروج من الدوار",
            vehicles = listOf(
                me(roundaboutPath(58f, 12f, exitEast = true), null, 0, "تخرج من المخرج التالي", indicator = 1),
                v("white", "A", SceneColors.White, roundaboutPath(112f, -70f, exitEast = false), null, 0, "خلفك داخل الحلقة"),
            ),
            signs = roundaboutApproachSigns(),
            marks = mapOf('S' to ApproachMark.YIELD_LINE),
            stepsAr = listOf("تشغّل الغمّاز الأيمن بعد تجاوز المخرج السابق وتغادر الدوار نحو المخرج التالي."),
        )

        "NARROW_BRIDGE" -> SituationScene(
            SceneLayout.BRIDGE, "الطرق الضيقة",
            vehicles = listOf(
                me(path(N_UP, 82f) { line(N_UP, 54f); quad(N_UP, 50f, 50f, 46f); line(50f, 26f); quad(50f, 22f, N_UP, 18f); line(N_UP, -10f) }, Offset(N_UP, 60f), 0, "إشارتك تمنحك الأولوية"),
                v("red", "A", SceneColors.Red, path(S_DOWN, -10f) { line(S_DOWN, 18f); quad(S_DOWN, 22f, 50f, 26f); line(50f, 46f); quad(50f, 50f, S_DOWN, 54f); line(S_DOWN, 82f) }, Offset(S_DOWN, 12f), 1, "تواجه إشارة «أفسح المجال للمرور المقابل»"),
            ),
            signs = listOf(SceneSign("PR_HAVE_ONCOMING", Offset(64f, 60f)), SceneSign("PR_YIELD_ONCOMING", Offset(36f, 12f))),
            centreLine = CentreLine.NONE,
            priorityOrder = listOf(setOf("me"), setOf("red")),
            stepsAr = listOf("أنت أمام الإشارة المربعة الزرقاء: تعبر الجسر أولاً بحذر.", "السيارة المقابلة تنتظر خلو الجسر ثم تعبر."),
        )

        "OBSTACLE_MEETING" -> SituationScene(
            SceneLayout.STRAIGHT_RURAL, "التقابل",
            vehicles = listOf(
                v("truck", "عائق", SceneColors.Grey, path(N_UP, 34f) { line(N_UP, 30f) }, null, -1, "شاحنة متوقفة في مسلكك", kind = TopVehicleKind.TRUCK),
                v("red", "A", SceneColors.Red, Lanes.northStraight(), Offset(S_DOWN, 8f), 0, "مقابلة في مسلكها الحر"),
                me(path(N_UP, 82f) { line(N_UP, 50f); quad(N_UP, 44f, S_DOWN, 40f); line(S_DOWN, 22f); quad(S_DOWN, 16f, N_UP, 12f); line(N_UP, -10f) }, Offset(N_UP, 54f), 1, "العائق في مسلكك: تنتظر", indicator = -1),
            ),
            priorityOrder = listOf(setOf("red"), setOf("me")),
            stepsAr = listOf("العائق في مسلكك: تتوقف خلفه وتترك السيارة المقابلة تمر.", "بعد خلو الاتجاه المقابل تتجاوز العائق بحذر وتعود إلى يمينك."),
        )

        "ONE_WAY_LEFT_TURN" -> SituationScene(
            SceneLayout.ONE_WAY, "الطرق ذات الاتجاه الواحد",
            vehicles = listOf(
                me(path(N_UP, 82f) { line(N_UP, 64f); quad(N_UP, 56f, S_DOWN, 50f); line(S_DOWN, 24f); quad(S_DOWN, 11.5f, 36f, 11.5f); line(-10f, 11.5f) }, Offset(N_UP, 66f), 0, "تتموضع يساراً ثم تنعطف", indicator = -1),
                v("white", "A", SceneColors.White, path(N_UP, 70f) { line(N_UP, 26f); quad(N_UP, 18.5f, 64f, 18.5f); line(110f, 18.5f) }, Offset(N_UP, 40f), 0, "تنعطف يميناً من المسلك الأيمن", indicator = 1),
            ),
            signs = listOf(SceneSign("G_ONE_WAY", Offset(65f, 58f))),
            centreLine = CentreLine.NONE,
            stepsAr = listOf("بعد المرآة والغمّاز الأيسر، تنتقل إلى أقصى يسار القارعة ثم تنعطف يساراً دون قطع طريق أحد."),
        )

        "GREEN_LIGHT_BLOCKED" -> SituationScene(
            SceneLayout.CROSS, "التقاطعات بإشارات ضوئية",
            parkedQueueNorth = true,
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 53f), -1, "تنتظر قبل الخط رغم الأخضر"),
                v("q1", "", SceneColors.Grey, path(N_UP, 19f) { line(N_UP, 18f) }, null, -1, "طابور متوقف"),
                v("q2", "", SceneColors.Red, path(N_UP, 7f) { line(N_UP, 6f) }, null, -1, "طابور متوقف"),
                v("cross", "A", SceneColors.White, Lanes.westStraight(), Offset(28f, E_RIGHT), 0, "حركة الاتجاه المتقاطع"),
            ),
            lights = listOf(SceneLight(Offset(62f, 50f), LightState.GREEN)),
            marks = mapOf('S' to ApproachMark.LIGHT_LINE),
            stepsAr = listOf("لا مكان لك بعد التقاطع: تبقى قبل الخط، فتعبر حركة الاتجاه المتقاطع دون عرقلة."),
        )

        "EXIT_PRIVATE" -> SituationScene(
            SceneLayout.PRIVATE_EXIT, "دخول الطريق الرئيسي",
            vehicles = listOf(
                v("white", "A", SceneColors.White, path(-10f, TEE_E) { line(110f, TEE_E) }, Offset(26f, TEE_E), 0, "من يسارك على الطريق العمومي"),
                v("red", "B", SceneColors.Red, path(110f, TEE_W) { line(-10f, TEE_W) }, Offset(76f, TEE_W), 0, "من يمينك على الطريق العمومي"),
                me(path(50f, 82f) { line(50f, 44f); quad(50f, TEE_E, 60f, TEE_E); line(110f, TEE_E) }, Offset(50f, 50f), 1, "تخرج من ملكية خاصة", indicator = 1),
            ),
            priorityOrder = listOf(setOf("white", "red"), setOf("me")),
            stepsAr = listOf("الخارج من ملكية خاصة يترك الأولوية لجميع مستعملي الطريق: تمر السيارتان.", "تلج الطريق بعد خلوه من الجهتين."),
        )

        "HIGHWAY_EXIT" -> SituationScene(
            SceneLayout.HIGHWAY_EXIT, "الخروج من الطريق الرئيسي",
            vehicles = listOf(
                me(path(46.5f, 82f) { line(46.5f, 50f); quad(46.5f, 42f, 54f, 36f); line(54f, 20f); quad(54f, 8f, 64f, -2f); line(72f, -12f) }, Offset(46.5f, 62f), 0, "تدخل مسلك التباطؤ ثم تخفض سرعتك", indicator = 1),
                v("car", "A", SceneColors.White, path(39.5f, 82f) { line(39.5f, -10f) }, Offset(39.5f, 50f), 0, "تواصل على الطريق السيار"),
            ),
            stepsAr = listOf("تشغّل الغمّاز الأيمن مسبقاً، تنتقل إلى مسلك التباطؤ ثم تخفض سرعتك داخله لا على الطريق السيار."),
        )

        "STOP_T_TWO_CARS" -> SituationScene(
            SceneLayout.TEE, "تقاطعات متعددة المركبات",
            vehicles = listOf(
                v("red", "A", SceneColors.Red, path(-10f, TEE_E) { line(110f, TEE_E) }, Offset(22f, TEE_E), 0, "من يسارك على الطريق الرئيسي"),
                v("green", "B", SceneColors.Green, path(110f, TEE_W) { line(-10f, TEE_W) }, Offset(78f, TEE_W), 0, "من يمينك على الطريق الرئيسي"),
                me(path(N_UP, 82f) { line(N_UP, 42f); quad(N_UP, TEE_W, 42f, TEE_W); line(-10f, TEE_W) }, Offset(N_UP, 47f), 1, "متوقف عند «قف»", indicator = -1),
            ),
            signs = listOf(SceneSign("PR_STOP", Offset(63f, 49f))),
            marks = mapOf('S' to ApproachMark.STOP_LINE),
            priorityOrder = listOf(setOf("red", "green"), setOf("me")),
            stepsAr = listOf("بعد التوقف التام تترك الأولوية للسيارتين على الطريق الرئيسي من الجهتين.", "تنعطف بعد خلو الطريق."),
        )

        "POLICE_ARM_RAISED" -> SituationScene(
            SceneLayout.CROSS, "أعوان المرور",
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 53f), -1, "تتوقف قبل التقاطع"),
                v("inside", "A", SceneColors.Red, Lanes.westStraight(), Offset(40f, E_RIGHT), 0, "دخلت التقاطع قبل الإشارة"),
                v("east", "B", SceneColors.Grey, Lanes.eastStraight(), Offset(67f, W_LEFT), -1, "تتوقف هي أيضاً"),
            ),
            officer = SceneOfficer(Offset(50f, 30f), armUp = true),
            stepsAr = listOf("الذراع المرفوعة عمودياً: «انتباه، قف» للجميع، ما عدا السيارة التي دخلت التقاطع فتكمل عبورها."),
        )

        "ROADWORKS_DETOUR" -> SituationScene(
            SceneLayout.STRAIGHT_RURAL, "الأشغال وتحويل حركة المرور",
            roadworks = true,
            vehicles = listOf(
                v("red", "A", SceneColors.Red, Lanes.northStraight(), Offset(S_DOWN, 8f), 0, "قادمة من الاتجاه المقابل"),
                me(path(N_UP, 82f) { line(N_UP, 50f); quad(N_UP, 44f, S_DOWN, 40f); line(S_DOWN, 20f); quad(S_DOWN, 14f, N_UP, 10f); line(N_UP, -10f) }, Offset(N_UP, 55f), 1, "تتبع التحويل وتفسح المجال", indicator = -1),
            ),
            signs = listOf(SceneSign("RW_MEN_AT_WORK", Offset(64f, 64f)), SceneSign("PR_YIELD_ONCOMING", Offset(64f, 53f))),
            priorityOrder = listOf(setOf("red"), setOf("me")),
            stepsAr = listOf("الإشارات المؤقتة تلزمك بإفساح المجال: تمر السيارة المقابلة أولاً.", "تعبر التحويل ببطء بين المخاريط ثم تعود إلى مسلكك."),
        )

        else -> SituationScene(
            SceneLayout.CROSS, "تقاطعات",
            vehicles = listOf(
                me(Lanes.southStraight(), Offset(N_UP, 55f), 1, "تسير مستقيماً"),
                v("red", "A", SceneColors.Red, Lanes.eastStraight(), Offset(67f, W_LEFT), 0, "قادمة من اليمين"),
            ),
            priorityOrder = listOf(setOf("red"), setOf("me")),
        )
    }

    // ------------------------------------------------------------------------------ roundabout
    /** Entering from the south arm, circulating anticlockwise to [toAngle], leaving by arm [exit]. */
    private fun roundaboutFromSouth(toAngle: Float, exit: Char): ScenePath {
        val b = PathBuilder(N_UP, 82f).line(N_UP, 58f).quad(N_UP, 53f, 56f, 49.6f)
        b.arc(RB_C, RB_LANE, 66f, toAngle)
        when (exit) {
            'N' -> b.quad(N_UP, 20f, N_UP, 14f).line(N_UP, -10f)
            'W' -> b.quad(30f, W_LEFT, 28f, W_LEFT).line(-10f, W_LEFT)
            'E' -> b.quad(66f, E_RIGHT, 72f, E_RIGHT).line(110f, E_RIGHT)
        }
        return b.build()
    }

    /** A vehicle already in the ring from angle [from] to [to]; exits east or north. */
    private fun roundaboutPath(from: Float, to: Float, exitEast: Boolean): ScenePath {
        val start = Offset(RB_C.x + RB_LANE * kotlin.math.cos(Math.toRadians(from.toDouble())).toFloat(), RB_C.y + RB_LANE * kotlin.math.sin(Math.toRadians(from.toDouble())).toFloat())
        val b = PathBuilder(start.x, start.y).arc(RB_C, RB_LANE, from, to)
        if (exitEast) b.quad(68f, E_RIGHT, 74f, E_RIGHT).line(110f, E_RIGHT) else b.quad(N_UP, 18f, N_UP, 12f).line(N_UP, -10f)
        return b.build()
    }

    private fun roundaboutApproachSigns() = listOf(SceneSign("PR_YIELD", Offset(64f, 58f)), SceneSign("M_ROUNDABOUT", Offset(64f, 66.5f), 7f))
}
