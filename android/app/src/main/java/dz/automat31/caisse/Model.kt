package dz.automat31.caisse

import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/** 1 million (centimes) = 10 000 DA */
const val M = 10000.0

data class Car(
    val id: String, val name: String, val year: String = "", val km: String = "",
    val ask: Double = 0.0, val rent: Boolean = false, val note: String = "", val created: Long = 0,
    val shared: Boolean = false, val total: Double = 0.0, val parts: Int = 0, val partners: String = ""
)

data class Person(val id: String, val name: String, val note: String = "", val created: Long = 0)

data class Move(
    val id: String, val type: String, val amt: Double, val cur: String = "DA", val date: String = "",
    val note: String = "", val car: String = "", val per: String = "", val created: Long = 0,
    val eur: Double = 0.0, val rate: Double = 0.0
)

/** d = effet sur la caisse (+1 entrée, -1 sortie, 0 sans argent) */
data class MoveType(val d: Int, val car: Boolean = false, val per: Boolean = false, val ic: String)

val TYPES: Map<String, MoveType> = linkedMapOf(
    "achat" to MoveType(-1, car = true, ic = "A"),
    "frais" to MoveType(-1, car = true, ic = "F"),
    "vente" to MoveType(1, car = true, ic = "V"),
    "location" to MoveType(1, car = true, ic = "L"),
    "part" to MoveType(1, car = true, ic = "%"),
    "depense" to MoveType(-1, ic = "D"),
    "gain" to MoveType(1, ic = "+"),
    "donne" to MoveType(-1, per = true, ic = "→"),
    "recu" to MoveType(1, per = true, ic = "←"),
    "doit" to MoveType(0, per = true, ic = "+"),
    "dois" to MoveType(0, per = true, ic = "−"),
    "depart" to MoveType(1, ic = "="),
    "histo" to MoveType(0, ic = "★"),
)

data class CarStats(
    val cost: Double, val sale: Double, val rent: Double, val part: Double, val invest: Double,
    val sold: Boolean, val saleDate: String, val buyDate: String, val days: Long?, val profit: Double?
)

fun today(): String = LocalDate.now().toString()

fun parseDate(s: String): LocalDate? = try { LocalDate.parse(s) } catch (e: Exception) { null }

fun newId(prefix: String) = prefix + System.currentTimeMillis().toString(36) + (1000..9999).random().toString(36)

class Store(private val file: File) {
    val cars = mutableStateMapOf<String, Car>()
    val people = mutableStateMapOf<String, Person>()
    val moves = mutableStateMapOf<String, Move>()

    init { load() }

    private fun load() {
        if (!file.exists()) return
        try { merge(JSONObject(file.readText()), replace = true) } catch (_: Exception) { }
    }

    fun save() {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(toJson().toString())
        tmp.renameTo(file)
    }

    /** Ajoute les éléments d'un JSON (format de la sauvegarde web ou de l'app). Retourne le nombre d'éléments. */
    fun merge(root: JSONObject, replace: Boolean = false): Int {
        val data = if (root.has("data")) root.getJSONObject("data") else root
        if (replace) { cars.clear(); people.clear(); moves.clear() }
        var n = 0
        data.optJSONObject("cars")?.let { o ->
            o.keys().forEach { id ->
                val v = o.getJSONObject(id)
                cars[id] = Car(
                    id, v.optString("name"), v.optString("year"), v.optString("km"), v.optDouble("ask", 0.0).nz(),
                    v.optBoolean("rent"), v.optString("note"), v.optLong("created"), v.optBoolean("shared"),
                    v.optDouble("total", 0.0).nz(), v.optInt("parts", 0), v.optString("partners")
                ); n++
            }
        }
        data.optJSONObject("people")?.let { o ->
            o.keys().forEach { id ->
                val v = o.getJSONObject(id)
                people[id] = Person(id, v.optString("name"), v.optString("note"), v.optLong("created")); n++
            }
        }
        data.optJSONObject("moves")?.let { o ->
            o.keys().forEach { id ->
                val v = o.getJSONObject(id)
                var cur = v.optString("cur", "DA").ifEmpty { "DA" }
                var amt = v.optDouble("amt", 0.0).nz()
                var eur = v.optDouble("eur", 0.0).nz()
                val rate = v.optDouble("rate", 0.0).nz()
                if (cur == "EUR" && rate > 0) { eur = amt; amt = (amt * rate).roundToLong().toDouble(); cur = "DA" }
                moves[id] = Move(
                    id, v.optString("type"), amt, cur, v.optString("date"), v.optString("note"),
                    v.optString("car"), v.optString("per"), v.optLong("created"), eur, rate
                ); n++
            }
        }
        return n
    }

    fun toJson(): JSONObject {
        val c = JSONObject(); cars.values.forEach { v ->
            c.put(v.id, JSONObject().put("name", v.name).put("year", v.year).put("km", v.km).put("ask", v.ask)
                .put("rent", v.rent).put("note", v.note).put("created", v.created).put("shared", v.shared)
                .put("total", v.total).put("parts", v.parts).put("partners", v.partners))
        }
        val p = JSONObject(); people.values.forEach { v ->
            p.put(v.id, JSONObject().put("name", v.name).put("note", v.note).put("created", v.created))
        }
        val m = JSONObject(); moves.values.forEach { v ->
            val o = JSONObject().put("type", v.type).put("amt", v.amt).put("cur", v.cur).put("date", v.date)
                .put("note", v.note).put("car", v.car).put("per", v.per).put("created", v.created)
            if (v.eur > 0) o.put("eur", v.eur).put("rate", v.rate)
            m.put(v.id, o)
        }
        return JSONObject().put("cars", c).put("people", p).put("moves", m)
    }

    fun backupJson(): String =
        JSONObject().put("app", "am31-caisse").put("v", 1).put("date", today()).put("data", toJson()).toString(1)

    // ---------- écritures ----------
    fun put(m: Move) { moves[m.id] = m; save() }
    fun put(c: Car) { cars[c.id] = c; save() }
    fun put(p: Person) { people[p.id] = p; save() }
    fun deleteMove(id: String) { moves.remove(id); save() }
    fun deleteCar(id: String) { moves.values.filter { it.car == id }.forEach { moves.remove(it.id) }; cars.remove(id); save() }
    fun deletePerson(id: String) { moves.values.filter { it.per == id }.forEach { moves.remove(it.id) }; people.remove(id); save() }

    // ---------- calculs ----------
    fun carStats(id: String): CarStats {
        var cost = 0.0; var sale = 0.0; var rent = 0.0; var part = 0.0; var invest = 0.0
        var saleDate = ""; var buyDate = ""
        for (m in moves.values) {
            if (m.car != id || m.cur == "EUR") continue
            if (m.type == "achat" && m.date.isNotEmpty() && (buyDate.isEmpty() || m.date < buyDate)) buyDate = m.date
            if (m.type == "achat") invest += m.amt
            when (m.type) {
                "achat", "frais" -> cost += m.amt
                "vente" -> { sale += m.amt; if (m.date > saleDate) saleDate = m.date }
                "location" -> rent += m.amt
                "part" -> part += m.amt
            }
        }
        val sold = sale > 0
        val end = if (sold) saleDate else today()
        val a = parseDate(buyDate); val b = parseDate(end)
        val days = if (a != null && b != null) max(0, ChronoUnit.DAYS.between(a, b)) else null
        return CarStats(cost, sale, rent, part, invest, sold, saleDate, buyDate, days, if (sold) sale - cost else null)
    }

    fun perBal(id: String): Double {
        var b = 0.0
        for (m in moves.values) if (m.per == id) when (m.type) {
            "donne", "doit" -> b += m.amt
            "recu", "dois" -> b -= m.amt
        }
        return b
    }

    fun cash(eur: Boolean = false): Double {
        var c = 0.0
        for (m in moves.values) {
            val t = TYPES[m.type] ?: continue
            if (t.d == 0) continue
            if ((m.cur == "EUR") != eur) continue
            c += t.d * m.amt
        }
        return c
    }

    fun lastRate(): Double = moves.values.filter { it.rate > 0 }
        .maxWithOrNull(compareBy<Move>({ it.date }, { it.created }))?.rate ?: 0.0

    fun movesOf(f: (Move) -> Boolean) = moves.values.filter(f)
}

private fun Double.nz() = if (isNaN()) 0.0 else this

// ---------- formats ----------
fun grp(n: Double): String {
    val s = abs(n).roundToLong().toString().reversed().chunked(3).joinToString("\u00A0").reversed()
    return if (n < 0 && n.roundToLong() != 0L) "-$s" else s
}

fun millions(da: Double): String {
    val r = (da / M * 100).roundToLong() / 100.0
    val neg = r < 0
    val whole = abs(r).toLong()
    val dec = ((abs(r) - whole) * 100).roundToLong()
    val w = whole.toString().reversed().chunked(3).joinToString("\u00A0").reversed()
    val d = when { dec == 0L -> ""; dec % 10 == 0L -> "," + (dec / 10); else -> "," + dec.toString().padStart(2, '0') }
    return (if (neg) "-" else "") + w + d
}

fun parseNum(s: String): Double? = s.replace(" ", "").replace("\u00A0", "").replace(",", ".").toDoubleOrNull()
