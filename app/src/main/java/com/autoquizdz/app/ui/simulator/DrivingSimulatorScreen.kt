package com.autoquizdz.app.ui.simulator

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.autoquizdz.app.data.local.SimulatorResultEntity
import com.autoquizdz.app.simulator.FeatureType
import com.autoquizdz.app.simulator.Gear
import com.autoquizdz.app.simulator.SceneryType
import com.autoquizdz.app.simulator.SimConditions
import com.autoquizdz.app.simulator.SimEngine
import com.autoquizdz.app.simulator.SimEvent
import com.autoquizdz.app.simulator.SimMode
import com.autoquizdz.app.simulator.SimTrackFactory
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.design.DzCard
import com.autoquizdz.app.ui.design.DzChip
import com.autoquizdz.app.ui.design.DzColors
import com.autoquizdz.app.ui.design.EmptyState
import com.autoquizdz.app.ui.design.IconBadge
import com.autoquizdz.app.ui.design.PremiumHeader
import com.autoquizdz.app.ui.design.PrimaryAction
import com.autoquizdz.app.ui.design.SectionTitle
import com.autoquizdz.app.ui.design.StatPill
import com.autoquizdz.app.ui.graphics.RoadSign
import com.autoquizdz.app.ui.screens.SimulatorScenariosCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** A drive configuration chosen in the lobby. */
data class SimSession(val mode: SimMode, val cond: SimConditions, val lessonIndex: Int = -1) {
    val titleAr: String
        get() = if (mode == SimMode.LEARNING && lessonIndex >= 0) SimTrackFactory.learningLessons[lessonIndex].first else mode.titleAr
    /** Stable id stored with saved results: 1..15 for lessons, 100+ordinal for other modes. */
    val scenarioId: Int get() = if (mode == SimMode.LEARNING && lessonIndex >= 0) lessonIndex + 1 else 100 + mode.ordinal
}

private val SimMode.icon: ImageVector
    get() = when (this) {
        SimMode.FREE_DRIVE -> Icons.Filled.DirectionsCar
        SimMode.LEARNING -> Icons.Filled.School
        SimMode.RULES_CHALLENGE -> Icons.Filled.Gavel
        SimMode.PARKING -> Icons.Filled.LocalParking
        SimMode.INTERSECTIONS -> Icons.Filled.Traffic
        SimMode.ROUNDABOUTS -> Icons.Filled.RoundaboutRight
        SimMode.HIGHWAY -> Icons.Filled.Speed
        SimMode.FINAL_CHALLENGE -> Icons.Filled.EmojiEvents
    }

private val SimMode.accent: Color
    get() = when (this) {
        SimMode.FREE_DRIVE -> Color(0xFF3B82F6)
        SimMode.LEARNING -> Color(0xFF22C55E)
        SimMode.RULES_CHALLENGE -> Color(0xFFF59E0B)
        SimMode.PARKING -> Color(0xFF0EA5E9)
        SimMode.INTERSECTIONS -> Color(0xFFEF4444)
        SimMode.ROUNDABOUTS -> Color(0xFF8B5CF6)
        SimMode.HIGHWAY -> Color(0xFF14B8A6)
        SimMode.FINAL_CHALLENGE -> Color(0xFFEAB308)
    }

/** Arabic title for a stored mode key, including the keys used by earlier app versions. */
fun simModeTitleForKey(key: String): String =
    SimMode.entries.firstOrNull { it.key == key }?.titleAr ?: when (key) {
        "signs_challenge" -> "تحدي إشارات المرور"
        "exam_mode" -> "امتحان السياقة الافتراضي"
        else -> key
    }

/**
 * Entry point of the driving simulator: a lobby (portrait) and the interactive first-person
 * drive (landscape). Saves each completed run through [onSaveRun].
 */
@Composable
fun DrivingSimulatorScreen(
    pastResults: List<SimulatorResultEntity>,
    onSaveRun: (String, Int, String, Int, Int, Int, Int, Int) -> Unit,
    onBack: () -> Unit,
) {
    var session by remember { mutableStateOf<SimSession?>(null) }
    val s = session
    if (s == null) {
        SimulatorLobby(pastResults = pastResults, onStart = { session = it }, onBack = onBack)
    } else {
        SimDriveScreen(
            session = s,
            onSaveRun = onSaveRun,
            onExit = { session = null },
        )
    }
}

// =====================================================================================================
// LOBBY
// =====================================================================================================

@Composable
private fun SimulatorLobby(
    pastResults: List<SimulatorResultEntity>,
    onStart: (SimSession) -> Unit,
    onBack: () -> Unit,
) {
    var modeIdx by rememberSaveable { mutableIntStateOf(SimMode.FREE_DRIVE.ordinal) }
    var timeIdx by rememberSaveable { mutableIntStateOf(0) }
    var weatherIdx by rememberSaveable { mutableIntStateOf(0) }
    var sceneryIdx by rememberSaveable { mutableIntStateOf(0) }
    var lesson by rememberSaveable { mutableIntStateOf(0) }
    val mode = SimMode.entries[modeIdx]
    val cond = if (mode == SimMode.LEARNING) SimTrackFactory.lessonConditions(lesson)
    else SimConditions(TimeOfDay.entries[timeIdx], Weather.entries[weatherIdx], SceneryType.entries[sceneryIdx])
    val session = SimSession(mode, cond, if (mode == SimMode.LEARNING) lesson else -1)

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
    ) {
        item {
            PremiumHeader(
                title = "محاكي السياقة",
                subtitle = "قيادة واقعية من مقعد السائق بإشارات المرور الجزائرية",
                onBack = onBack,
            ) {
                Spacer(Modifier.height(12.dp))
                SimPreview(session, Modifier.fillMaxWidth().height(190.dp))
                Spacer(Modifier.height(10.dp))
            }
        }
        item { SectionTitle("اختر وضع القيادة", Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
        items(SimMode.entries.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { m ->
                    ModeCard(m, selected = m == mode, modifier = Modifier.weight(1f)) { modeIdx = m.ordinal }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            DzCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(mode.icon, mode.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(mode.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(mode.descAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (mode.strict) Text("وضع تقييمي: تُحسب المخالفات وتُحفظ النتيجة في سجلك", color = DzColors.Warning, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (mode == SimMode.LEARNING) {
            item { SectionTitle("الدروس الموجّهة (${SimTrackFactory.learningLessons.size})", Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
            items(SimTrackFactory.learningLessons.indices.toList()) { i ->
                LessonRow(i, selected = lesson == i, done = pastResults.any { it.modeKey == SimMode.LEARNING.key && it.scenarioId == i + 1 && it.score >= 70 }) { lesson = i }
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    SectionTitle("ظروف القيادة")
                    if (mode == SimMode.FREE_DRIVE) {
                        Text("البيئة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
                        ChipRow(listOf("مدينة" to Icons.Filled.LocationCity, "ريف" to Icons.Filled.Forest, "طريق سيار" to Icons.Filled.Speed, "جبل" to Icons.Filled.Landscape), sceneryIdx) { sceneryIdx = it }
                    }
                    Text("الوقت", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
                    ChipRow(listOf("نهار" to Icons.Filled.LightMode, "ليل" to Icons.Filled.DarkMode), timeIdx) { timeIdx = it }
                    Text("الطقس", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
                    ChipRow(listOf("صحو" to Icons.Filled.LightMode, "مطر" to Icons.Filled.Thunderstorm, "ضباب" to Icons.Filled.Cloud), weatherIdx) { weatherIdx = it }
                }
            }
        }
        item {
            PrimaryAction(
                text = "ابدأ القيادة",
                icon = Icons.Filled.PlayArrow,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            ) { onStart(session) }
        }
        item { ControlsGuide() }
        item { SectionTitle("سجل المحاولات", Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
        if (pastResults.isEmpty()) {
            item { EmptyState(Icons.Filled.History, "لا توجد محاولات بعد", "أكمل أول جولة قيادة وستظهر نتيجتك هنا مع عدد المخالفات.") }
        } else {
            items(pastResults.sortedByDescending { it.completedAt }.take(12), key = { it.id }) { r -> ResultRow(r) }
        }
    }
}

@Composable
private fun SimPreview(session: SimSession, modifier: Modifier) {
    // A real frame of the selected track and conditions, rendered by the same engine as the drive.
    val engine = remember(session) {
        SimEngine(SimTrackFactory.build(session.mode, session.cond, session.lessonIndex), session.mode, session.cond).apply {
            input.engineOn = true; input.seatbelt = true
            if (lightsRequired) input.headlights = 1
        }
    }
    val renderer = remember { SimWorldRenderer() }
    Box(modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(18.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val vh = size.height * 0.8f
            with(renderer) { render(engine, vh) }
            drawCockpit(engine, vh)
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xB3081226)).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(session.mode.icon, null, tint = session.mode.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(session.titleAr, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ModeCard(m: SimMode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    DzCard(modifier.height(112.dp), onClick = onClick, highlight = if (selected) m.accent else null) {
        Box(Modifier.fillMaxSize().background(if (selected) Brush.verticalGradient(listOf(m.accent.copy(alpha = 0.16f), Color.Transparent)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))) {
            Column(Modifier.padding(12.dp)) {
                IconBadge(m.icon, m.accent, size = 38.dp)
                Spacer(Modifier.height(8.dp))
                Text(m.titleAr, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
            }
            if (selected) Icon(Icons.Filled.CheckCircle, null, tint = m.accent, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(20.dp))
        }
    }
}

@Composable
private fun ChipRow(items: List<Pair<String, ImageVector>>, selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)) {
        items(items.size) { i -> DzChip(items[i].first, selected == i, icon = items[i].second) { onSelect(i) } }
    }
}

@Composable
private fun LessonRow(i: Int, selected: Boolean, done: Boolean, onClick: () -> Unit) {
    val (title, scenery) = SimTrackFactory.learningLessons[i]
    val cond = SimTrackFactory.lessonConditions(i)
    DzCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), onClick = onClick, highlight = if (selected) DzColors.Success else null, corner = 14.dp) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (done) DzColors.Success else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(20.dp))
                else Text("${i + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                val env = when (scenery) { SceneryType.URBAN -> "مدينة"; SceneryType.RURAL -> "طريق وطني"; SceneryType.HIGHWAY -> "طريق سيار"; SceneryType.MOUNTAIN -> "جبل" }
                val extra = when { cond.time == TimeOfDay.NIGHT -> " • ليل"; cond.weather == Weather.RAIN -> " • مطر"; cond.weather == Weather.FOG -> " • ضباب"; else -> "" }
                Text(env + extra, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (selected) Icon(Icons.Filled.PlayArrow, null, tint = DzColors.Success)
        }
    }
}

@Composable
private fun ControlsGuide() {
    DzCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text("طريقة التحكم", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            listOf(
                "أدر المقود بإصبعك يميناً ويساراً، ويعود تلقائياً إلى الوسط عند تركه.",
                "اضغط باستمرار على دواسة البنزين أو الفرامل؛ يمكنك التوجيه والضغط في الوقت نفسه.",
                "ابدأ بتشغيل المحرك وربط الحزام، ثم حرّر فرامل اليد وضع الناقل على D.",
                "الغمّازان فوق المقود، والمنبه بالضغط على وسط المقود، والأضواء والمساحات وأضواء الخطر في لوحة القيادة.",
                "تُكتشف المخالفات فوراً مع شرح القاعدة: السرعة، قف، الأضواء، الأولوية، الراجلون…",
            ).forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(DzColors.Blue))
                    Spacer(Modifier.width(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ResultRow(r: SimulatorResultEntity) {
    val passed = r.score >= 70
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US) }
    DzCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), corner = 14.dp) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background((if (passed) DzColors.Success else DzColors.Danger).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Text("${r.score}", color = if (passed) DzColors.Success else DzColors.Danger, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.scenarioTitleAr, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, maxLines = 1)
                Text("${simModeTitleForKey(r.modeKey)} • ${r.mistakesCount} مخالفة • ${r.durationSeconds / 60}:${"%02d".format(r.durationSeconds % 60)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
                Text(fmt.format(Date(r.completedAt)), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}

// =====================================================================================================
// DRIVE
// =====================================================================================================

private fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

@Composable
internal fun SimDriveScreen(
    session: SimSession,
    onSaveRun: (String, Int, String, Int, Int, Int, Int, Int) -> Unit,
    onExit: () -> Unit,
) {
    var runId by remember { mutableIntStateOf(0) }
    val engine = remember(session, runId) {
        SimEngine(SimTrackFactory.build(session.mode, session.cond, session.lessonIndex), session.mode, session.cond)
    }
    val renderer = remember { SimWorldRenderer() }
    val sound = remember { SimSound() }
    val haptic = LocalHapticFeedback.current
    var frame by remember { mutableLongStateOf(0L) }
    var wheelAngle by remember(engine) { mutableFloatStateOf(0f) }
    var wheelHeld by remember { mutableStateOf(false) }
    var paused by remember(engine) { mutableStateOf(false) }
    var showResults by remember(engine) { mutableStateOf(false) }
    var saved by remember(engine) { mutableStateOf(false) }
    var soundOn by rememberSaveable { mutableStateOf(true) }
    val pausedNow by rememberUpdatedState(paused || showResults)

    // ---- landscape + immersive while driving
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current
    DisposableEffect(Unit) {
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val ctl = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        ctl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            ctl?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = previous
            view.keepScreenOn = false
            sound.release()
        }
    }
    LaunchedEffect(soundOn) { sound.enabled = soundOn }

    // ---- simulation loop
    LaunchedEffect(engine) {
        var last = -1L
        var lastBlink = false
        var lastEvent: SimEvent? = null
        while (true) {
            withFrameNanos { now ->
                if (last > 0 && !pausedNow) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    if (!wheelHeld && wheelAngle != 0f) {
                        // self-aligning torque: stronger with speed
                        val rate = (140f + abs(engine.speed) * 22f) * dt
                        wheelAngle = if (abs(wheelAngle) <= rate) 0f else wheelAngle - sign(wheelAngle) * rate
                    }
                    val norm = (wheelAngle / WHEEL_LOCK_DEG).coerceIn(-1f, 1f)
                    engine.input.steer = sign(norm) * abs(norm).let { it * (0.55f + 0.45f * it) }
                    engine.update(dt)
                    // indicator relay sound
                    val flashing = engine.input.indicator != 0 || engine.input.hazard
                    if (flashing && engine.blinkOn != lastBlink) sound.relay(engine.blinkOn)
                    lastBlink = engine.blinkOn
                    val ev = engine.latestEvent
                    if (ev != null && ev !== lastEvent) {
                        lastEvent = ev
                        if (!ev.positive) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if ((engine.finished || engine.failed) && !showResults) showResults = true
                }
                last = now
                frame++
            }
        }
    }
    // save once when the results appear
    LaunchedEffect(showResults) {
        if (showResults && !saved) {
            if (!engine.finished) engine.finish()
            saved = true
            onSaveRun(
                session.mode.key, session.scenarioId, session.titleAr,
                engine.score.coerceIn(0, 100), 100, engine.mistakes, engine.rulesPassed, engine.time.toInt(),
            )
        }
    }
    BackHandler { if (showResults) onExit() else paused = !paused }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val W = maxWidth
            val H = maxHeight
            val viewFrac = 0.64f
            // ---- world + cockpit
            Canvas(Modifier.fillMaxSize()) {
                if (frame < 0L) return@Canvas
                val vh = size.height * viewFrac
                with(renderer) { render(engine, vh) }
                drawCockpit(engine, vh, interactive = true)
            }
            val f = frame // read so overlays recompose with the simulation
            val inp = engine.input

            // ---- top HUD
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                HudIconButton(Icons.Filled.Pause, "إيقاف مؤقت") { paused = true }
                Spacer(Modifier.width(8.dp))
                HudIconButton(if (soundOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, "الصوت") { soundOn = !soundOn }
                Spacer(Modifier.width(8.dp))
                Column(
                    Modifier.width(W * 0.2f).clip(RoundedCornerShape(12.dp)).background(Color(0xB3081226)).padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(session.titleAr, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (!engine.track.looped) { Spacer(Modifier.height(4.dp)); HudProgress(engine.progress, Modifier.fillMaxWidth()) }
                }
                Spacer(Modifier.weight(1f))
                // next feature + speed limit (replaces the dash screen covered by the pedals)
                engine.nextFeatureHint()?.let { (label, dist) ->
                    if (dist < 400f) {
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xB3081226)).padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${dist.toInt()} م", color = DzColors.BlueBright, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
                RoadSign("P_SPEED_${engine.currentLimit}", Modifier.size(38.dp))
                Spacer(Modifier.width(8.dp))
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xB3081226)).padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${engine.score.coerceIn(0, 100)}", color = scoreColor(engine.score), fontWeight = FontWeight.Black, fontSize = 17.sp)
                    Text("النقاط • ${engine.mistakes} مخالفة", color = DzColors.OnNavyMuted, fontSize = 9.sp)
                }
                Spacer(Modifier.width(8.dp))
                HudIconButton(Icons.Filled.Flag, "إنهاء") { showResults = true }
            }

            // ---- coach banner (below the rear-view mirror)
            AnimatedVisibility(
                visible = engine.coachTimer > 0f && engine.coachMessage.isNotEmpty(),
                enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = H * viewFrac * 0.21f),
            ) {
                Row(
                    Modifier.widthIn(max = W * 0.5f).clip(RoundedCornerShape(14.dp)).background(Color(0xD90B2350))
                        .border(1.dp, DzColors.Blue.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.School, null, tint = DzColors.BlueBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(engine.coachMessage, color = Color.White, fontSize = 12.5.sp, textAlign = TextAlign.Start)
                    }
                }
            }

            // ---- violation / reward toast
            val ev = engine.latestEvent
            AnimatedVisibility(
                visible = ev != null && engine.latestEventAge < (if (ev?.positive == true) 2.2f else 4.5f),
                enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.Center).offset(y = -H * 0.1f),
            ) {
                if (ev != null) EventToast(ev, W * 0.46f)
            }

            // ---- steering wheel + indicator stalk
            val wheelD = min(H.value * 0.52f, W.value * 0.24f).dp
            Box(Modifier.align(Alignment.BottomStart).offset(x = W * 0.035f, y = wheelD * 0.08f).size(wheelD)) {
                SteeringWheelControl(
                    angle = wheelAngle,
                    onAngleChange = { wheelAngle = it },
                    onHeldChange = { wheelHeld = it },
                    onHorn = { inp.horn = it; sound.setHorn(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            IndicatorStalk(
                indicator = inp.indicator, hazard = inp.hazard, blinkOn = engine.blinkOn,
                onIndicator = { inp.indicator = it; frame++ },
                modifier = Modifier.align(Alignment.BottomStart).offset(x = W * 0.035f + wheelD / 2 - 55.dp, y = -(wheelD * 0.92f + 4.dp)),
            )

            // ---- dashboard switches (below the instrument cluster)
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DashToggle("المحرك", Icons.Filled.PowerSettingsNew, inp.engineOn, DzColors.Success) {
                    inp.engineOn = !inp.engineOn; frame++
                }
                DashToggle("الحزام", Icons.Filled.Shield, inp.seatbelt, DzColors.Success) { inp.seatbelt = !inp.seatbelt; frame++ }
                DashToggle(
                    when (inp.headlights) { 0 -> "الأضواء"; 1 -> "تلاقي"; else -> "طريق" },
                    Icons.Filled.Highlight, inp.headlights > 0, if (inp.headlights == 2) DzColors.Blue else DzColors.Success,
                ) { inp.headlights = (inp.headlights + 1) % 3; frame++ }
                DashToggle("الخطر", Icons.Filled.Warning, inp.hazard, DzColors.Danger) { inp.hazard = !inp.hazard; frame++ }
                DashToggle("مساحات", Icons.Filled.WaterDrop, inp.wipers, DzColors.Blue) { inp.wipers = !inp.wipers; frame++ }
            }

            // ---- handbrake, gear selector, pedals
            val ctlH = (H.value * 0.34f).dp
            Row(
                Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                HandbrakeControl(inp.handbrake, onToggle = { inp.handbrake = !inp.handbrake; frame++ }, modifier = Modifier.size(width = 50.dp, height = ctlH * 0.8f))
                GearSelectorControl(inp.gear, onGear = { g -> inp.gear = g; frame++ }, modifier = Modifier.size(width = 56.dp, height = ctlH))
                PedalControl("فرامل", accelerator = false, onPressedChange = { inp.brake = it }, modifier = Modifier.size(width = 66.dp, height = ctlH * 0.82f))
                PedalControl("بنزين", accelerator = true, onPressedChange = { inp.throttle = it }, modifier = Modifier.size(width = 50.dp, height = ctlH))
            }

            // keep `f` referenced so the overlay layer recomposes every frame
            if (f < 0) Text("")

            // ---- learning question
            engine.pendingQuestion?.let { feature ->
                val idx = feature.questionIndex
                val sc = SimulatorScenariosCatalog.scenarios.getOrNull(idx)
                if (sc != null) {
                    QuestionOverlay(
                        key = feature.id,
                        question = sc.checkpointQuestionAr,
                        options = sc.options,
                        correctIndex = sc.correctIndex,
                        explanation = sc.ruleExplanationAr,
                        onDone = { correct -> engine.answerQuestion(correct) },
                    )
                } else engine.answerQuestion(true)
            }

            if (paused && !showResults) {
                PauseOverlay(
                    onResume = { paused = false },
                    onRestart = { runId++ },
                    onExit = onExit,
                )
            }
            if (showResults) {
                ResultsOverlay(
                    engine = engine,
                    session = session,
                    onRetry = { runId++ },
                    onExit = onExit,
                )
            }
        }
    }
}

private fun scoreColor(score: Int) = when {
    score >= 85 -> DzColors.Success
    score >= 70 -> DzColors.Warning
    else -> DzColors.Danger
}

@Composable
private fun HudIconButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color(0xB3081226)).border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun EventToast(ev: SimEvent, maxW: androidx.compose.ui.unit.Dp) {
    val color = if (ev.positive) DzColors.Success else if (ev.severity.penalty >= 25) DzColors.Danger else if (ev.severity.penalty >= 10) Color(0xFFF97316) else DzColors.Warning
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            Modifier.widthIn(max = maxW).clip(RoundedCornerShape(16.dp)).background(Color(0xE6081226))
                .border(1.5.dp, color, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (ev.positive) Icons.Filled.CheckCircle else Icons.Filled.Error, null, tint = color, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ev.titleAr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (!ev.positive && ev.severity.penalty > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text("-${ev.severity.penalty}", color = color, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
                if (ev.explanationAr.isNotEmpty()) Text(ev.explanationAr, color = DzColors.OnNavyMuted, fontSize = 11.5.sp, maxLines = 3)
            }
        }
    }
}

@Composable
private fun QuestionOverlay(
    key: Int,
    question: String,
    options: List<String>,
    correctIndex: Int,
    explanation: String,
    onDone: (Boolean) -> Unit,
) {
    // Display order is shuffled once per question; the stored correct index is mapped through it.
    val order = remember(key) { options.indices.shuffled() }
    var picked by remember(key) { mutableIntStateOf(-1) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth(0.72f).clip(RoundedCornerShape(22.dp)).background(DzColors.Navy800)
                    .border(1.dp, DzColors.Blue.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .verticalScroll(rememberScrollState()).padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.School, DzColors.BlueBright, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("نقطة قرار: توقف المحاكاة", color = DzColors.BlueBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(question, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                order.forEachIndexed { pos, orig ->
                    val isCorrect = orig == correctIndex
                    val state = when {
                        picked < 0 -> 0
                        isCorrect -> 1
                        picked == orig -> 2
                        else -> 3
                    }
                    val border = when (state) { 1 -> DzColors.Success; 2 -> DzColors.Danger; else -> Color.White.copy(alpha = 0.15f) }
                    val bg = when (state) { 1 -> DzColors.Success.copy(alpha = 0.16f); 2 -> DzColors.Danger.copy(alpha = 0.16f); else -> Color.White.copy(alpha = 0.04f) }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                            .border(1.dp, border, RoundedCornerShape(14.dp)).clickable(enabled = picked < 0) { picked = orig }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(border.copy(alpha = if (state == 0) 0.3f else 1f)), contentAlignment = Alignment.Center) {
                            Text(listOf("أ", "ب", "ج", "د").getOrElse(pos) { "${pos + 1}" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(options[orig], color = Color.White, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        if (state == 1) Icon(Icons.Filled.CheckCircle, null, tint = DzColors.Success)
                        if (state == 2) Icon(Icons.Filled.Close, null, tint = DzColors.Danger)
                    }
                }
                if (picked >= 0) {
                    val ok = picked == correctIndex
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background((if (ok) DzColors.Success else DzColors.Warning).copy(alpha = 0.12f)).padding(12.dp)) {
                        Text(if (ok) "إجابة صحيحة (+10)" else "إجابة خاطئة (-5)", color = if (ok) DzColors.Success else DzColors.Warning, fontWeight = FontWeight.Black)
                        Text(explanation, color = DzColors.OnNavy, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryAction("متابعة القيادة", Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow) { onDone(ok) }
                }
            }
        }
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit, onRestart: () -> Unit, onExit: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0xCC050B16)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
            Column(Modifier.width(300.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("القيادة متوقفة مؤقتاً", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Spacer(Modifier.height(16.dp))
                PrimaryAction("استئناف", Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow, onClick = onResume)
                Spacer(Modifier.height(10.dp))
                PrimaryAction("إعادة من البداية", Modifier.fillMaxWidth(), icon = Icons.Filled.Refresh, colors = listOf(DzColors.Navy600, DzColors.Navy700), onClick = onRestart)
                Spacer(Modifier.height(10.dp))
                PrimaryAction("الخروج إلى القائمة", Modifier.fillMaxWidth(), icon = Icons.Filled.Close, colors = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C)), onClick = onExit)
            }
        }
    }
}

@Composable
private fun ResultsOverlay(engine: SimEngine, session: SimSession, onRetry: () -> Unit, onExit: () -> Unit) {
    val score = engine.score.coerceIn(0, 100)
    val passed = !engine.failed && score >= 70 && (session.mode != SimMode.PARKING || engine.parkedOk)
    val violations = engine.events.filter { !it.positive && it.severity.penalty > 0 }
    val rewards = engine.events.count { it.positive }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0xE6050B16)).clickable(enabled = false) {}) {
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(0.42f).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawArc(Color.White.copy(alpha = 0.1f), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(14f))
                            drawArc(scoreColor(score), -90f, 360f * score / 100f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(14f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$score", color = Color.White, fontWeight = FontWeight.Black, fontSize = 34.sp)
                            Text("/ 100", color = DzColors.OnNavyMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(if (passed) "نجاح! قيادة آمنة" else "لم تنجح هذه المرة", color = if (passed) DzColors.Success else DzColors.Danger, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text(session.titleAr, color = DzColors.OnNavyMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatPill("${violations.size}", "مخالفات", DzColors.Danger, onDark = true)
                        StatPill("$rewards", "قواعد محترمة", DzColors.Success, onDark = true)
                        StatPill("${engine.time.toInt() / 60}:${"%02d".format(engine.time.toInt() % 60)}", "المدة", DzColors.BlueBright, onDark = true)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryAction("إعادة المحاولة", icon = Icons.Filled.Refresh, onClick = onRetry)
                        PrimaryAction("القائمة", icon = Icons.Filled.Close, colors = listOf(DzColors.Navy600, DzColors.Navy700), onClick = onExit)
                    }
                }
                Column(Modifier.weight(0.58f).fillMaxSize().clip(RoundedCornerShape(18.dp)).background(DzColors.Navy800).padding(14.dp)) {
                    Text("تحليل الأخطاء", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    if (violations.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, tint = DzColors.Success)
                            Spacer(Modifier.width(8.dp))
                            Text("لم تُرتكب أي مخالفة. استمر على هذا المستوى!", color = DzColors.OnNavy)
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(violations) { v ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.05f)).padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(v.titleAr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                    Text("-${v.severity.penalty}", color = DzColors.Danger, fontWeight = FontWeight.Black)
                                }
                                Text(v.explanationAr, color = DzColors.OnNavyMuted, fontSize = 12.sp)
                                Text("عند الثانية ${v.timeS.toInt()}", color = DzColors.OnNavyMuted.copy(alpha = 0.6f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
