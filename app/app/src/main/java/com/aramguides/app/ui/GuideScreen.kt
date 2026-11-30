package com.aramguides.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aramguides.app.pack.Champion
import com.aramguides.app.pack.Guide
import com.aramguides.app.pack.LoadedPack
import kotlinx.coroutines.launch

private val TABS = listOf("Покупка", "Умения", "Советы")
private val TIP_TITLES = listOf(
    "early" to "Начало игры (до 6 уровня)",
    "mid" to "Середина игры (после 6 уровня)",
    "late" to "Конец игры",
    "combos" to "Продвинутые комбинации",
    "mistakes" to "Позиционирование и типичные ошибки",
    "versus" to "Против разных составов",
)
private val BODY = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = Palette.body)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(pack: LoadedPack, championId: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val champ = pack.championsById[championId] ?: return
    val guide = pack.data.guides[championId] ?: return
    val abilityIcons = remember(champ) { champ.abilities.orEmpty().mapValues { it.value.icon } }
    var sheetItem by rememberSaveable { mutableStateOf<Int?>(null) }
    var sheetAbility by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetSpell by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        Header(pack, champ, guide, onBack, onSpell = { sheetSpell = it })

        val pager = rememberPagerState { TABS.size }
        val scope = rememberCoroutineScope()
        TabRow(
            selectedTabIndex = pager.currentPage,
            containerColor = Palette.bg,
            contentColor = Palette.on,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(positions[pager.currentPage]),
                    color = Palette.primary,
                )
            },
        ) {
            TABS.forEachIndexed { i, title ->
                Tab(
                    selected = pager.currentPage == i,
                    onClick = { scope.launch { pager.scrollToPage(i) } },
                    text = { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                    selectedContentColor = Palette.primary,
                    unselectedContentColor = Palette.muted,
                )
            }
        }
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 2,
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Top,
        ) { page ->
            when (page) {
                0 -> BuyTab(pack, guide, onItem = { sheetItem = it })
                1 -> AbilitiesTab(pack, champ, guide, abilityIcons, onAbility = { sheetAbility = it })
                else -> TipsTab(pack, guide, abilityIcons)
            }
        }
    }

    // The skill-order badges open the ability's text here, so W or E is one tap away instead of a scroll past the others.
    sheetAbility?.let { key ->
        InfoSheet(
            onDismiss = { sheetAbility = null },
            icon = { AbilityBadge(pack, abilityIcons[key], key, Modifier.size(48.dp), letter = true) },
            title = champ.abilities?.get(key)?.name ?: abilityLetter(key),
        ) {
            guide.abilities[key]?.let {
                Spacer(Modifier.height(12.dp))
                Paragraphs(it, pack, abilityIcons)
            }
        }
    }

    sheetItem?.let { id ->
        val item = pack.data.items[id.toString()]
        InfoSheet(
            onDismiss = { sheetItem = null },
            icon = { PackIcon(pack, item?.icon, Modifier.size(48.dp), RoundedCornerShape(10.dp)) },
            title = item?.name ?: "Предмет $id",
            subtitle = item?.let { "${it.price} золота" },
        ) {
            if (item != null) {
                Spacer(Modifier.height(12.dp))
                if (item.removed) {
                    Text("Нет в патче ${pack.data.patch} — в магазине не найти", color = Palette.gone, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                }
                Text(boldMarked(item.description), style = BODY)
            }
        }
    }

    sheetSpell?.let { id ->
        val spell = pack.data.spells[id]
        InfoSheet(
            onDismiss = { sheetSpell = null },
            icon = { PackIcon(pack, spell?.icon, Modifier.size(48.dp), RoundedCornerShape(10.dp)) },
            title = spell?.name ?: id,
        ) {
            if (spell != null) {
                Spacer(Modifier.height(12.dp))
                Text(spell.description, style = BODY)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoSheet(
    onDismiss: () -> Unit,
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Palette.s1) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Palette.on, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    if (subtitle != null) Text(subtitle, color = Palette.change, fontSize = 13.sp)
                }
            }
            body()
        }
    }
}

@Composable
private fun Header(pack: LoadedPack, champ: Champion, guide: Guide, onBack: () -> Unit, onSpell: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
        PackIcon(pack, champ.icon, Modifier.size(40.dp), CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // Shrinks instead of clipping: at 360 dp and font scale 1.3 «Хеймердингер» and «Мисс Фортуна» do not fit at 18 sp.
            BasicText(
                champ.name,
                style = TextStyle(color = Palette.on, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 18.sp, stepSize = 0.5.sp),
            )
            // Two lines: at 360 dp with large fonts the spell icons leave room for only part of «Поддержка · Стрелок».
            Text(champ.roles, color = Palette.muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            if (guide.patch != pack.data.patch) {
                Text("Гайд для ${guide.patch}, сейчас ${pack.data.patch}", color = Palette.change, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        guide.spells.forEachIndexed { i, id ->
            val spell = pack.data.spells[id]
            if (i > 0) Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSpell(id) }
                    .semantics { contentDescription = spell?.name ?: id },
            ) {
                PackIcon(pack, spell?.icon, Modifier.size(40.dp), RoundedCornerShape(8.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), color = Palette.faint, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = modifier)
}

@Composable
private fun Group(label: String, content: @Composable RowScope.() -> Unit) {
    Column {
        SectionLabel(label)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun BuyTab(pack: LoadedPack, guide: Guide, onItem: (Int) -> Unit) {
    var sel by rememberSaveable { mutableStateOf(guide.builds.first().key) }
    val build = guide.builds.firstOrNull { it.key == sel } ?: guide.builds.first()
    LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Group("Старт") {
                    guide.start.forEach { s ->
                        val item = pack.data.items[s.item.toString()]
                        val name = item?.name ?: s.item.toString()
                        Box(Modifier.clickable { onItem(s.item) }.semantics { contentDescription = if (s.count > 1) "$name, ${s.count} шт." else name }) {
                            PackIcon(pack, item?.icon, Modifier.size(40.dp), RoundedCornerShape(8.dp))
                            if (s.count > 1) {
                                Text(
                                    "×${s.count}",
                                    color = Palette.on,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Palette.canvas.copy(alpha = 0.85f))
                                        .padding(horizontal = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            VariantGrid(pack, guide, build.key, onSelect = { sel = it })
        }
        item {
            // Two lines at least keep the build list in place while chips are compared; a larger
            // system font may need a third, and the hint is shown nowhere else, so it is not cut.
            Text(
                build.`when`,
                color = Palette.muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                minLines = 2,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        item {
            SectionLabel("Сборка", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
        }
        itemsIndexed(build.items) { i, slot ->
            val item = pack.data.items[slot.item.toString()]
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onItem(slot.item) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = Palette.faint, fontSize = 14.sp, modifier = Modifier.width(20.dp))
                PackIcon(pack, item?.icon, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item?.name ?: "Предмет ${slot.item}", color = Palette.on, fontSize = 15.sp)
                    SlotMark(pack, slot.replaced, slot.usually, i + 1, item?.removed == true)
                }
            }
        }
    }
}

private val VARIANT = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, hyphens = Hyphens.None)
private val VARIANT_GAP = 8.dp
private val VARIANT_PAD = 4.dp

/**
 * Build variants as equal buttons, three per row. Names wrap at spaces; when the longest word of a variant name does not
 * fit a cell (large system font) the grid drops a column rather than break the word or shrink the text. The word is taken
 * over every guide in the pack, so the grid keeps one shape from guide to guide.
 */
@Composable
private fun VariantGrid(pack: LoadedPack, guide: Guide, selected: String, onSelect: (String) -> Unit) {
    val measurer = rememberTextMeasurer()
    val widest = remember(pack, measurer) {
        pack.data.guides.values.asSequence().flatMap { g -> g.builds.asSequence() }.map { it.name }.distinct()
            .flatMap { it.split(' ') }.maxOfOrNull { measurer.measure(it, VARIANT.copy(fontWeight = FontWeight.Medium)).size.width } ?: 0
    }
    BoxWithConstraints(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).selectableGroup()) {
        val density = LocalDensity.current
        val columns = (3 downTo 1).first { n ->
            n == 1 || with(density) { ((maxWidth - VARIANT_GAP * (n - 1)) / n - VARIANT_PAD * 2 - 2.dp).toPx() } >= widest
        }
        Column(verticalArrangement = Arrangement.spacedBy(VARIANT_GAP)) {
            guide.builds.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(VARIANT_GAP)) {
                    row.forEach { b ->
                        val on = b.key == selected
                        Surface(
                            selected = on,
                            onClick = { onSelect(b.key) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (on) Palette.pcont else Palette.bg,
                            contentColor = if (on) Palette.onPcont else Palette.body,
                            border = if (on) null else BorderStroke(1.dp, Palette.line),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton },
                        ) {
                            Box(Modifier.padding(horizontal = VARIANT_PAD, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                Text(b.name, style = VARIANT, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SlotMark(pack: LoadedPack, replaced: Int?, usually: Int?, position: Int, removed: Boolean) {
    val style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    when {
        removed -> Text("нет в патче ${pack.data.patch} — в магазине не найти", style = style, color = Palette.gone)
        replaced != null -> {
            val was = pack.data.items[replaced.toString()]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("вместо ", style = style, color = Palette.change)
                PackIcon(pack, was?.icon, Modifier.size(16.dp), RoundedCornerShape(4.dp))
                Text(" ${was?.name ?: replaced}", style = style, color = Palette.change)
            }
        }
        usually != null && usually != position -> Text(
            if (position < usually) "↑ раньше, обычно $usually-й" else "↓ позже, обычно $usually-й",
            style = style,
            color = Palette.change,
        )
    }
}

@Composable
private fun AbilitiesTab(pack: LoadedPack, champ: Champion, guide: Guide, abilityIcons: Map<String, String>, onAbility: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "order") { SkillOrder(pack, champ, guide, abilityIcons, onAbility) }
        if (guide.combo.isNotEmpty()) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Palette.s1)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Комбо и главное", color = Palette.on, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    guide.combo.forEach { RichText(it, pack, abilityIcons, BODY) }
                }
            }
        }
        listOf("P", "Q", "W", "E", "R").forEach { key ->
            val text = guide.abilities[key] ?: return@forEach
            item(key = key) {
                // Text at full width under the name: a column beside the icon ran the two paragraphs to a dozen lines.
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AbilityBadge(pack, abilityIcons[key], key, Modifier.size(44.dp), letter = true)
                        Spacer(Modifier.width(12.dp))
                        Text(champ.abilities?.get(key)?.name ?: abilityLetter(key), color = Palette.on, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Paragraphs(text, pack, abilityIcons)
                }
            }
        }
    }
}

private val PARAGRAPH = Regex("\n\\s*\n")

/** Ability text comes as paragraphs split by a blank line; a gap reads better than an empty line of body text. */
@Composable
private fun Paragraphs(text: String, pack: LoadedPack, abilityIcons: Map<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text.split(PARAGRAPH).filter { it.isNotBlank() }.forEach { RichText(it.trim(), pack, abilityIcons, BODY) }
    }
}

@Composable
private fun SkillOrder(pack: LoadedPack, champ: Champion, guide: Guide, abilityIcons: Map<String, String>, onAbility: (String) -> Unit) {
    val sk = guide.skills
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (sk.mode) {
            "max", "turn" -> Group(if (sk.mode == "max") "Макс. прокачка" else "Прокачка по очереди") {
                sk.order.forEachIndexed { i, key ->
                    if (i > 0) Text("›", color = Palette.faint, fontSize = 16.sp)
                    AbilityBadge(
                        pack,
                        abilityIcons[key],
                        key,
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(22))
                            .clickable { onAbility(key) }
                            .semantics { contentDescription = champ.abilities?.get(key)?.name ?: abilityLetter(key) },
                        letter = true,
                    )
                }
            }
            else -> SectionLabel("Прокачка")
        }
        // Body style, not a muted footnote: a non-standard start lives here and overrides the order above it.
        val note = sk.note ?: if (sk.mode == "special") "Прокачка особая" else null
        if (note != null) RichText(note, pack, abilityIcons, BODY)
    }
}

@Composable
private fun TipsTab(pack: LoadedPack, guide: Guide, abilityIcons: Map<String, String>) {
    LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), contentPadding = PaddingValues(16.dp)) {
        tipSections(pack, guide, abilityIcons)
    }
}

private fun LazyListScope.tipSections(pack: LoadedPack, guide: Guide, abilityIcons: Map<String, String>) {
    TIP_TITLES.forEach { (key, title) ->
        val section = guide.tips[key]?.takeIf { it.points.isNotEmpty() } ?: return@forEach
        item(key = key) {
            Column(Modifier.padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = Palette.on, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                section.intro?.let { RichText(it, pack, abilityIcons, BODY.copy(color = Palette.muted)) }
                section.points.forEach { point ->
                    Row {
                        Text("•", style = BODY, modifier = Modifier.width(16.dp))
                        RichText(point, pack, abilityIcons, BODY, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
