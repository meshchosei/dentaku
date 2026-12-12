package de.ahgh.dentaku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.DrawerState
import de.ahgh.dentaku.CalculatorController
import de.ahgh.dentaku.settings.AppSettings
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.ahgh.dentaku.engine.CalcState
import de.ahgh.dentaku.engine.Key
import de.ahgh.dentaku.engine.TapeLine
import java.math.BigDecimal

private val KeyShape: Shape = RoundedCornerShape(3.dp)
private val Gap = 6.dp
/**
 * Komplette dentaku-Oberfläche – identisch auf Android und Linux-Desktop.
 * Plattformteile kommen von außen: [drawerState] (Android: Zurück-Taste), [onCopied] (Android: Toast) und
 * [onKeyFeedback] (Android: Haptik).
 */
@Composable
fun CalculatorUi(
    vm: CalculatorController,
    settings: AppSettings,
    dark: Boolean,
    drawerState: DrawerState,
    onCopied: (copied: Boolean) -> Unit = {},
    onKeyFeedback: () -> Unit = {},
    /**
     * Desktop: schlichter Menü-Button (≡) statt des farbigen Punktlogos in der Kopfzeile, weil die Fenster-
     * Titelleiste das Logo schon als Icon zeigt. Android behält das Logo (Standard `false`).
     */
    menuButton: Boolean = false,
    /** Android: Bluetooth-Bon-Drucker (Symbol in der Kopfzeile). `null` = kein Drucker-Symbol (Desktop). */
    printer: PrinterUi? = null,
) {
    val state by vm.state.collectAsState()
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    // Papierfarbe: Standard passend zum Hell-/Dunkelmodus, Doppeltipp schaltet um (wird gemerkt)
    val cream = settings.isPaperCream(dark)

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,   // Wisch vom linken Rand öffnet das Menü
        drawerContent = {
            AppDrawer(
                settings = settings,
                dark = dark,
                onThemeMode = vm::setThemeMode,
                onSound = vm::setSoundOn,
                onPalette = vm::setPalette,
                onDecimals = vm::setDecimals,
                onRounding = vm::setRounding,
                onClose = { scope.launch { drawerState.close() } },
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(p.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            HeaderBar(
                dark = dark,
                menuButton = menuButton,
                onLogo = { scope.launch { if (drawerState.isOpen) drawerState.close() else drawerState.open() } },
                onCopy = {
                    val text = vm.tapeText()
                    if (text.isNotEmpty()) clipboard.setText(AnnotatedString(text))
                    onCopied(text.isNotEmpty())
                },
                onCut = vm::clearTape,
                onFeed = vm::feedPaper,
                printer = printer,
            )
            TapePanel(
                state = state,
                paper = if (cream) CreamPaper else DarkPaper,
                onTogglePaper = { vm.togglePaper(dark) },
                onFeed = vm::feedPaper,
                showHint = settings.showTapeHint(state.tape.isEmpty()),
                onTake = { vm.press(Key.Take(it)) },
                status = printer?.status,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.40f)
            )
            Spacer(Modifier.height(10.dp))
            Display(
                state,
                green = settings.displayGreen,
                onToggleGreen = vm::toggleDisplayGreen,
                modifier = Modifier.fillMaxWidth().height(80.dp)
            )
            Spacer(Modifier.height(10.dp))
            Keypad(onKey = { onKeyFeedback(); vm.press(it) }, modifier = Modifier.fillMaxWidth().weight(1f))
        }
    }
}

/** Kompakte Kopfzeile: verkleinertes Titel-Signet links (öffnet das Menü), rechts Vorschub, Kopieren, Schere. */
@Composable
private fun HeaderBar(
    dark: Boolean, menuButton: Boolean,
    onLogo: () -> Unit, onCopy: () -> Unit, onCut: () -> Unit, onFeed: () -> Unit,
    printer: PrinterUi?,
) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (menuButton) MenuButton(onLogo)
        // Titel-Signet aus dem Menü-Kopf, proportional verkleinert; Tipp öffnet das Menü
        TitleSignet(
            dark, SignetSize.TopBar,
            Modifier
                .clip(KeyShape)
                .clickable(role = Role.Button, onClickLabel = "Open menu", onClick = onLogo)
                .padding(vertical = 2.dp, horizontal = 2.dp),
            showLogo = !menuButton,
        )
        Spacer(Modifier.weight(1f))
        if (printer != null) {
            PrinterAction(printer)
            Spacer(Modifier.width(2.dp))
        }
        IconAction(Icons.Filled.ArrowUpward, "Feed paper", onFeed)
        Spacer(Modifier.width(2.dp))
        IconAction(Icons.Outlined.ContentCopy, "Copy tape", onCopy)
        Spacer(Modifier.width(2.dp))
        IconAction(Icons.Filled.ContentCut, "Cut tape", onCut)
    }
}

// ---------------- Papierbon ----------------

@Composable
private fun TapePanel(
    state: CalcState,
    paper: TapePaper,
    onTogglePaper: () -> Unit,
    onTake: (BigDecimal) -> Unit,
    onFeed: () -> Unit,
    showHint: Boolean,
    status: String? = null,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    // Wisch-Vorschub: Überzug nach oben am Bon-Ende schiebt Papier vor
    val density = LocalDensity.current
    val currentOnFeed by rememberUpdatedState(onFeed)
    val feedScroll = remember(density) {
        val gesture = FeedGesture(thresholdPx = with(density) { FEED_SWIPE_DISTANCE.toPx() })
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Wisch (Touch) und Mausrad/Touchpad (Desktop); nach kurzer Pause beginnt eine neue Geste
                if (source == NestedScrollSource.Drag || source == NestedScrollSource.Wheel) {
                    repeat(gesture.onOverscroll(available.y, nowMs = System.currentTimeMillis())) { currentOnFeed() }
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity { gesture.reset(); return Velocity.Zero }
        }
    }
    LaunchedEffect(state.tape.size) {
        if (state.tape.isNotEmpty()) listState.animateScrollToItem(state.tape.lastIndex)
    }
    Column(
        modifier.pointerInput(onTogglePaper) { detectTapGestures(onDoubleTap = { onTogglePaper() }) }
    ) {
        TearEdge(paper.paper, Modifier.fillMaxWidth().height(8.dp))
        Box(Modifier.fillMaxSize().background(paper.paper)) {
            // Einmaliger Start-Hinweis (verschwindet nach dem ersten Doppeltipp für immer)
            if (showHint) {
                Text(
                    TAPE_HINT,
                    color = paper.muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().nestedScroll(feedScroll),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                itemsIndexed(state.tape) { _, line -> TapeRow(line, paper, onTake, onTogglePaper) }
            }
            // Kurze Druck-Statusmeldung, dezent am unteren Bon-Rand
            if (status != null) {
                Text(
                    status,
                    color = paper.muted, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(paper.paper)
                        .padding(vertical = 6.dp)
                )
            }
        }
    }
}

/** Schlichter Bauhaus-Menü-Button: drei einfarbige, eckige Linien (≡) in Schriftfarbe. */
@Composable
private fun MenuButton(onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(40.dp)
            .clip(KeyShape)
            .clickable(role = Role.Button, onClickLabel = "Menu", onClick = onClick)
            .semantics { contentDescription = "Menu" },
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { Box(Modifier.width(20.dp).height(2.dp).background(p.ink)) }
        }
    }
}

@Composable
private fun IconAction(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(44.dp)
            .clip(KeyShape)
            .clickable(role = Role.Button, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = p.ink, modifier = Modifier.size(22.dp))
    }
}

/**
 * Bon-Drucker in der Kopfzeile (nur Android). Tipp: Drucker wählen bzw. Bon drucken, langer Druck: Drucker-Menü.
 * [busy] dimmt das Symbol während des Drucks.
 */
@Immutable
class PrinterUi(
    val onPrint: () -> Unit,
    val onSettings: () -> Unit,
    val busy: Boolean = false,
    val status: String? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PrinterAction(printer: PrinterUi) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(44.dp)
            .clip(KeyShape)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = "Print tape",
                onLongClickLabel = "Printer settings",
                onLongClick = printer.onSettings,
                onClick = printer.onPrint,
            ),
        contentAlignment = Alignment.Center
    ) {
        PrinterIcon(p.ink.copy(alpha = if (printer.busy) 0.28f else 1f), Modifier.size(22.dp))
    }
}

/** Drucker im Bauhaus-Linienstil: Papierfach, Gehäuse, ausgegebener Bon mit zwei Zeilen. */
@Composable
fun PrinterIcon(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val w = 1.8f * u
        fun l(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), strokeWidth = w, cap = StrokeCap.Square)
        // Papierfach oben
        l(7f, 3f, 17f, 3f); l(7f, 3f, 7f, 8f); l(17f, 3f, 17f, 8f)
        // Gehäuse (unten offen, dort tritt der Bon aus)
        l(3f, 8f, 21f, 8f); l(3f, 8f, 3f, 17f); l(21f, 8f, 21f, 17f)
        l(3f, 17f, 7f, 17f); l(17f, 17f, 21f, 17f)
        // Bon
        l(7f, 13f, 7f, 21f); l(17f, 13f, 17f, 21f); l(7f, 21f, 17f, 21f); l(7f, 13f, 17f, 13f)
        l(9.5f, 16f, 14.5f, 16f); l(9.5f, 18.5f, 14.5f, 18.5f)
        // Betriebspunkt
        drawCircle(color, 1.1f * u, Offset(18f * u, 10.8f * u))
    }
}

/** Gezackte Abrisskante oben am Papierstreifen. */
@Composable
private fun TearEdge(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val tooth = 8.dp.toPx()
        val path = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            var up = true
            while (x < size.width) {
                x += tooth / 2
                lineTo(x.coerceAtMost(size.width), if (up) 0f else size.height)
                up = !up
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, color)
    }
}

/** Klassisches VFD-/Matrix-Grün der Punktmatrix (Doppeltipp aufs Display). */
const val VFD_GREEN = 0xFF00E676

/** Zugstrecke für einen Wisch-Vorschub. */
private val FEED_SWIPE_DISTANCE = 56.dp

/** Text des einmaligen Start-Hinweises auf dem leeren Bon. */
const val TAPE_HINT = "Double-tap tape to switch paper color"

private val TapeFont = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 18.sp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TapeRow(line: TapeLine, paper: TapePaper, onTake: (BigDecimal) -> Unit, onTogglePaper: () -> Unit) {
    val weight = if (line.isResult) FontWeight.Bold else FontWeight.Normal
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (line.isResult) Modifier.padding(top = 4.dp).drawBehind {
                    drawLine(paper.ink, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.5.dp.toPx())
                } else Modifier
            )
            .padding(vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val red = TapeStyle.isRedLine(line)
            val lineInk = TapeStyle.lineColor(line, paper.ink, paper.negative)
            Text(line.symbol, style = TapeFont, color = lineInk, fontWeight = weight, modifier = Modifier.width(40.dp))
            // Rote Zeile (negativ, Subtraktion, Fehler): komplett rot – inkl. Vorzeichen
            val num = TapeStyle.numberText(line.value, line.error, paper.ink, paper.negative, forceRed = red, fixed = line.valueMode)
            Text(
                num, style = TapeFont, fontWeight = weight, textAlign = TextAlign.End, maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .then(line.value?.let { v ->
                        // Einzeltipp übernimmt den Wert, Doppeltipp schaltet (wie überall auf dem Bon) das Papier um
                        Modifier
                            .combinedClickable(onClickLabel = "Wert übernehmen", onDoubleClick = onTogglePaper) { onTake(v) }
                            .semantics { contentDescription = "$num – antippen übernimmt den Wert" }
                    } ?: Modifier)
            )
            Text(if (line.percent) "%" else "", style = TapeFont, color = lineInk, textAlign = TextAlign.End, modifier = Modifier.width(28.dp))
        }
        line.extra?.let { ex ->
            Text(
                TapeStyle.numberText(ex, null, paper.muted, paper.negative, bracket = true, forceRed = TapeStyle.isRedLine(line), fixed = line.extraMode),
                style = TapeFont.copy(fontSize = 15.sp),
                textAlign = TextAlign.End, maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 28.dp)
                    .combinedClickable(onClickLabel = "Wert übernehmen", onDoubleClick = onTogglePaper) { onTake(ex) }
            )
        }
    }
}

// ---------------- Anzeige ----------------

@Composable
private fun Display(state: CalcState, green: Boolean, onToggleGreen: () -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val text = state.displayText
    // Doppeltipp schaltet die Leuchtpunkte auf klassisches VFD-/Matrix-Grün und zurück
    val dotInk = if (green) Color(VFD_GREEN) else p.displayInk
    val off = dotInk.copy(alpha = 0.07f)
    Row(
        modifier
            .background(p.display, RectangleShape)
            .pointerInput(onToggleGreen) { detectTapGestures(onDoubleTap = { onToggleGreen() }) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append("Anzeige ").append(text)
                    if (state.memoryActive) append(", Speicher belegt")
                    state.op?.let { append(", Rechenart ").append(it.symbol) }
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Kleine Matrix-Anzeigen links: Speicher (M) und aktives Rechenzeichen
        Column(Modifier.width(20.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DotMatrixText(if (state.memoryActive) "M" else " ", dotInk, off, Modifier.fillMaxWidth().weight(1f))
            DotMatrixText(state.op?.symbol ?: " ", dotInk, off, Modifier.fillMaxWidth().weight(1f))
        }
        Spacer(Modifier.width(12.dp))
        DotMatrixText(
            text,
            onColor = if (state.error != null) p.accent else dotInk,
            offColor = off,
            minCells = 10,
            modifier = Modifier.weight(1f).fillMaxHeight()
        )
    }
}

// ---------------- Tastatur (gleichmäßiges 5-Spalten-Raster, siehe KeypadLayout) ----------------

@Composable
private fun Keypad(onKey: (Key) -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap)) {
        KeypadLayout.rows.forEach { row ->
            Row(Modifier.fillMaxWidth().weight(row.height), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                row.keys.forEach { spec -> KeyButton(spec, onKey, Modifier.weight(spec.span).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun KeyButton(spec: KeySpec, onKey: (Key) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val (bg, fg) = when (spec.kind) {
        KeyKind.DIGIT -> p.digitKey to p.digitInk
        KeyKind.FUNC, KeyKind.MEM -> p.funcKey to p.funcInk
        KeyKind.OP -> p.opKey to p.opInk
        KeyKind.EQUALS -> p.equalsKey to p.equalsInk
        KeyKind.CLEAR -> p.clearKey to p.clearInk
    }
    val label = spec.label
    val fontSize = when (spec.kind) {
        KeyKind.DIGIT -> if (label.length > 1) 24.sp else 30.sp
        KeyKind.OP -> 32.sp
        KeyKind.EQUALS -> 32.sp
        KeyKind.MEM -> 17.sp
        KeyKind.CLEAR -> 24.sp
        KeyKind.FUNC -> if (label.length > 2) 19.sp else 24.sp
    }
    Box(
        modifier
            .clip(KeyShape)
            .background(bg)
            .clickable(role = Role.Button) { onKey(spec.key) }
            .semantics { contentDescription = spec.desc },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = fontSize, fontWeight = if (spec.kind == KeyKind.DIGIT) FontWeight.Normal else FontWeight.Medium)
    }
}
