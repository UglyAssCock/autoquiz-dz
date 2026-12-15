package com.autoquizdz.app.ui.situations

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.data.local.BookmarkEntity
import com.autoquizdz.app.data.local.RoadSituationEntity
import com.autoquizdz.app.ui.design.DzCard
import com.autoquizdz.app.ui.design.DzChip
import com.autoquizdz.app.ui.design.DzColors
import com.autoquizdz.app.ui.design.EmptyState
import com.autoquizdz.app.ui.design.IconBadge
import com.autoquizdz.app.ui.design.LoadingState
import com.autoquizdz.app.ui.design.PremiumHeader
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

/** Arabic label for the stored category keys (old and new). */
fun situationCategoryAr(key: String): String = when (key) {
    "priority" -> "الأولوية"
    "intersections" -> "التقاطعات"
    "safety" -> "السلامة"
    "overtaking" -> "التجاوز"
    "traffic_signs" -> "الإشارات والأضواء"
    "highway" -> "الطريق السيار"
    "weather" -> "الطقس والرؤية"
    "parking" -> "التوقف والركن"
    "roundabouts" -> "الدوارات"
    "narrow_roads" -> "الطرق الضيقة"
    "meeting" -> "التقابل"
    "one_way" -> "الاتجاه الواحد"
    "traffic_lights" -> "الأضواء"
    "main_road" -> "الطريق الرئيسي"
    "police" -> "أعوان المرور"
    "roadworks" -> "الأشغال"
    else -> key
}

private fun RoadSituationEntity.options(): List<String> = listOf(optionA, optionB, optionC, optionD).filter { it.isNotBlank() }

/**
 * Redesigned «وضعيات السياقة المصورة»: one situation per page with an interactive animated
 * top-down diagram, priority-ordering exercise, shuffled answers, feedback and explanation.
 */
@Composable
fun RoadSituationsRedesignScreen(
    situations: List<RoadSituationEntity>,
    bookmarks: List<BookmarkEntity>,
    onSolve: (Int, Int, Boolean) -> Unit,
    onToggleBookmark: (RoadSituationEntity) -> Unit,
    onBack: () -> Unit,
) {
    val bookmarked = remember(bookmarks) { bookmarks.map { it.itemKey }.toSet() }
    var filter by rememberSaveable { mutableStateOf("all") }
    // local answers of this visit: id -> selected original index (seeded from stored progress)
    val answers = remember { mutableStateMapOf<Int, Int>() }
    LaunchedEffect(situations) {
        situations.forEach { s -> if (s.isSolved && s.selectedOption >= 0 && s.id !in answers) answers[s.id] = s.selectedOption }
    }
    val sorted = remember(situations) { situations.sortedBy { it.id } }
    val list = remember(sorted, filter, bookmarked) {
        when (filter) {
            "all" -> sorted
            "saved" -> sorted.filter { "SITUATION:${it.id}" in bookmarked }
            "todo" -> sorted.filter { !it.isSolved }
            else -> sorted.filter { it.category == filter }
        }
    }
    val solvedCount = situations.count { it.isSolved }
    val correctCount = situations.count { it.isSolved && it.selectedOption == it.correctIndex }
    val categories = remember(sorted) { sorted.map { it.category }.distinct() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PremiumHeader(
            title = "وضعيات السياقة المصورة",
            subtitle = "${situations.size} وضعية تفاعلية • $solvedCount محلولة • $correctCount صحيحة",
            onBack = onBack,
        ) {
            Spacer(Modifier.height(10.dp))
            val frac = if (situations.isEmpty()) 0f else solvedCount / situations.size.toFloat()
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(RoundedCornerShape(3.dp)).background(DzColors.Success))
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf("all" to "الكل", "todo" to "غير المحلولة", "saved" to "المحفوظة") + categories.map { it to situationCategoryAr(it) }
                itemsIndexed(chips) { _, (k, label) ->
                    HeaderChip(label, filter == k) { filter = k }
                }
            }
        }
        when {
            situations.isEmpty() -> LoadingState("جارٍ تحميل الوضعيات…")
            list.isEmpty() -> EmptyState(Icons.Filled.Traffic, "لا توجد وضعيات هنا", "غيّر عامل التصفية لعرض وضعيات أخرى.")
            else -> SituationPager(list, situations.size, answers, bookmarked, onSolve, onToggleBookmark, key = filter)
        }
    }
}

@Composable
private fun HeaderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) DzColors.Navy900 else Color.White,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.1f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun SituationPager(
    list: List<RoadSituationEntity>,
    total: Int,
    answers: MutableMap<Int, Int>,
    bookmarked: Set<String>,
    onSolve: (Int, Int, Boolean) -> Unit,
    onToggleBookmark: (RoadSituationEntity) -> Unit,
    key: String,
) {
    val pager = rememberPagerState(pageCount = { list.size })
    val scope = rememberCoroutineScope()
    LaunchedEffect(key) { pager.scrollToPage(0) }
    val strip = rememberLazyListState()
    LaunchedEffect(pager.currentPage) { strip.animateScrollToItem((pager.currentPage - 2).coerceAtLeast(0)) }

    Column(Modifier.fillMaxSize()) {
        // number strip
        LazyRow(
            state = strip,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(list, key = { _, s -> s.id }) { i, s ->
                val ans = answers[s.id]
                val bg = when {
                    i == pager.currentPage -> MaterialTheme.colorScheme.primary
                    ans == null -> MaterialTheme.colorScheme.surface
                    ans == s.correctIndex -> DzColors.Success.copy(alpha = 0.2f)
                    else -> DzColors.Danger.copy(alpha = 0.2f)
                }
                val fg = when {
                    i == pager.currentPage -> MaterialTheme.colorScheme.onPrimary
                    ans == null -> MaterialTheme.colorScheme.onSurface
                    ans == s.correctIndex -> DzColors.SuccessSoft
                    else -> DzColors.Danger
                }
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(bg)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
                        .clickable { scope.launch { pager.animateScrollToPage(i) } },
                    contentAlignment = Alignment.Center,
                ) { Text("${s.id}", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 0, key = { list[it].id }) { page ->
            val s = list[page]
            SituationCard(
                s = s,
                total = total,
                selected = answers[s.id],
                bookmarked = "SITUATION:${s.id}" in bookmarked,
                onAnswer = { orig ->
                    answers[s.id] = orig
                    onSolve(s.id, orig, orig == s.correctIndex)
                },
                onRetry = { answers.remove(s.id) },
                onBookmark = { onToggleBookmark(s) },
            )
        }
        // navigation bar
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavButton("السابقة", Icons.AutoMirrored.Filled.ArrowBack, enabled = pager.currentPage > 0) {
                scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
            }
            Spacer(Modifier.weight(1f))
            Text("${pager.currentPage + 1} / ${list.size}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            NavButton("التالية", Icons.AutoMirrored.Filled.ArrowForward, enabled = pager.currentPage < list.lastIndex, primary = true) {
                scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
    }
}

@Composable
private fun NavButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, primary: Boolean = false, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(if (primary && enabled) cs.primary else cs.surfaceVariant.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (primary && enabled) cs.onPrimary else cs.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f)
        if (!primary) { Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (primary) { Spacer(Modifier.width(6.dp)); Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun SituationCard(
    s: RoadSituationEntity,
    total: Int,
    selected: Int?,
    bookmarked: Boolean,
    onAnswer: (Int) -> Unit,
    onRetry: () -> Unit,
    onBookmark: () -> Unit,
) {
    val scene = remember(s.diagramType) { SituationCatalog.sceneFor(s.diagramType) }
    val options = remember(s.id) { s.options() }
    // stable shuffled display order per situation (stored correctIndex is never modified)
    val order = remember(s.id) { options.indices.shuffled(Random(s.id * 7919L)) }
    val cs = MaterialTheme.colorScheme
    val answered = selected != null
    var autoPlay by remember(s.id) { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 18.dp)) {
        // header row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(cs.primary).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text("الوضعية ${s.id} / $total", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(cs.secondaryContainer).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text(scene.typeAr, color = cs.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onBookmark) {
                Icon(if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = "حفظ الوضعية", tint = if (bookmarked) DzColors.Warning else cs.onSurfaceVariant)
            }
        }
        Text(s.titleAr, style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
        Spacer(Modifier.height(10.dp))

        InteractiveDiagram(scene, autoPlayToken = autoPlay)

        Spacer(Modifier.height(12.dp))
        Text(s.descriptionAr, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Help, null, tint = cs.primary, modifier = Modifier.padding(top = 3.dp).size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.questionAr, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
        }
        Spacer(Modifier.height(10.dp))

        val letters = listOf("أ", "ب", "ج", "د")
        order.forEachIndexed { pos, orig ->
            AnswerOption(
                letter = letters.getOrElse(pos) { "${pos + 1}" },
                text = options[orig],
                state = when {
                    !answered -> 0
                    orig == s.correctIndex -> 1
                    orig == selected -> 2
                    else -> 3
                },
                enabled = !answered,
            ) { onAnswer(orig); autoPlay++ }
            Spacer(Modifier.height(8.dp))
        }

        AnimatedVisibility(answered, enter = fadeIn() + expandVertically()) {
            val ok = selected == s.correctIndex
            Column {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background((if (ok) DzColors.Success else DzColors.Danger).copy(alpha = 0.12f)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(answered, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy))) {
                        Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Close, null, tint = if (ok) DzColors.Success else DzColors.Danger, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(if (ok) "إجابة صحيحة، أحسنت!" else "إجابة خاطئة", color = if (ok) DzColors.SuccessSoft else DzColors.Danger, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        if (!ok && selected != null) {
                            Text("اخترت: ${options.getOrNull(selected) ?: ""}", color = cs.onSurfaceVariant, fontSize = 12.5.sp)
                            Text("الصحيح: ${options.getOrNull(s.correctIndex) ?: ""}", color = DzColors.SuccessSoft, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DzCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Filled.Lightbulb, DzColors.Warning, size = 32.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("الشرح القانوني", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(s.explanationAr, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                        if (!ok) {
                            Spacer(Modifier.height(6.dp))
                            Text("شاهد الحركة الصحيحة في المخطط أعلاه بالضغط على «تشغيل».", color = cs.primary, fontSize = 12.5.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant).clickable(onClick = onRetry).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Refresh, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إعادة المحاولة", color = cs.onSurfaceVariant, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AnswerOption(letter: String, text: String, state: Int, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val border by animateColorAsState(
        when (state) { 1 -> DzColors.Success; 2 -> DzColors.Danger; else -> cs.outline.copy(alpha = 0.6f) }, tween(260), label = "b",
    )
    val bg by animateColorAsState(
        when (state) { 1 -> DzColors.Success.copy(alpha = 0.13f); 2 -> DzColors.Danger.copy(alpha = 0.13f); else -> cs.surface }, tween(260), label = "bg",
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg)
            .border(if (state == 1 || state == 2) 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(
                when (state) { 1 -> DzColors.Success; 2 -> DzColors.Danger; else -> cs.primary.copy(alpha = 0.12f) },
            ),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                1 -> Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(20.dp))
                2 -> Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                else -> Text(letter, color = cs.primary, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = cs.onSurface, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

// ===================================================================================== diagram

/**
 * Interactive diagram: tap vehicles to see their intention, play / step / replay the correct
 * movement, toggle direction arrows, and (when relevant) order vehicles by priority.
 */
@Composable
fun InteractiveDiagram(scene: SituationScene, autoPlayToken: Int = 0, modifier: Modifier = Modifier) {
    val progress = remember(scene) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var playJob by remember { mutableStateOf<Job?>(null) }
    var selectedId by remember(scene) { mutableStateOf<String?>(null) }
    var showPaths by remember(scene) { mutableStateOf(true) }
    var exercise by remember(scene) { mutableStateOf(false) }
    val chosen = remember(scene) { mutableStateMapOf<String, Int>() }
    var verdict by remember(scene) { mutableStateOf<Boolean?>(null) }
    val time by rememberInfiniteTransition(label = "t").animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "time")
    val steps = scene.stepCount
    val cs = MaterialTheme.colorScheme

    fun play(from0: Boolean) {
        playJob?.cancel()
        playJob = scope.launch {
            if (from0 || progress.value >= steps) progress.snapTo(0f)
            delay(150)
            var k = floor(progress.value).toInt()
            while (k < steps) {
                progress.animateTo((k + 1).toFloat(), tween(1700, easing = FastOutSlowInEasing))
                k++
                if (k < steps) delay(350)
            }
        }
    }
    fun step() {
        playJob?.cancel()
        playJob = scope.launch {
            val next = (floor(progress.value).toInt() + 1)
            if (next > steps) progress.snapTo(0f) else progress.animateTo(next.toFloat(), tween(1700, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(autoPlayToken) { if (autoPlayToken > 0 && steps > 0) { exercise = false; play(true) } }

    val verdictColors: Map<String, Color> = remember(verdict, chosen.toMap()) {
        if (verdict == null) emptyMap() else {
            val ok = verdict == true
            chosen.keys.associateWith { if (ok) DzColors.Success else DzColors.Danger }
        }
    }

    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(BOARD_W / BOARD_H).clip(RoundedCornerShape(18.dp))
                .border(1.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
        ) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(scene, exercise) {
                    detectTapGestures { pos ->
                        val s = min(size.width / BOARD_W, size.height / BOARD_H)
                        val map = BoardMap(s, (size.width - BOARD_W * s) / 2f, (size.height - BOARD_H * s) / 2f)
                        val id = scene.hitTest(map, pos, progress.value)
                        if (exercise && id != null && scene.priorityCandidates.any { it.id == id }) {
                            if (verdict != null) { chosen.clear(); verdict = null }
                            if (id in chosen) {
                                val removed = chosen.remove(id)!!
                                chosen.keys.toList().forEach { k -> chosen[k]?.let { if (it > removed) chosen[k] = it - 1 } }
                            } else chosen[id] = chosen.size + 1
                        } else selectedId = if (selectedId == id) null else id
                    }
                }
            ) {
                drawSituation(
                    scene,
                    SceneFrame(progress.value, time + floor(progress.value), selectedId, showPaths && !exercise, chosen.toMap(), verdictColors),
                )
            }
            // step caption
            val stepIdx = (progress.value - 0.001f).toInt().coerceIn(0, (scene.stepsAr.size - 1).coerceAtLeast(0))
            val caption = when {
                exercise -> "اضغط على المركبات حسب ترتيب مرورها (1، 2، 3…)"
                progress.value > 0f && scene.stepsAr.isNotEmpty() -> "${stepIdx + 1}. ${scene.stepsAr[stepIdx]}"
                else -> null
            }
            if (caption != null) {
                Text(
                    caption, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color(0xE00B1526)).padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            // tapped vehicle info
            selectedId?.let { id ->
                scene.vehicles.firstOrNull { it.id == id }?.let { v ->
                    Text(
                        "${v.label}: ${v.intentAr}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xE01D4ED8)).padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (selectedId == null && !exercise && progress.value == 0f) {
                Row(
                    Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xB30B1526)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.TouchApp, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اضغط على مركبة", color = Color.White, fontSize = 10.5.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (steps > 0) {
                DzChip(if (progress.value >= steps) "إعادة التشغيل" else "تشغيل", selected = true, icon = if (progress.value >= steps) Icons.Filled.Refresh else Icons.Filled.PlayArrow) {
                    exercise = false; play(progress.value >= steps)
                }
                DzChip("خطوة", selected = false, icon = Icons.Filled.SkipNext) { exercise = false; step() }
            }
            DzChip("الاتجاهات", selected = showPaths, icon = Icons.Filled.Route) { showPaths = !showPaths }
        }
        if (scene.priorityOrder.size >= 2) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DzChip("تمرين: من يمر أولاً؟", selected = exercise, icon = Icons.Filled.SwapVert) {
                    playJob?.cancel()
                    scope.launch { progress.snapTo(0f) }
                    exercise = !exercise; chosen.clear(); verdict = null; selectedId = null
                }
                if (exercise && chosen.size == scene.priorityCandidates.size && verdict == null) {
                    Spacer(Modifier.width(6.dp))
                    DzChip("تحقق", selected = true, icon = Icons.Filled.CheckCircle) {
                        val seq = chosen.entries.sortedBy { it.value }.map { it.key }
                        val groupOf = { id: String -> scene.priorityOrder.indexOfFirst { id in it } }
                        verdict = seq.zipWithNext().all { (a, b) -> groupOf(a) <= groupOf(b) }
                    }
                }
            }
            AnimatedVisibility(exercise && verdict != null) {
                val ok = verdict == true
                Row(
                    Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background((if (ok) DzColors.Success else DzColors.Danger).copy(alpha = 0.12f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Close, null, tint = if (ok) DzColors.Success else DzColors.Danger)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (ok) "ترتيب صحيح! شاهد الحركة لتثبيت القاعدة." else "الترتيب غير صحيح. شغّل الحركة لمشاهدة الترتيب الصحيح.",
                        color = cs.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f),
                    )
                    Text("تشغيل", color = cs.primary, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { exercise = false; play(true) }.padding(6.dp))
                }
            }
        }
    }
}
