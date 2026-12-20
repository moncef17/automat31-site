package dz.automat31.caisse

import android.app.DatePickerDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(File(filesDir, "caisse.json"))
        val prefs = getSharedPreferences("caisse", MODE_PRIVATE)
        setContent { App(store, prefs) }
    }
}

// ---------------- couleurs ----------------
data class Pal(
    val bg: Color, val card: Color, val card2: Color, val ink: Color,
    val mu: Color, val bd: Color, val gr: Color, val rd: Color
)
val Y = Color(0xFFFFC21A)
val YK = Color(0xFF121214)
val DarkPal = Pal(Color(0xFF0D0D0F), Color(0xFF18181C), Color(0xFF222227), Color(0xFFF3F3F1), Color(0xFF9A9AA2), Color(0xFF2A2A30), Color(0xFF3DDC84), Color(0xFFFF6B6B))
val LightPal = Pal(Color(0xFFF3F3F0), Color(0xFFFFFFFF), Color(0xFFEDEDE8), Color(0xFF121214), Color(0xFF6B6B70), Color(0xFFE2E2DC), Color(0xFF16803C), Color(0xFFC62828))
val LocalPal = staticCompositionLocalOf { DarkPal }

// ---------------- formats ----------------
object Fmt {
    var unitM = true
    private fun unit() = if (unitM) Tr("mil") else Tr("da")
    private fun num(v: Double) = if (unitM) millions(v) else grp(v)
    fun fm(da: Double) = Tr.iso(num(da)) + " " + unit()
    fun sgn(v: Double): String {
        val s = if (v > 0.5) "+" else if (v < -0.5) "−" else ""
        return Tr.iso(s + num(abs(v))) + " " + unit()
    }
    fun eur(v: Double) = Tr.iso(grp(v)) + " €"
    fun fd(s: String): String {
        if (s.isEmpty()) return Tr("dateQ")
        val p = s.split("-")
        return if (p.size == 3) Tr.iso(p[2] + "/" + p[1] + "/" + p[0]) else s
    }
    fun month(s: String): String {
        val d = parseDate(if (s.length >= 7) s.substring(0, 7) + "-01" else "") ?: return Tr("noDate")
        val loc = if (Tr.ar) Locale("ar") else Locale.FRENCH
        return d.month.getDisplayName(TextStyle.FULL_STANDALONE, loc).replaceFirstChar { it.uppercase() } + " " + d.year
    }
    fun rateTxt(r: Double) = if (r == r.roundToLong().toDouble()) r.roundToLong().toString() else r.toString().replace('.', ',')
    fun inM(da: Double) = millions(da).replace("\u00A0", "")
}

// ---------------- feuilles ----------------
sealed class Sheet {
    data class MoveS(val id: String? = null, val type: String = "depense", val car: String = "", val per: String = "", val ret: Sheet? = null) : Sheet()
    data class CarEdit(val id: String? = null, val ret: Sheet? = null) : Sheet()
    data class PerEdit(val id: String? = null, val ret: Sheet? = null) : Sheet()
    data class CarView(val id: String) : Sheet()
    data class PerView(val id: String) : Sheet()
    data object Adj : Sheet()
}

val FORM_TYPES = listOf("achat", "frais", "vente", "location", "part", "depense", "gain", "donne", "recu", "doit", "dois", "depart", "histo")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(store: Store, prefs: SharedPreferences) {
    val ctx = LocalContext.current
    val sysDark = isSystemInDarkTheme()
    var lang by remember { mutableStateOf(prefs.getString("lang", "fr") ?: "fr") }
    var theme by remember { mutableStateOf(prefs.getString("theme", "") ?: "") }
    var unitM by remember { mutableStateOf((prefs.getString("unit", "M") ?: "M") != "DA") }
    var lastBk by remember { mutableStateOf(prefs.getString("lastbk", "") ?: "") }
    val dark = if (theme.isEmpty()) sysDark else theme == "dark"
    Tr.ar = lang == "ar"; Fmt.unitM = unitM
    val pal = if (dark) DarkPal else LightPal
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    fun toast(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show()

    val exportL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) try {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.backupJson().toByteArray()) }
            lastBk = today(); prefs.edit().putString("lastbk", lastBk).apply(); toast(Tr("bkDone"))
        } catch (e: Exception) { toast(Tr("bkBad")) }
    }
    val importL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            val txt = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            val n = store.merge(JSONObject(txt)); store.save(); toast(Tr.bkImported(n))
        } catch (e: Exception) { toast(Tr("bkBad")) }
    }

    val scheme = if (dark) darkColorScheme(primary = Y, onPrimary = YK, background = pal.bg, surface = pal.card, onSurface = pal.ink, onBackground = pal.ink, surfaceVariant = pal.card2, outline = pal.bd, surfaceContainerLow = pal.bg)
    else lightColorScheme(primary = Y, onPrimary = YK, background = pal.bg, surface = pal.card, onSurface = pal.ink, onBackground = pal.ink, surfaceVariant = pal.card2, outline = pal.bd, surfaceContainerLow = pal.bg)

    CompositionLocalProvider(LocalPal provides pal, LocalLayoutDirection provides if (Tr.ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = scheme) {
            key(lang, unitM, dark) {
                Scaffold(
                    containerColor = pal.bg,
                    topBar = {
                        TopBar(store,
                            unitM = unitM, onUnit = { unitM = it; prefs.edit().putString("unit", if (it) "M" else "DA").apply() },
                            onLang = { lang = if (lang == "ar") "fr" else "ar"; prefs.edit().putString("lang", lang).apply() },
                            dark = dark, onTheme = { theme = if (dark) "light" else "dark"; prefs.edit().putString("theme", theme).apply() })
                    },
                    bottomBar = { BottomNav(tab) { tab = it } },
                    floatingActionButton = {
                        FloatingActionButton(onClick = { sheet = Sheet.MoveS() }, containerColor = Y, contentColor = YK, shape = RoundedCornerShape(18.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = Tr("newMove"))
                        }
                    },
                    floatingActionButtonPosition = FabPosition.Center
                ) { pad ->
                    Box(Modifier.padding(pad).fillMaxSize()) {
                        when (tab) {
                            0 -> HomeScreen(store, lastBk, onSheet = { sheet = it }, onExport = { exportL.launch("caisse-am31-${today()}.json") }, onImport = { importL.launch(arrayOf("application/json", "text/plain", "*/*")) })
                            1 -> CarsScreen(store) { sheet = it }
                            2 -> PeopleScreen(store) { sheet = it }
                            else -> JournalScreen(store) { sheet = it }
                        }
                    }
                }
                sheet?.let { s ->
                    val close: (Sheet?) -> Unit = { sheet = it }
                    ModalBottomSheet(
                        onDismissRequest = {
                            sheet = when (s) { is Sheet.MoveS -> s.ret; is Sheet.CarEdit -> s.ret; is Sheet.PerEdit -> s.ret; else -> null }
                        },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = pal.bg
                    ) {
                        key(s) {
                            when (s) {
                                is Sheet.MoveS -> MoveSheet(store, s, close, ::toast)
                                is Sheet.CarEdit -> CarSheet(store, s, close, ::toast)
                                is Sheet.PerEdit -> PerSheet(store, s, close, ::toast)
                                is Sheet.CarView -> CarViewSheet(store, s.id, close)
                                is Sheet.PerView -> PerViewSheet(store, s.id, close)
                                Sheet.Adj -> AdjSheet(store, close, ::toast)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- barre du haut / bas ----------------
@Composable
fun TopBar(store: Store, unitM: Boolean, onUnit: (Boolean) -> Unit, onLang: () -> Unit, dark: Boolean, onTheme: () -> Unit) {
    val p = LocalPal.current
    Column {
        Row(Modifier.fillMaxWidth().background(p.bg).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Y), contentAlignment = Alignment.Center) {
                Text("31", color = YK, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(Tr("app"), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.ink)
                Text(Tr.upToDate(store.moves.size), fontSize = 12.sp, color = p.mu, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Seg(listOf("M" to Tr("uM"), "DA" to Tr("uDA")), if (unitM) "M" else "DA") { onUnit(it == "M") }
            Spacer(Modifier.width(6.dp))
            SmallBtn(if (Tr.ar) "FR" else "ع", onLang)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(p.card2).clickable { onTheme() }, contentAlignment = Alignment.Center) {
                Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null, tint = p.ink, modifier = Modifier.size(19.dp))
            }
        }
        HorizontalDivider(color = p.bd)
    }
}

@Composable
fun SmallBtn(t: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(p.card2).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(t, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = p.ink)
    }
}

@Composable
fun BottomNav(tab: Int, onTab: (Int) -> Unit) {
    val p = LocalPal.current
    NavigationBar(containerColor = p.card) {
        val items = listOf(Triple(Icons.Filled.Home, "navHome", 0), Triple(Icons.Filled.DirectionsCar, "navCars", 1), Triple(Icons.Filled.People, "navPeople", 2), Triple(Icons.AutoMirrored.Filled.List, "navJournal", 3))
        items.forEachIndexed { i, (ic, k, t) ->
            if (i == 2) Spacer(Modifier.weight(0.7f))
            NavigationBarItem(selected = tab == t, onClick = { onTab(t) }, icon = { Icon(ic, null) }, label = { Text(Tr(k), fontSize = 11.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = YK, indicatorColor = Y, selectedTextColor = p.ink, unselectedIconColor = p.mu, unselectedTextColor = p.mu))
        }
    }
}

// ---------------- petits composants ----------------
@Composable
fun Seg(opts: List<Pair<String, String>>, value: String, onChange: (String) -> Unit) {
    val p = LocalPal.current
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(p.card2).padding(3.dp)) {
        opts.forEach { (k, l) ->
            val on = k == value
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) p.card else Color.Transparent).clickable { onChange(k) }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(l, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (on) p.ink else p.mu)
            }
        }
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(if (on) p.ink else p.card).border(1.dp, if (on) p.ink else p.bd, RoundedCornerShape(999.dp)).clickable { onClick() }.padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) p.bg else p.ink)
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(p.card).border(1.dp, p.bd, RoundedCornerShape(16.dp)), content = content)
}

@Composable
fun Tile(label: String, value: String, sub: String = "", color: Color? = null, modifier: Modifier = Modifier, big: Boolean = false) {
    val p = LocalPal.current
    Card(modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, fontSize = 13.sp, color = p.mu, fontWeight = FontWeight.SemiBold)
            Text(value, fontSize = if (big) 30.sp else 22.sp, fontWeight = FontWeight.ExtraBold, color = color ?: p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, fontSize = 12.sp, color = p.mu, lineHeight = 15.sp)
        }
    }
}

@Composable
fun TileRow(a: @Composable (Modifier) -> Unit, b: (@Composable (Modifier) -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        a(Modifier.weight(1f).fillMaxHeight())
        if (b != null) b(Modifier.weight(1f).fillMaxHeight()) else Spacer(Modifier.weight(1f))
    }
}

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, yellow: Boolean = false, danger: Boolean = false, small: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current
    val bg = when { yellow -> Y; danger -> Color.Transparent; else -> p.card2 }
    val fg = when { yellow -> YK; danger -> p.rd; small -> p.mu; else -> p.ink }
    Box(modifier.heightIn(min = if (small) 44.dp else 48.dp).clip(RoundedCornerShape(12.dp)).background(bg)
        .then(if (danger) Modifier.border(1.dp, p.rd, RoundedCornerShape(12.dp)) else Modifier)
        .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, color = fg, fontWeight = if (small) FontWeight.SemiBold else FontWeight.Bold, fontSize = if (small) 13.sp else 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionTitle(t: String) {
    Text(t, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LocalPal.current.mu, modifier = Modifier.padding(start = 2.dp, top = 22.dp, bottom = 8.dp))
}

@Composable
fun MoveRow(store: Store, m: Move, onClick: () -> Unit) {
    val p = LocalPal.current
    val t = TYPES[m.type]
    val car = store.cars[m.car]; val per = store.people[m.per]
    val who = listOfNotNull(car?.name, per?.name, m.note.ifEmpty { null }).joinToString(" · ").ifEmpty { "—" }
    val d = t?.d ?: 0
    val shown = if (m.cur == "EUR") Fmt.eur(m.amt) else if (d != 0) Fmt.sgn(d * m.amt) else Fmt.fm(m.amt)
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(p.card2), contentAlignment = Alignment.Center) {
            Text(t?.ic ?: "?", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = p.ink)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Tr("t_" + m.type), fontWeight = FontWeight.SemiBold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$who · ${Fmt.fd(m.date)}", fontSize = 13.sp, color = p.mu, maxLines = 2)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(shown, fontWeight = FontWeight.Bold, color = if (d > 0) p.gr else if (d < 0) p.rd else p.ink)
            if (m.eur > 0) Text(Tr.iso(grp(m.eur) + " € × " + Fmt.rateTxt(m.rate)), fontSize = 11.sp, color = p.mu)
        }
    }
}

@Composable
fun MoveList(store: Store, list: List<Move>, empty: String, onSheet: (Sheet) -> Unit, ret: Sheet? = null) {
    val p = LocalPal.current
    Card(Modifier.fillMaxWidth()) {
        if (list.isEmpty()) Text(empty, color = p.mu, modifier = Modifier.padding(16.dp))
        list.forEachIndexed { i, m ->
            if (i > 0) HorizontalDivider(color = p.bd)
            MoveRow(store, m) { onSheet(Sheet.MoveS(id = m.id, ret = ret)) }
        }
    }
}

val byDate = compareByDescending<Move> { it.date }.thenByDescending { it.created }

fun inPer(per: String, date: String): Boolean {
    if (per == "all") return true
    if (date.isEmpty()) return false
    val t = today()
    return if (per == "month") date.take(7) == t.take(7) else date.take(4) == t.take(4)
}

// ---------------- Accueil ----------------
@Composable
fun HomeScreen(store: Store, lastBk: String, onSheet: (Sheet) -> Unit, onExport: () -> Unit, onImport: () -> Unit) {
    val p = LocalPal.current
    var per by rememberSaveable { mutableStateOf("month") }
    val cash = store.cash()
    val eur = store.cash(eur = true)
    val rate = store.lastRate()
    val eurDa = if (rate > 0) eur * rate else 0.0
    var carsCost = 0.0; var carsN = 0
    store.cars.values.forEach { c -> val st = store.carStats(c.id); if (!st.sold) { carsCost += st.cost; carsN++ } }
    var owed = 0.0; var owedN = 0; var debt = 0.0; var debtN = 0
    store.people.values.forEach { pp -> val b = store.perBal(pp.id); if (b > 0) { owed += b; owedN++ } else if (b < 0) { debt -= b; debtN++ } }
    var sold = 0.0; var soldN = 0
    store.cars.values.forEach { c -> val st = store.carStats(c.id); if (st.sold && inPer(per, st.saleDate)) { sold += st.profit ?: 0.0; soldN++ } }
    var rent = 0.0; var rentN = 0; var exp = 0.0; var gain = 0.0
    store.moves.values.forEach { m ->
        if (m.cur == "EUR" || !inPer(per, m.date)) return@forEach
        when (m.type) { "location" -> { rent += m.amt; rentN++ }; "depense" -> exp += m.amt; "gain", "histo", "part" -> gain += m.amt }
    }
    val net = sold + rent + gain - exp
    val recent = store.moves.values.sortedWith(byDate).take(6)

    LazyColumn(contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Y).padding(18.dp)) {
                Text(Tr("cashL"), color = YK.copy(alpha = .75f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(Fmt.fm(cash), color = YK, fontWeight = FontWeight.ExtraBold, fontSize = if (Tr.ar) 36.sp else 42.sp, maxLines = 1)
                if (eur != 0.0) Text(Tr("euros") + " : " + Fmt.eur(eur) + (if (rate > 0) " ≈ " + Fmt.fm(eurDa) else ""), color = YK, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(Tr("outside") + " : " + Fmt.fm(carsCost + owed), color = YK, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (cash < 0) Text(Tr("negNote"), color = YK, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x1A000000)).padding(8.dp))
                Box(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x24000000)).clickable { onSheet(Sheet.Adj) }.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text(Tr("adjBtn"), color = YK, fontWeight = FontWeight.Bold)
                }
            }
            TileRow({ Tile(Tr("inCars"), Fmt.fm(carsCost), Tr.cars(carsN), modifier = it) }, { Tile(Tr("owedL"), Fmt.fm(owed), Tr.persons(owedN), p.gr, it) })
            TileRow({ Tile(Tr("debtL"), Fmt.fm(debt), Tr.persons(debtN), p.rd, it) }, { Tile(Tr("worthL"), Fmt.fm(cash + eurDa + carsCost + owed - debt), Tr("worthS"), modifier = it) })
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("month" to "pMonth", "year" to "pYear", "all" to "pAll").forEach { (k, l) -> Chip(Tr(l), per == k) { per = k } }
            }
            TileRow({ Tile(Tr("netL"), Fmt.sgn(net), if (gain != 0.0) Tr("ofGains") + Fmt.fm(gain) else Tr("netS"), if (net >= 0) p.gr else p.rd, it) },
                { Tile(Tr("soldL"), Fmt.sgn(sold), Tr.soldN(soldN), modifier = it) })
            TileRow({ Tile(Tr("rentL"), Fmt.fm(rent), Tr.rentN(rentN), modifier = it) }, { Tile(Tr("expL"), Fmt.fm(exp), Tr("expS"), p.rd, it) })
            SectionTitle(Tr("recentH"))
            MoveList(store, recent, Tr("emptyHome"), onSheet)
            SectionTitle(Tr("backupH"))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(if (lastBk.isNotEmpty()) Tr.bkLast(Fmt.fd(lastBk)) else Tr("bkNever"), fontSize = 14.sp, color = p.mu)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn(Tr("bkExp"), Modifier.weight(1f), yellow = true, onClick = onExport)
                        Btn(Tr("bkImp"), Modifier.weight(1f), onClick = onImport)
                    }
                }
            }
        }
    }
}

// ---------------- Voitures ----------------
@Composable
fun CarsScreen(store: Store, onSheet: (Sheet) -> Unit) {
    val p = LocalPal.current
    var f by rememberSaveable { mutableStateOf("stock") }
    val all = store.cars.values.map { it to store.carStats(it.id) }
    val list = all.filter { (_, st) -> f == "all" || (if (f == "sold") st.sold else !st.sold) }
        .sortedWith(compareBy<Pair<Car, CarStats>> { it.second.sold }.thenByDescending { it.second.saleDate.ifEmpty { it.second.buyDate } })
    val sold = all.map { it.second }.filter { it.sold }
    LazyColumn(contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp)) {
        item {
            Btn(Tr("addCar"), Modifier.fillMaxWidth(), yellow = true) { onSheet(Sheet.CarEdit()) }
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("stock" to "fStock", "sold" to "fSold", "all" to "fAll").forEach { (k, l) -> Chip(Tr(l), f == k) { f = k } }
            }
            if (f != "stock" && sold.isNotEmpty()) {
                val tot = sold.sumOf { it.profit ?: 0.0 }
                val ds = sold.mapNotNull { it.days }
                val avg = if (ds.isNotEmpty()) ds.average().roundToLong() else null
                TileRow({ Tile(Tr("soldL"), sold.size.toString(), modifier = it) }, { Tile(Tr("totProfit"), Fmt.sgn(tot), color = if (tot >= 0) p.gr else p.rd, modifier = it) })
                TileRow({ Tile(Tr("avgProfit"), Fmt.sgn(tot / sold.size), modifier = it) }, { Tile(Tr("avgDur"), avg?.let { a -> Tr.days(a) } ?: "—", modifier = it) })
                Spacer(Modifier.height(10.dp))
            }
            Card(Modifier.fillMaxWidth()) {
                if (list.isEmpty()) Text(Tr("noCars"), color = p.mu, modifier = Modifier.padding(16.dp))
                list.forEachIndexed { i, (c, st) ->
                    if (i > 0) HorizontalDivider(color = p.bd)
                    CarRow(c, st) { onSheet(Sheet.CarView(c.id)) }
                }
            }
        }
    }
}

@Composable
fun CarRow(c: Car, st: CarStats, onClick: () -> Unit) {
    val p = LocalPal.current
    val dur = st.days?.let { " · " + (if (st.sold) Tr("inDays") else Tr("since")) + Tr.days(it) } ?: ""
    val sub = (if (st.sold) Tr("soldOn") + Fmt.fd(st.saleDate) + " · " + Fmt.fm(st.sale)
    else if (c.shared) Tr("myShareW") + Fmt.fm(st.invest) + (if (c.total > 0) " / " + Fmt.fm(c.total) else "")
    else Tr("cost") + Fmt.fm(st.cost) + (if (c.ask > 0) " · " + Tr("shownAt") + Fmt.fm(c.ask) else "")) + dur
    val right: String; val col: Color; val lbl: String
    when {
        st.sold -> { right = Fmt.sgn(st.profit ?: 0.0); col = if ((st.profit ?: 0.0) >= 0) p.gr else p.rd; lbl = Tr("profitW") }
        c.shared -> { right = if (st.part > 0) Fmt.sgn(st.part) else ""; col = p.gr; lbl = Tr("gainsW") }
        c.ask > 0 && st.cost > 0 -> { val mg = c.ask - st.cost; right = Fmt.sgn(mg); col = if (mg >= 0) p.gr else p.rd; lbl = Tr("marginW") }
        else -> { right = ""; col = p.ink; lbl = "" }
    }
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(p.card2), contentAlignment = Alignment.Center) {
            Text(c.name.take(2).uppercase(), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = p.ink)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name + (if (c.year.isNotEmpty()) " " + c.year else ""), fontWeight = FontWeight.SemiBold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (c.shared) Tag(Tr("tagShared"), true)
                if (c.rent && !st.sold) Tag(Tr("tagRent"), true)
                if (st.sold) Tag(Tr("tagSold"), false)
            }
            Text(sub, fontSize = 13.sp, color = p.mu)
        }
        if (right.isNotEmpty()) Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
            Text(right, fontWeight = FontWeight.Bold, color = col)
            Text(lbl, fontSize = 11.sp, color = p.mu)
        }
    }
}

@Composable
fun Tag(t: String, yellow: Boolean) {
    val p = LocalPal.current
    Text(t, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (yellow) YK else p.mu,
        modifier = Modifier.padding(start = 4.dp).clip(RoundedCornerShape(6.dp)).background(if (yellow) Y else p.card2).padding(horizontal = 6.dp, vertical = 1.dp))
}

// ---------------- Personnes ----------------
@Composable
fun PeopleScreen(store: Store, onSheet: (Sheet) -> Unit) {
    val p = LocalPal.current
    val list = store.people.values.map { it to store.perBal(it.id) }.sortedWith(compareByDescending<Pair<Person, Double>> { abs(it.second) }.thenBy { it.first.name })
    LazyColumn(contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp)) {
        item {
            Btn(Tr("addPer"), Modifier.fillMaxWidth(), yellow = true) { onSheet(Sheet.PerEdit()) }
            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth()) {
                if (list.isEmpty()) Text(Tr("noPeople"), color = p.mu, modifier = Modifier.padding(16.dp))
                list.forEachIndexed { i, (pp, b) ->
                    if (i > 0) HorizontalDivider(color = p.bd)
                    val hasMoves = store.moves.values.any { it.per == pp.id }
                    val st = if (b > 0.5) Tr("owesYou") else if (b < -0.5) Tr("youOwe") else if (hasMoves) Tr("settled") else Tr("nothing")
                    Row(Modifier.fillMaxWidth().clickable { onSheet(Sheet.PerView(pp.id)) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(p.card2), contentAlignment = Alignment.Center) {
                            Text(pp.name.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = p.ink)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pp.name, fontWeight = FontWeight.SemiBold, color = p.ink)
                            Text(st + (if (pp.note.isNotEmpty()) " · " + pp.note else ""), fontSize = 13.sp, color = p.mu)
                        }
                        Text(if (abs(b) > 0.5) Fmt.fm(abs(b)) else "0", fontWeight = FontWeight.Bold, color = if (b > 0.5) p.gr else if (b < -0.5) p.rd else p.ink)
                    }
                }
            }
        }
    }
}

// ---------------- Journal ----------------
@Composable
fun JournalScreen(store: Store, onSheet: (Sheet) -> Unit) {
    val p = LocalPal.current
    var q by rememberSaveable { mutableStateOf("") }
    var f by rememberSaveable { mutableStateOf("all") }
    val ql = q.trim().lowercase()
    val list = store.moves.values.filter { m ->
        val okType = when (f) {
            "voiture" -> m.type in listOf("achat", "frais", "vente")
            "location" -> m.type == "location" || m.type == "part"
            "depense" -> m.type == "depense"
            "personne" -> TYPES[m.type]?.per == true
            "histo" -> m.type == "histo"
            else -> true
        }
        okType && (ql.isEmpty() || listOf(Tr("t_" + m.type), m.note, store.cars[m.car]?.name ?: "", store.people[m.per]?.name ?: "").joinToString(" ").lowercase().contains(ql))
    }.sortedWith(byDate)
    val groups = list.groupBy { it.date.take(7) }
    LazyColumn(contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp)) {
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text(Tr("search")) }, singleLine = true, shape = RoundedCornerShape(12.dp))
            LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("all" to "jAll", "voiture" to "jCars", "location" to "jRent", "depense" to "jExp", "personne" to "jPeople", "histo" to "jHisto")) { (k, l) ->
                    Chip(Tr(l), f == k) { f = k }
                }
            }
            if (list.isEmpty()) { Spacer(Modifier.height(12.dp)); MoveList(store, emptyList(), Tr("nothingShow"), onSheet) }
        }
        groups.forEach { (k, ms) ->
            item(key = "g$k") {
                Text(Fmt.month(k), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.mu, modifier = Modifier.padding(start = 2.dp, top = 16.dp, bottom = 6.dp))
                MoveList(store, ms, "", onSheet)
            }
        }
    }
}

// ---------------- champs de formulaire ----------------
@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, number: Boolean = false, placeholder: String = "", lines: Int = 1) {
    OutlinedTextField(value, onChange, modifier.fillMaxWidth().padding(bottom = 10.dp), label = { Text(label) },
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) }, singleLine = lines == 1, minLines = lines,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text), shape = RoundedCornerShape(12.dp))
}

@Composable
fun SelectField(label: String, options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        OutlinedTextField(options.firstOrNull { it.first == value }?.second ?: Tr("choose"), {}, Modifier.fillMaxWidth(), label = { Text(label) }, readOnly = true, singleLine = true, shape = RoundedCornerShape(12.dp))
        Box(Modifier.matchParentSize().clickable { open = true })
        DropdownMenu(open, { open = false }) {
            options.forEach { (k, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { onChange(k); open = false }) }
        }
    }
}

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Box(modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        OutlinedTextField(Fmt.fd(value), {}, Modifier.fillMaxWidth(), label = { Text(label) }, readOnly = true, singleLine = true, shape = RoundedCornerShape(12.dp))
        Box(Modifier.matchParentSize().clickable {
            val d = parseDate(value) ?: LocalDate.now()
            DatePickerDialog(ctx, { _, y, m, dd -> onChange(LocalDate.of(y, m + 1, dd).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
        })
    }
}

@Composable
fun SheetTitle(t: String) {
    Text(t, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = LocalPal.current.ink, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
fun SheetCol(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp).imePadding(), content = content)
}

@Composable
fun Hint(t: String) { if (t.isNotEmpty()) Text(t, fontSize = 13.sp, color = LocalPal.current.mu, modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)) }

// ---------------- feuille mouvement ----------------
@Composable
fun MoveSheet(store: Store, s: Sheet.MoveS, close: (Sheet?) -> Unit, toast: (String) -> Unit) {
    val p = LocalPal.current
    val old = s.id?.let { store.moves[it] }
    var type by remember { mutableStateOf(old?.type ?: s.type) }
    var unit by remember { mutableStateOf(if (old != null && (old.eur > 0 || old.cur == "EUR")) "EUR" else if (Fmt.unitM) "M" else "DA") }
    var amt by remember {
        mutableStateOf(when {
            old == null -> ""
            old.eur > 0 -> Fmt.rateTxt(old.eur)
            old.cur == "EUR" -> Fmt.rateTxt(old.amt)
            unit == "M" -> Fmt.inM(old.amt)
            else -> old.amt.roundToLong().toString()
        })
    }
    var rate by remember { mutableStateOf(if (old != null && old.rate > 0) Fmt.rateTxt(old.rate) else store.lastRate().let { if (it > 0) Fmt.rateTxt(it) else "" }) }
    var car by remember { mutableStateOf(old?.car ?: s.car) }
    var per by remember { mutableStateOf(old?.per ?: s.per) }
    var date by remember { mutableStateOf(old?.date ?: today()) }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var arm by remember { mutableStateOf(false) }
    val t = TYPES[type]!!

    val n = parseNum(amt)
    val r = parseNum(rate)
    val c = store.cars[car]
    var hint = ""
    if (c != null && c.shared && c.total > 0) {
        val inv = store.carStats(c.id).invest
        if (inv > 0 && type == "vente") hint = Tr.hintSale(Tr.iso(((inv / c.total) * 1000).roundToLong().div(10.0).toString().replace('.', ',')) + " %")
        if (type == "part" && c.parts > 1) hint = Tr.hintPart(c.parts)
    }
    val conv = when {
        unit == "EUR" -> if (n != null && r != null && r > 0) "= " + Tr.iso(grp(n * r)) + " " + Tr("da") + " = " + Tr.iso(millions(n * r)) + " " + Tr("mil") + " · " + Tr("eurToDa") else Tr("needRate")
        n != null -> { val da = if (unit == "M") n * M else n; (if (hint.isNotEmpty()) "$hint " else "") + "= " + Tr.iso(grp(da)) + " " + Tr("da") + " = " + Tr.iso(millions(da)) + " " + Tr("mil") }
        else -> hint
    }

    SheetCol {
        SheetTitle(if (old != null) Tr("edit") else Tr("newMove"))
        FORM_TYPES.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    val on = k == type
                    Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Y else p.card)
                        .border(1.dp, if (on) Y else p.bd, RoundedCornerShape(12.dp)).clickable { type = k }.padding(6.dp), contentAlignment = Alignment.Center) {
                        Text(Tr("t_$k"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (on) YK else p.ink, textAlign = TextAlign.Center, lineHeight = 15.sp)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(amt, { amt = it }, Modifier.weight(1f), label = { Text(Tr("amountL")) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(8.dp))
            Seg(listOf("M" to Tr("uM"), "DA" to Tr("uDA"), "EUR" to "€"), unit) { unit = it }
        }
        Spacer(Modifier.height(10.dp))
        if (unit == "EUR") Field(Tr("rateL"), rate, { rate = it }, number = true, placeholder = "260")
        Hint(conv)
        if (t.car) SelectField(Tr("carL"), store.cars.values.sortedBy { it.name }.map { it.id to (it.name + (if (it.year.isNotEmpty()) " " + it.year else "") + (if (store.carStats(it.id).sold) Tr("soldTag") else "")) }, car, { car = it })
        if (t.per) SelectField(Tr("perL"), store.people.values.sortedBy { it.name }.map { it.id to it.name }, per, { per = it })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(Tr("dateL"), date, { date = it }, Modifier.weight(1f))
            Field(Tr("detailL"), note, { note = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (old != null) Btn(if (arm) Tr("confirm") else Tr("del"), Modifier.weight(1f), danger = true) {
                if (!arm) arm = true else { store.deleteMove(old.id); toast(Tr("deleted")); close(s.ret) }
            }
            Btn(Tr("save"), Modifier.weight(1f), yellow = true) {
                if (n == null || n <= 0) { toast(Tr("toastBad")); return@Btn }
                if (t.car && car.isEmpty()) { toast(Tr("chooseCar")); return@Btn }
                if (t.per && per.isEmpty()) { toast(Tr("choosePer")); return@Btn }
                var eurAmt = 0.0; var rt = 0.0
                val da = when (unit) {
                    "EUR" -> { if (r == null || r <= 0) { toast(Tr("needRate")); return@Btn }; eurAmt = n; rt = r; (n * r).roundToLong().toDouble() }
                    "M" -> (n * M).roundToLong().toDouble()
                    else -> n.roundToLong().toDouble()
                }
                store.put(Move(old?.id ?: newId("m"), type, da, "DA", date, note.trim(), if (t.car) car else "", if (t.per) per else "", old?.created ?: System.currentTimeMillis(), eurAmt, rt))
                toast(Tr("saved")); close(s.ret)
            }
        }
    }
}

// ---------------- feuille voiture ----------------
@Composable
fun CarSheet(store: Store, s: Sheet.CarEdit, close: (Sheet?) -> Unit, toast: (String) -> Unit) {
    val old = s.id?.let { store.cars[it] }
    val ach = if (old != null) store.movesOf { it.car == old.id && it.type == "achat" } else emptyList()
    var name by remember { mutableStateOf(old?.name ?: "") }
    var year by remember { mutableStateOf(old?.year ?: "") }
    var km by remember { mutableStateOf(old?.km ?: "") }
    var ask by remember { mutableStateOf(if (old != null && old.ask > 0) Fmt.inM(old.ask) else "") }
    var buy by remember { mutableStateOf(ach.sumOf { it.amt }.let { if (it > 0) Fmt.inM(it) else "" }) }
    var buyD by remember { mutableStateOf(ach.map { it.date }.filter { it.isNotEmpty() }.minOrNull() ?: today()) }
    var rent by remember { mutableStateOf(old?.rent ?: false) }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var shared by remember { mutableStateOf(old?.shared ?: false) }
    var total by remember { mutableStateOf(if (old != null && old.total > 0) Fmt.inM(old.total) else "") }
    var parts by remember { mutableStateOf(if (old != null && old.parts > 0) old.parts.toString() else "") }
    var partners by remember { mutableStateOf(old?.partners ?: "") }
    var arm by remember { mutableStateOf(false) }
    SheetCol {
        SheetTitle(if (old != null) Tr("editCar") else Tr("newCar"))
        Field(Tr("carL"), name, { name = it }, placeholder = "Kia Picanto")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(Tr("yearL"), year, { year = it }, Modifier.weight(1f), number = true)
            Field(Tr("kmL"), km, { km = it }, Modifier.weight(1f), number = true)
        }
        SelectField(Tr("sharedQ"), listOf("0" to Tr("no"), "1" to Tr("yesShared")), if (shared) "1" else "0", { shared = it == "1" })
        if (shared) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(Tr("totalL"), total, { total = it }, Modifier.weight(1f), number = true, placeholder = "170")
                Field(Tr("partsL"), parts, { parts = it }, Modifier.weight(1f), number = true, placeholder = "3")
            }
            Field(Tr("partnersL"), partners, { partners = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(Tr("askL"), ask, { ask = it }, Modifier.weight(1f), number = true)
            Field(if (shared) Tr("myShareL") else Tr("buyL"), buy, { buy = it }, Modifier.weight(1f), number = true)
        }
        DateField(Tr("buyDL"), buyD, { buyD = it })
        SelectField(Tr("rentQ"), listOf("0" to Tr("no"), "1" to Tr("yes")), if (rent) "1" else "0", { rent = it == "1" })
        Field(Tr("noteL"), note, { note = it }, lines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (old != null) Btn(if (arm) Tr("confirmAll") else Tr("del"), Modifier.weight(1f), danger = true) {
                if (!arm) arm = true else { store.deleteCar(old.id); toast(Tr("deleted")); close(null) }
            }
            Btn(Tr("save"), Modifier.weight(1f), yellow = true) {
                if (name.isBlank()) { toast(Tr("carName")); return@Btn }
                val id = old?.id ?: newId("c")
                store.put(Car(id, name.trim(), year.trim(), km.trim(), (parseNum(ask) ?: 0.0) * M, rent, note.trim(), old?.created ?: System.currentTimeMillis(),
                    shared, if (shared) (parseNum(total) ?: 0.0) * M else 0.0, if (shared) (parts.toIntOrNull() ?: 0) else 0, if (shared) partners.trim() else ""))
                val b = parseNum(buy)
                if (b != null && b > 0) {
                    val a = (b * M).roundToLong().toDouble()
                    if (ach.isEmpty()) store.put(Move(newId("m"), "achat", a, "DA", buyD, "", id, "", System.currentTimeMillis()))
                    else if (ach.size == 1 && (ach[0].amt != a || ach[0].date != buyD)) store.put(ach[0].copy(amt = a, date = buyD))
                }
                toast(Tr("saved")); close(Sheet.CarView(id))
            }
        }
    }
}

// ---------------- feuille personne ----------------
@Composable
fun PerSheet(store: Store, s: Sheet.PerEdit, close: (Sheet?) -> Unit, toast: (String) -> Unit) {
    val old = s.id?.let { store.people[it] }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var arm by remember { mutableStateOf(false) }
    SheetCol {
        SheetTitle(if (old != null) Tr("edit") else Tr("newPer"))
        Field(Tr("nameL"), name, { name = it }, placeholder = "Taj")
        Field(Tr("noteL"), note, { note = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (old != null) Btn(if (arm) Tr("confirmAll") else Tr("del"), Modifier.weight(1f), danger = true) {
                if (!arm) arm = true else { store.deletePerson(old.id); toast(Tr("deleted")); close(null) }
            }
            Btn(Tr("save"), Modifier.weight(1f), yellow = true) {
                if (name.isBlank()) return@Btn
                val id = old?.id ?: newId("p")
                store.put(Person(id, name.trim(), note.trim(), old?.created ?: System.currentTimeMillis()))
                toast(Tr("saved")); close(Sheet.PerView(id))
            }
        }
    }
}

// ---------------- fiche voiture ----------------
@Composable
fun StatGrid(items: List<Triple<String, String, Pair<Color?, String>>>) {
    items.chunked(2).forEach { row ->
        TileRow({ m -> val (l, v, x) = row[0]; Tile(l, v, x.second, x.first, m) }, if (row.size > 1) { m -> val (l, v, x) = row[1]; Tile(l, v, x.second, x.first, m) } else null)
    }
}

@Composable
fun CarViewSheet(store: Store, id: String, close: (Sheet?) -> Unit) {
    val p = LocalPal.current
    val c = store.cars[id] ?: run { close(null); return }
    val st = store.carStats(id)
    val me = Sheet.CarView(id)
    val pos: (Double) -> Color = { if (it >= 0) p.gr else p.rd }
    SheetCol {
        SheetTitle(c.name + (if (c.year.isNotEmpty()) " " + c.year else ""))
        if (c.shared) {
            val pct = if (c.total > 0 && st.invest > 0) st.invest / c.total else null
            val pctTxt = pct?.let { Tr.iso(((it * 1000).roundToLong() / 10.0).toString().replace('.', ',')) + " %" } ?: ""
            val months = (st.days ?: 0) / 30.4
            val perMonth = if (months >= 1) st.part / months else null
            val roi = if (st.cost > 0) Tr.iso(((st.part / st.cost) * 1000).roundToLong().div(10.0).toString().replace('.', ',')) + " %" else ""
            val resale = if (c.ask > 0 && pct != null) c.ask * pct else null
            val net = st.part + (if (st.sold) st.sale else 0.0) - st.cost
            StatGrid(listOf(
                Triple(Tr("myShareL"), Fmt.fm(st.invest), null to (if (c.total > 0) Tr.ofTotal(Fmt.fm(c.total), pctTxt) else "")),
                Triple(Tr("partsGot"), Fmt.sgn(st.part), (if (st.part > 0) p.gr else null) to (if (c.parts > 0) Tr.splitIn(c.parts) else "")),
                Triple(Tr("perMonth"), perMonth?.let { Fmt.fm(it) } ?: "—", null to (if (roi.isNotEmpty()) Tr.roi(roi) else "")),
                Triple(if (st.sold) Tr("durSold") else Tr("durStock"), st.days?.let { Tr.days(it) } ?: "—", null to (if (st.buyDate.isNotEmpty()) Fmt.fd(st.buyDate) else Tr("noBuyDate"))),
                if (st.sold) Triple(Tr("saleShare"), Fmt.fm(st.sale), null to "") else Triple(Tr("resaleShare"), resale?.let { Fmt.fm(it) } ?: "—", null to (if (c.ask > 0) Tr.ifSold(Fmt.fm(c.ask)) else Tr("setAsk"))),
                if (st.sold) Triple(Tr("finalRes"), Fmt.sgn(net), pos(net) to Tr("finalSub")) else Triple(Tr("recovered"), Fmt.fm(st.part), null to Tr.recoveredSub(Fmt.fm(maxOf(0.0, st.cost - st.part))))
            ))
            Spacer(Modifier.height(12.dp))
            Btn(Tr("addPart"), Modifier.fillMaxWidth(), yellow = true) { close(Sheet.MoveS(type = "part", car = id, ret = me)) }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(Tr("addFrais"), Modifier.weight(1f)) { close(Sheet.MoveS(type = "frais", car = id, ret = me)) }
                Btn(if (st.sold) Tr("addVente") else Tr("sellShare"), Modifier.weight(1f)) { close(Sheet.MoveS(type = "vente", car = id, ret = me)) }
            }
        } else {
            val marge = if (c.ask > 0 && st.cost > 0) c.ask - st.cost else null
            StatGrid(listOf(
                Triple(Tr("costTotal"), Fmt.fm(st.cost), null to ""),
                if (st.sold) Triple(Tr("sold"), Fmt.fm(st.sale), null to "") else Triple(Tr("ask"), if (c.ask > 0) Fmt.fm(c.ask) else "—", null to ""),
                if (st.sold) Triple(Tr("profit"), Fmt.sgn(st.profit ?: 0.0), pos(st.profit ?: 0.0) to "") else Triple(Tr("margin"), marge?.let { Fmt.sgn(it) } ?: "—", (marge?.let { pos(it) }) to ""),
                Triple(Tr("rents"), Fmt.fm(st.rent), (if (st.rent > 0) p.gr else null) to ""),
                Triple(if (st.sold) Tr("durSold") else Tr("durStock"), st.days?.let { Tr.days(it) } ?: "—", null to (if (st.buyDate.isNotEmpty()) Fmt.fd(st.buyDate) + (if (st.sold) (if (Tr.ar) " ← " else " → ") + Fmt.fd(st.saleDate) else "") else Tr("noBuyDate"))),
                (if (st.sold) (st.profit ?: 0.0) + st.rent else marge?.plus(st.rent)).let { v -> Triple(Tr("totRent"), v?.let { Fmt.sgn(it) } ?: "—", (v?.let { pos(it) }) to (if (st.sold) Tr("profitPlusRent") else Tr("marginPlusRent"))) }
            ))
            Spacer(Modifier.height(12.dp))
            listOf("frais" to Tr("addFrais"), "location" to Tr("addLoc"), "achat" to Tr("addAchat"), "vente" to (if (st.sold) Tr("addVente") else Tr("sell"))).chunked(2).forEach { row ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (t, l) -> Btn(l, Modifier.weight(1f), yellow = t == "vente" && !st.sold) { close(Sheet.MoveS(type = t, car = id, ret = me)) } }
                }
            }
        }
        Btn(Tr("editCard"), Modifier.fillMaxWidth().padding(top = 8.dp)) { close(Sheet.CarEdit(id, ret = me)) }
        Spacer(Modifier.height(12.dp))
        MoveList(store, store.movesOf { it.car == id }.sortedWith(byDate), Tr("noCarMoves"), { close(it) }, ret = me)
        val info = listOfNotNull(
            if (c.shared && c.partners.isNotEmpty()) Tr("partnersL") + " : " + c.partners else null,
            c.km.toDoubleOrNull()?.let { Tr.iso(grp(it)) + " " + Tr("km") },
            c.note.ifEmpty { null }
        ).joinToString(" · ")
        if (info.isNotEmpty()) Text(info, fontSize = 13.sp, color = p.mu, modifier = Modifier.padding(top = 12.dp))
    }
}

// ---------------- fiche personne ----------------
@Composable
fun PerViewSheet(store: Store, id: String, close: (Sheet?) -> Unit) {
    val p = LocalPal.current
    val pp = store.people[id] ?: run { close(null); return }
    val b = store.perBal(id)
    val me = Sheet.PerView(id)
    val ms = store.movesOf { it.per == id }
    val sum = mapOf("donne" to ms.filter { it.type == "donne" }.sumOf { it.amt }, "recu" to ms.filter { it.type == "recu" }.sumOf { it.amt },
        "doit" to ms.filter { it.type == "doit" }.sumOf { it.amt }, "dois" to ms.filter { it.type == "dois" }.sumOf { it.amt })
    val head = if (b > 0.5) Tr("owesYou") else if (b < -0.5) Tr("youOwe") else if (ms.isNotEmpty()) Tr("settled") else Tr("balance")
    SheetCol {
        SheetTitle(pp.name)
        Tile(head, if (abs(b) > 0.5 || ms.isEmpty()) Fmt.fm(abs(b)) else "✓ 0", color = if (b > 0.5) p.gr else if (b < -0.5) p.rd else p.ink, modifier = Modifier.fillMaxWidth(), big = true)
        val tiles = listOf("lent" to sum["donne"]!!, "repaid" to sum["recu"]!!, "heOwes" to sum["doit"]!!, "iOwe" to sum["dois"]!!).filterIndexed { i, x -> i < 2 || x.second > 0 }
        StatGrid(tiles.map { (k, v) -> Triple(Tr(k), Fmt.fm(v), null to "") })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(Tr("iGave"), Modifier.weight(1f), yellow = true) { close(Sheet.MoveS(type = "donne", per = id, ret = me)) }
            Btn(Tr("iGot"), Modifier.weight(1f), yellow = true) { close(Sheet.MoveS(type = "recu", per = id, ret = me)) }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(Tr("heOwes"), Modifier.weight(1f), small = true) { close(Sheet.MoveS(type = "doit", per = id, ret = me)) }
            Btn(Tr("iOwe"), Modifier.weight(1f), small = true) { close(Sheet.MoveS(type = "dois", per = id, ret = me)) }
        }
        Spacer(Modifier.height(12.dp))
        MoveList(store, ms.sortedWith(byDate), Tr.noPerMoves(pp.name), { close(it) }, ret = me)
        Btn(Tr("editName"), Modifier.fillMaxWidth().padding(top = 12.dp)) { close(Sheet.PerEdit(id, ret = me)) }
    }
}

// ---------------- corriger la caisse ----------------
@Composable
fun AdjSheet(store: Store, close: (Sheet?) -> Unit, toast: (String) -> Unit) {
    var v by remember { mutableStateOf("") }
    val deps = store.movesOf { it.type == "depart" && it.cur != "EUR" }
    val other = store.cash() - deps.sumOf { it.amt }
    val n = parseNum(v)
    val nd = n?.let { (it * M - other).roundToLong().toDouble() }
    SheetCol {
        SheetTitle(Tr("adjBtn"))
        Hint(Tr("adjHelp"))
        Field(Tr("adjL"), v, { v = it }, number = true, placeholder = "0")
        Hint(nd?.let { Tr.adjInfo(Fmt.fm(it)) } ?: "")
        Btn(Tr("save"), Modifier.fillMaxWidth(), yellow = true) {
            if (nd == null) { toast(Tr("toastBad")); return@Btn }
            if (deps.isNotEmpty()) {
                val first = deps.sortedBy { it.date }.first()
                deps.filter { it.id != first.id }.forEach { store.deleteMove(it.id) }
                store.put(first.copy(amt = nd))
            } else {
                val firstDate = store.moves.values.map { it.date }.filter { it.isNotEmpty() }.minOrNull() ?: today()
                store.put(Move(newId("m"), "depart", nd, "DA", firstDate, "", "", "", 0))
            }
            toast(Tr("saved")); close(null)
        }
    }
}
