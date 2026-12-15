package com.autoquizdz.app.simulator

import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random

/** The eight simulator modes required by the curriculum. */
enum class SimMode(val key: String, val titleAr: String, val descAr: String, val strict: Boolean) {
    FREE_DRIVE("free_drive", "القيادة الحرة", "تجول بحرية في المدينة والريف والجبل والطريق السيار مع رصد المخالفات دون إقصاء.", false),
    LEARNING("learning", "وضع التعلم الموجّه", "مدرّب افتراضي يرشدك خطوة بخطوة ويتوقف عند المواقف الحرجة لطرح سؤال قانوني.", false),
    RULES_CHALLENGE("rules_challenge", "تحدي قواعد المرور", "مسار حضري بإشارات السرعة، قف، الأضواء وممرات الراجلين: احترم كل القواعد.", true),
    PARKING("parking", "التدرب على الركن", "اركن السيارة داخل المكان المخصص على اليمين، ثم شدّ فرامل اليد وضع الناقل على P.", true),
    INTERSECTIONS("intersection", "التدرب على التقاطعات", "تقاطعات بالأولوية لليمين، قف، أترك المرور، طريق ذو أولوية وأضواء ثلاثية.", true),
    ROUNDABOUTS("roundabout", "التدرب على الدوارات", "أعطِ الأولوية للمركبات داخل الحلقة وشغّل الغمّاز الأيمن قبل الخروج.", true),
    HIGHWAY("highway", "القيادة في الطريق السيار", "الاندماج من مسلك التسارع، التزام اليمين، مسافة الأمان، والتجاوز من اليسار.", true),
    FINAL_CHALLENGE("final_challenge", "التحدي النهائي للسياقة", "مسار شامل طويل يجمع كل المهارات: أي خطأ جسيم يعني الرسوب.", true),
}

data class SimConditions(
    val time: TimeOfDay = TimeOfDay.DAY,
    val weather: Weather = Weather.CLEAR,
    val scenery: SceneryType = SceneryType.URBAN,
)

/**
 * Fluent builder producing [Track]s. All lateral positions are metres from the centre line.
 */
class TrackBuilder(
    private var scenery: SceneryType,
    private var profile: RoadProfile = RoadProfile(),
    private var limit: Int = 50,
    seed: Int = 7,
) {
    private val segs = ArrayList<Segment>()
    private val features = ArrayList<Feature>()
    private val lights = ArrayList<TrafficLightController>()
    private var centerLine = CenterLine.DASHED
    private var lastY = 0f
    private var nextFeatureId = 1
    private val rnd = Random(seed)
    private val noDecor = HashSet<Int>()

    val currentZ: Float get() = segs.size * SEGMENT_LENGTH
    private val idx: Int get() = segs.size

    fun scenery(s: SceneryType) = apply { scenery = s }
    fun profile(p: RoadProfile) = apply { profile = p }
    fun limit(l: Int) = apply { limit = l }
    fun line(c: CenterLine) = apply { centerLine = c }

    /** Adds `n` segments easing into/out of `curve`, with total elevation change `dy` (metres). */
    fun road(n: Int, curve: Float = 0f, dy: Float = 0f): TrackBuilder {
        val startY = lastY
        for (i in 0 until n) {
            val t = (i + 1f) / n
            // ease curve in and out to avoid sudden lateral jolts
            val ease = when {
                n < 6 -> 1f
                i < n / 4 -> (i + 1f) / (n / 4f)
                i > n - n / 4 -> (n - i).toFloat() / (n / 4f)
                else -> 1f
            }.coerceIn(0f, 1f)
            val y = startY + dy * ((1 - cos(t * PI)) / 2).toFloat()
            segs += Segment(idx, curve * ease, y, profile, scenery, centerLine, limit)
        }
        lastY = startY + dy
        return this
    }

    fun straight(n: Int) = road(n)

    private fun signAt(segIndex: Int, code: String, left: Boolean = false) {
        if (segIndex !in segs.indices) return
        val s = segs[segIndex]
        val x = if (left) s.profile.leftEdge - 1.4f else s.profile.rightEdge + 1.4f
        s.sprites += Sprite(SpriteKind.SIGN, x, code)
    }

    /** Places a sign `metresAhead` metres in front of the current builder position (on the right). */
    fun sign(code: String, metresAhead: Float = 0f, left: Boolean = false): TrackBuilder {
        // make sure the segment exists
        val target = idx + (metresAhead / SEGMENT_LENGTH).toInt()
        while (segs.size <= target) road(1)
        signAt(target, code, left)
        return this
    }

    fun speedLimit(newLimit: Int, code: String): TrackBuilder {
        sign(code)
        limit = newLimit
        return this
    }

    private fun clearDecor(from: Int, to: Int) { for (i in from..to) noDecor += i }

    fun stopJunction(cross: Int = 1, coach: String = "", indicator: Int = 0): TrackBuilder {
        sign("PR_STOP_150M")
        road(22)
        sign("PR_STOP")
        val lineIdx = idx
        road(1); segs[lineIdx].stopLine = true
        val f = Feature(nextFeatureId++, FeatureType.STOP_SIGN, lineIdx * SEGMENT_LENGTH + SEGMENT_LENGTH, crossTraffic = cross,
            coachAr = coach.ifBlank { "إشارة قف أمامك: توقف توقفاً تاماً عند الخط الأبيض ثم تحقق يميناً ويساراً." }, requiredIndicator = indicator)
        features += f
        junctionBox()
        return this
    }

    fun yieldJunction(cross: Int = -1, coach: String = "", indicator: Int = 0): TrackBuilder {
        road(8)
        sign("PR_YIELD")
        val lineIdx = idx
        road(1); segs[lineIdx].yieldLine = true
        features += Feature(nextFeatureId++, FeatureType.YIELD_SIGN, lineIdx * SEGMENT_LENGTH + SEGMENT_LENGTH, crossTraffic = cross,
            coachAr = coach.ifBlank { "أترك المرور: خفّض السرعة وتوقف إن كانت مركبة تقترب في الطريق المتقاطع." }, requiredIndicator = indicator)
        junctionBox()
        return this
    }

    fun rightPriorityJunction(cross: Int = 1, indicator: Int = 0): TrackBuilder {
        sign("PR_RIGHT_RULE")
        road(18)
        val lineIdx = idx
        road(1)
        features += Feature(nextFeatureId++, FeatureType.RIGHT_PRIORITY_JUNCTION, lineIdx * SEGMENT_LENGTH + SEGMENT_LENGTH, crossTraffic = cross,
            coachAr = "تقاطع بالأولوية لليمين: المركبة القادمة من يمينك تمر أولاً.", requiredIndicator = indicator)
        junctionBox()
        return this
    }

    fun priorityRoadJunction(cross: Int = 1): TrackBuilder {
        sign("PR_NEXT_ONLY")
        road(18)
        val lineIdx = idx
        road(1)
        features += Feature(nextFeatureId++, FeatureType.PRIORITY_ROAD_JUNCTION, lineIdx * SEGMENT_LENGTH + SEGMENT_LENGTH, crossTraffic = cross,
            coachAr = "لك الأولوية في التقاطع القادم: المركبة الجانبية ملزمة بالتوقف، لكن ابقَ يقظاً.")
        junctionBox()
        return this
    }

    fun lightJunction(redOnArrival: Boolean = true, cross: Int = 1, indicator: Int = 0): TrackBuilder {
        sign("D_TRAFFIC_LIGHT_AHEAD")
        road(20)
        val lightId = lights.size + 1
        val ctrl = TrafficLightController(lightId)
        if (redOnArrival) ctrl.setPhaseRedIn(seconds = 12f) else ctrl.t = 0f
        lights += ctrl
        val lineIdx = idx
        road(1); segs[lineIdx].stopLine = true; segs[lineIdx].crosswalk = true
        segs[lineIdx].sprites += Sprite(SpriteKind.TRAFFIC_LIGHT, profile.rightEdge + 1.2f, lightId = lightId)
        segs[lineIdx].sprites += Sprite(SpriteKind.TRAFFIC_LIGHT, profile.leftEdge - 1.2f, variant = 1, lightId = lightId)
        features += Feature(nextFeatureId++, FeatureType.TRAFFIC_LIGHT, lineIdx * SEGMENT_LENGTH, crossTraffic = cross, lightId = lightId,
            coachAr = "إشارة ضوئية: الأحمر = توقف إلزامي قبل الخط، الأصفر = توقف إن أمكن بأمان.", requiredIndicator = indicator)
        junctionBox()
        return this
    }

    private fun junctionBox() {
        val from = idx
        road(3)
        for (i in from until idx) segs[i].junction = true
        clearDecor(from - 1, idx)
    }

    fun crosswalk(): TrackBuilder {
        sign("D_PEDESTRIAN")
        road(14)
        sign("G_PED_CROSSING")
        val cwIdx = idx
        road(1); segs[cwIdx].crosswalk = true
        features += Feature(nextFeatureId++, FeatureType.CROSSWALK, cwIdx * SEGMENT_LENGTH,
            coachAr = "ممر راجلين: إذا شرع راجل في العبور، توقف قبل الممر واتركه يعبر بأمان.")
        clearDecor(cwIdx - 1, cwIdx + 1)
        return this
    }

    fun roundabout(cross: Boolean = true, exitIndicator: Boolean = true): TrackBuilder {
        sign("M_ROUNDABOUT")
        road(10)
        sign("PR_YIELD")
        val lineIdx = idx
        road(1); segs[lineIdx].yieldLine = true
        features += Feature(nextFeatureId++, FeatureType.ROUNDABOUT_ENTRY, lineIdx * SEGMENT_LENGTH + SEGMENT_LENGTH,
            crossTraffic = if (cross) -1 else 0,
            coachAr = "مدخل الدوار: الأولوية للمركبات داخل الحلقة القادمة من يسارك. ادخل نحو اليمين.")
        val islandStart = idx
        val savedLine = centerLine
        centerLine = CenterLine.NONE
        road(6, curve = 5f)           // swing right into the ring
        road(16, curve = -4.2f)       // follow the ring anticlockwise around the island
        val exitIdx = idx
        road(6, curve = 5f)           // exit to the right
        centerLine = savedLine
        for (i in islandStart until exitIdx) {
            if ((i - islandStart) % 3 == 0) segs[i].sprites += Sprite(SpriteKind.ROUNDABOUT_ISLAND, profile.leftEdge - 7f, variant = i - islandStart)
        }
        if (islandStart - 4 >= 0) segs[islandStart - 4].sprites += Sprite(SpriteKind.ROUNDABOUT_ISLAND, -2f, variant = 99)
        clearDecor(islandStart - 2, exitIdx + 6)
        features += Feature(nextFeatureId++, FeatureType.ROUNDABOUT_EXIT, exitIdx * SEGMENT_LENGTH,
            coachAr = "استعد للخروج: شغّل الغمّاز الأيمن قبل مخرج الدوار.", requiredIndicator = if (exitIndicator) 1 else 0)
        return this
    }

    fun parkingBay(): TrackBuilder {
        sign("G_PARKING")
        road(8)
        val start = idx
        road(4)
        for (i in start until idx) segs[i].parkingBay = true
        features += Feature(nextFeatureId++, FeatureType.PARKING_BAY, start * SEGMENT_LENGTH, length = 4 * SEGMENT_LENGTH,
            coachAr = "المكان الشاغر أمامك على اليمين: شغّل الغمّاز الأيمن، تمهّل، توقف داخل الإطار الأزرق.", requiredIndicator = 1)
        // parked cars before and after the bay
        segs[start - 1].sprites += Sprite(SpriteKind.PARKED_CAR, profile.rightEdge + 1.25f, variant = 1)
        segs[start - 2].sprites += Sprite(SpriteKind.PARKED_CAR, profile.rightEdge + 1.25f, variant = 3)
        road(1); segs[idx - 1].sprites += Sprite(SpriteKind.PARKED_CAR, profile.rightEdge + 1.25f, variant = 2)
        road(1); segs[idx - 1].sprites += Sprite(SpriteKind.PARKED_CAR, profile.rightEdge + 1.25f, variant = 4)
        clearDecor(start - 3, idx)
        return this
    }

    fun roadworks(): TrackBuilder {
        sign("RW_MEN_AT_WORK")
        road(6)
        sign("TMP_SPEED_40")
        val saved = limit
        limit = 40
        road(6)
        val start = idx
        road(16)
        for (i in start until idx) {
            val s = segs[i]
            if (i % 2 == 0) s.sprites += Sprite(SpriteKind.CONE, s.profile.rightEdge - 0.6f)
            if (i % 5 == 0) s.sprites += Sprite(SpriteKind.WORKER, s.profile.rightEdge + 1.6f)
            if (i % 7 == 3) s.sprites += Sprite(SpriteKind.BARRIER, s.profile.rightEdge + 0.3f)
        }
        features += Feature(nextFeatureId++, FeatureType.ROADWORKS, start * SEGMENT_LENGTH, length = 16 * SEGMENT_LENGTH,
            coachAr = "منطقة أشغال: التشوير الأصفر المؤقت له الأسبقية، لا تتجاوز 40 كم/سا.")
        clearDecor(start, idx)
        road(2)
        sign("RW_END")
        limit = saved
        return this
    }

    fun emergencyVehicle(): TrackBuilder {
        features += Feature(nextFeatureId++, FeatureType.EMERGENCY_VEHICLE, currentZ,
            coachAr = "سيارة إسعاف خلفك بمنبهات مشغلة: انحز يميناً وخفّض السرعة لفتح ممر لها.", requiredIndicator = 1)
        return this
    }

    fun policeCheckpoint(): TrackBuilder {
        sign("TMP_SPEED_40")
        road(10)
        val i = idx
        road(1)
        segs[i].sprites += Sprite(SpriteKind.POLICE_OFFICER, profile.rightEdge + 0.9f)
        segs[i].sprites += Sprite(SpriteKind.CONE, profile.rightEdge - 0.5f)
        features += Feature(nextFeatureId++, FeatureType.POLICE_STOP, i * SEGMENT_LENGTH,
            coachAr = "حاجز مراقبة لعون المرور: أوامره تعلو كل الإشارات. خفّض السرعة ومرّ بحذر.")
        clearDecor(i - 1, i + 1)
        return this
    }

    fun overtakeZone(n: Int): TrackBuilder {
        val start = currentZ
        line(CenterLine.DASHED)
        road(n)
        features += Feature(nextFeatureId++, FeatureType.OVERTAKE_ZONE, start, length = n * SEGMENT_LENGTH,
            coachAr = "مقطع تجاوز مسموح (خط متقطع): راقب المرآة، شغّل الغمّاز الأيسر، تجاوز ثم عد لليمين بغمّاز اليمين.")
        return this
    }

    fun question(index: Int, coach: String = ""): TrackBuilder {
        features += Feature(nextFeatureId++, FeatureType.CHECKPOINT_QUESTION, currentZ, questionIndex = index, coachAr = coach)
        return this
    }

    fun highwayMerge(): TrackBuilder {
        features += Feature(nextFeatureId++, FeatureType.HIGHWAY_MERGE, currentZ, length = 30 * SEGMENT_LENGTH,
            coachAr = "مسلك التسارع: سرّع لتبلغ سرعة الحركة، شغّل الغمّاز الأيسر واندمج دون عرقلة القادمين.", requiredIndicator = -1)
        return this
    }

    fun build(title: String, looped: Boolean = false): Track {
        if (!looped) {
            road(10)
            features += Feature(nextFeatureId++, FeatureType.FINISH, currentZ - 20f)
            road(20)
        }
        decorate()
        return Track(segs, features.sortedBy { it.z }, lights, looped, title)
    }

    // ---------------------------------------------------------------- scenery
    private fun decorate() {
        for (s in segs) {
            if (s.index in noDecor || s.junction) continue
            val r = s.profile.rightEdge
            val l = s.profile.leftEdge
            val i = s.index
            when (s.scenery) {
                SceneryType.URBAN -> {
                    if (!s.parkingBay) {
                        if (i % 3 == 0) s.sprites += Sprite(SpriteKind.BUILDING, r + 11.5f, variant = rnd.nextInt(6))
                        if (i % 3 == 1) s.sprites += Sprite(SpriteKind.BUILDING, l - 11.5f, variant = rnd.nextInt(6))
                        if (i % 8 == 4) s.sprites += Sprite(SpriteKind.PALM, r + 3.2f)
                        if (i % 8 == 0) s.sprites += Sprite(SpriteKind.PALM, l - 3.2f)
                        if (i % 6 == 2) s.sprites += Sprite(SpriteKind.LAMP, r + 1.0f)
                        if (i % 6 == 5) s.sprites += Sprite(SpriteKind.LAMP, l - 1.0f, variant = 1)
                        if (i % 41 == 20) s.sprites += Sprite(SpriteKind.MOSQUE, l - 16f)
                        if (i % 23 == 11) s.sprites += Sprite(SpriteKind.SHOP, r + 9f, variant = rnd.nextInt(3))
                        if (i % 29 == 9) s.sprites += Sprite(SpriteKind.BUS_SHELTER, r + 2.6f)
                    }
                }
                SceneryType.RURAL -> {
                    if (i % 4 == 0) s.sprites += Sprite(SpriteKind.OLIVE, r + 6f + rnd.nextFloat() * 10f)
                    if (i % 4 == 2) s.sprites += Sprite(SpriteKind.OLIVE, l - 6f - rnd.nextFloat() * 10f)
                    if (i % 7 == 3) s.sprites += Sprite(SpriteKind.BUSH, r + 3f)
                    if (i % 2 == 0) s.sprites += Sprite(SpriteKind.FENCE, r + 4.5f)
                    if (i % 37 == 17) s.sprites += Sprite(SpriteKind.BILLBOARD, r + 9f)
                    if (i % 19 == 8) s.sprites += Sprite(SpriteKind.BUILDING, l - 22f, variant = 6)
                }
                SceneryType.MOUNTAIN -> {
                    if (i % 3 == 0) s.sprites += Sprite(SpriteKind.PINE, r + 5f + rnd.nextFloat() * 8f)
                    if (i % 3 == 1) s.sprites += Sprite(SpriteKind.PINE, l - 5f - rnd.nextFloat() * 8f)
                    if (i % 5 == 2) s.sprites += Sprite(SpriteKind.ROCK, l - 3f)
                    if (s.curve != 0f) {
                        val outer = if (s.curve > 0) l - 0.6f else r + 0.6f
                        s.sprites += Sprite(SpriteKind.GUARDRAIL, outer)
                    }
                    s.gravelShoulder = true
                }
                SceneryType.HIGHWAY -> {
                    s.sprites += Sprite(SpriteKind.GUARDRAIL, l - 0.5f, variant = 1) // median barrier
                    if (i % 2 == 0) s.sprites += Sprite(SpriteKind.GUARDRAIL, r + 3.2f)
                    if (i % 10 == 0) s.sprites += Sprite(SpriteKind.LAMP, l - 0.7f, variant = 1)
                    if (i % 5 == 1) s.sprites += Sprite(SpriteKind.BUSH, r + 8f + rnd.nextFloat() * 6f)
                    if (i % 9 == 4) s.sprites += Sprite(SpriteKind.TREE, r + 14f)
                }
            }
        }
    }
}

/** Track recipes for every mode / learning lesson. */
object SimTrackFactory {

    fun build(mode: SimMode, cond: SimConditions, lessonIndex: Int = -1): Track = when (mode) {
        SimMode.FREE_DRIVE -> freeDrive(cond.scenery)
        SimMode.LEARNING -> learningLesson(lessonIndex.coerceAtLeast(0))
        SimMode.RULES_CHALLENGE -> rulesChallenge()
        SimMode.PARKING -> parking()
        SimMode.INTERSECTIONS -> intersections()
        SimMode.ROUNDABOUTS -> roundabouts()
        SimMode.HIGHWAY -> highway()
        SimMode.FINAL_CHALLENGE -> finalChallenge()
    }

    private fun freeDrive(scenery: SceneryType): Track = when (scenery) {
        SceneryType.URBAN -> TrackBuilder(SceneryType.URBAN, limit = 50).apply {
            sign("G_CITY_START"); straight(20)
            speedLimit(50, "P_SPEED_50"); road(25, 2f); crosswalk(); straight(15)
            lightJunction(redOnArrival = false); road(30, -2.5f); rightPriorityJunction(cross = 0)
            road(20, 1.5f); roundabout(cross = false); straight(25); stopJunction(cross = 0); road(30, -1.5f)
        }.build("قيادة حرة — مدينة جزائرية", looped = true)
        SceneryType.RURAL -> TrackBuilder(SceneryType.RURAL, limit = 80).apply {
            sign("P_SPEED_80"); straight(30); road(40, 2.5f, 8f); overtakeZone(40)
            line(CenterLine.SOLID); sign("P_NO_OVERTAKE"); road(35, -3f, -6f); line(CenterLine.DASHED); sign("E_NO_OVERTAKE")
            straight(30); road(40, 1.8f, 4f); crosswalk(); road(40, -2f, -6f)
        }.build("قيادة حرة — طريق ريفي", looped = true)
        SceneryType.MOUNTAIN -> TrackBuilder(SceneryType.MOUNTAIN, limit = 60).apply {
            line(CenterLine.SOLID); sign("D_DOUBLE_CURVE_R"); straight(10); road(30, 4.5f, 18f); road(30, -5f, 22f)
            sign("D_STEEP_DOWN"); road(26, 3.5f, -20f); road(30, -4f, -12f); sign("D_NARROW_BOTH"); road(25, 2f, -8f); straight(20)
        }.build("قيادة حرة — طريق جبلي", looped = true)
        SceneryType.HIGHWAY -> TrackBuilder(SceneryType.HIGHWAY, RoadProfile(twoWay = false, lanesPerDirection = 2), limit = 120).apply {
            sign("G_HIGHWAY_START"); straight(30); speedLimit(120, "P_SPEED_120"); road(60, 1.2f, 10f)
            straight(40); road(60, -1.5f, -10f); straight(40)
        }.build("قيادة حرة — الطريق السيار", looped = true)
    }

    /** One short lesson per historic scenario, each focusing on a single rule. */
    val learningLessons: List<Pair<String, SceneryType>> = listOf(
        "السير في طريق وطني خارج المدينة" to SceneryType.RURAL,
        "الاقتراب من إشارة قف" to SceneryType.URBAN,
        "الإشارة الضوئية الحمراء" to SceneryType.URBAN,
        "الدخول إلى الدوار والخروج منه" to SceneryType.URBAN,
        "تقاطع بالأولوية لليمين" to SceneryType.URBAN,
        "إشارة أترك المرور" to SceneryType.URBAN,
        "ممر الراجلين" to SceneryType.URBAN,
        "التجاوز في مقطع مسموح" to SceneryType.RURAL,
        "الطريق السيار" to SceneryType.HIGHWAY,
        "التوقف والركن الآمن" to SceneryType.URBAN,
        "القيادة تحت المطر" to SceneryType.RURAL,
        "القيادة ليلاً والتلاقي" to SceneryType.RURAL,
        "القيادة في الضباب" to SceneryType.RURAL,
        "مركبة إسعاف استعجالية" to SceneryType.URBAN,
        "منطقة أشغال مؤقتة" to SceneryType.RURAL,
    )

    /** Recommended conditions for each lesson (night / rain / fog lessons). */
    fun lessonConditions(index: Int): SimConditions = when (index) {
        10 -> SimConditions(TimeOfDay.DAY, Weather.RAIN, SceneryType.RURAL)
        11 -> SimConditions(TimeOfDay.NIGHT, Weather.CLEAR, SceneryType.RURAL)
        12 -> SimConditions(TimeOfDay.DAY, Weather.FOG, SceneryType.RURAL)
        else -> SimConditions(scenery = learningLessons[index.coerceIn(0, learningLessons.lastIndex)].second)
    }

    fun learningLesson(index: Int): Track {
        val (title, scenery) = learningLessons[index.coerceIn(0, learningLessons.lastIndex)]
        val urbanLimit = 50
        return when (index) {
            0 -> TrackBuilder(SceneryType.RURAL, limit = 80).apply {
                sign("G_CITY_END"); straight(15); speedLimit(80, "P_SPEED_80"); road(40, 2f, 5f); question(0); road(30, -2f)
            }
            1 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(14); question(1); straight(4); stopJunction(cross = 1); straight(20) }
            2 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(10); question(2); straight(4); lightJunction(redOnArrival = true); straight(20) }
            3 -> TrackBuilder(SceneryType.URBAN, limit = 40).apply { straight(10); sign("P_SPEED_30"); question(3); straight(4); roundabout(cross = true); straight(20) }
            4 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(10); question(4); straight(4); rightPriorityJunction(cross = 1); straight(20) }
            5 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(10); question(5); straight(4); yieldJunction(cross = -1); straight(20) }
            6 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(10); speedLimit(30, "P_SPEED_30"); question(6); straight(4); crosswalk(); straight(20) }
            7 -> TrackBuilder(SceneryType.RURAL, limit = 90).apply { straight(12); question(7); straight(4); overtakeZone(70); line(CenterLine.SOLID); sign("P_NO_OVERTAKE"); road(30, 2f) }
            8 -> TrackBuilder(SceneryType.HIGHWAY, RoadProfile(false, 2), limit = 120).apply { sign("G_HIGHWAY_START"); highwayMerge(); straight(60); question(8); road(40, 1.2f) }
            9 -> TrackBuilder(SceneryType.URBAN, limit = 30).apply { straight(8); question(9); straight(4); parkingBay(); straight(8) }
            10 -> TrackBuilder(SceneryType.RURAL, limit = 80).apply { sign("D_SLIPPERY"); straight(20); road(40, 2.5f); question(10); road(30, -2f) }
            11 -> TrackBuilder(SceneryType.RURAL, limit = 80).apply { straight(20); road(40, -2f); question(11); road(30, 2f) }
            12 -> TrackBuilder(SceneryType.RURAL, limit = 50).apply { sign("P_SPEED_50"); straight(30); road(30, 1.5f); question(12); straight(20) }
            13 -> TrackBuilder(SceneryType.URBAN, limit = urbanLimit).apply { straight(20); emergencyVehicle(); straight(50); question(13); straight(15) }
            else -> TrackBuilder(SceneryType.RURAL, limit = 80).apply { straight(8); question(14); straight(4); roadworks(); straight(20) }
        }.build(title)
    }

    private fun rulesChallenge(): Track = TrackBuilder(SceneryType.URBAN, limit = 50).apply {
        sign("G_CITY_START"); straight(15)
        speedLimit(50, "P_SPEED_50"); road(25, 1.5f)
        crosswalk(); straight(12)
        stopJunction(cross = 1)
        road(20, -2f)
        speedLimit(30, "P_SPEED_30"); straight(10); crosswalk(); straight(10)
        speedLimit(50, "P_SPEED_50")
        lightJunction(redOnArrival = true)
        line(CenterLine.SOLID); sign("P_NO_OVERTAKE"); road(25, 2f); line(CenterLine.DASHED)
        yieldJunction(cross = -1)
        straight(15); policeCheckpoint(); straight(15)
    }.build("تحدي قواعد المرور")

    private fun parking(): Track = TrackBuilder(SceneryType.URBAN, limit = 30).apply {
        straight(12); speedLimit(30, "P_SPEED_30"); straight(10); parkingBay(); straight(12)
    }.build("التدرب على الركن")

    private fun intersections(): Track = TrackBuilder(SceneryType.URBAN, limit = 50).apply {
        straight(15)
        rightPriorityJunction(cross = 1); straight(10)
        priorityRoadJunction(cross = 1); straight(10)
        stopJunction(cross = -1); road(14, -1f)
        yieldJunction(cross = 1); straight(10)
        lightJunction(redOnArrival = true, indicator = 1); road(12, 4f); straight(10)
    }.build("التدرب على التقاطعات")

    private fun roundabouts(): Track = TrackBuilder(SceneryType.URBAN, limit = 40).apply {
        straight(15); roundabout(cross = true); straight(25); roundabout(cross = true); straight(20); roundabout(cross = false); straight(10)
    }.build("التدرب على الدوارات")

    private fun highway(): Track = TrackBuilder(SceneryType.HIGHWAY, RoadProfile(false, 2), limit = 120).apply {
        sign("G_HIGHWAY_START"); highwayMerge(); straight(40)
        speedLimit(120, "P_SPEED_120"); road(50, 1.2f, 8f); straight(40)
        sign("D_SLIPPERY"); road(40, -1.4f, -6f); straight(40); sign("G_HIGHWAY_END"); straight(10)
    }.build("القيادة في الطريق السيار")

    private fun finalChallenge(): Track = TrackBuilder(SceneryType.URBAN, limit = 50).apply {
        sign("G_CITY_START"); straight(12); speedLimit(50, "P_SPEED_50"); crosswalk(); straight(10)
        stopJunction(cross = 1); road(15, 1.5f); lightJunction(redOnArrival = true); straight(10)
        roundabout(cross = true); straight(10); rightPriorityJunction(cross = 1); straight(10)
        sign("G_CITY_END"); scenery(SceneryType.RURAL); speedLimit(80, "P_SPEED_80"); road(30, 2f, 6f)
        overtakeZone(40); line(CenterLine.SOLID); sign("P_NO_OVERTAKE"); road(30, -2.5f, -4f); line(CenterLine.DASHED)
        roadworks(); scenery(SceneryType.MOUNTAIN); sign("D_CURVE_R"); line(CenterLine.SOLID); road(30, 4f, 12f); road(25, -3.5f, -10f)
        line(CenterLine.DASHED); scenery(SceneryType.URBAN); sign("G_CITY_START"); speedLimit(50, "P_SPEED_50"); emergencyVehicle(); straight(40)
        yieldJunction(cross = -1); straight(10); parkingBay(); straight(10)
    }.build("التحدي النهائي للسياقة")
}
