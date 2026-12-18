package ru.clik.cottages

/*
 * Чистая логика приложения без зависимостей от Android: модели, фильтры, цены, текст заявки.
 */

data class Prices(
    val weekdayGuests: Int?,
    val weekdayFrom: Int?,
    val weekendFrom: Int?,
    val weekend2From: Int?
)

data class House(
    val id: Int,
    val code: String,
    val title: String,
    val description: String,
    val houseType: String,
    val areaM2: Int?,
    val plotSot: Int?,
    val bedrooms: Int?,
    val sleepingPlaces: Int?,
    val highway: String,
    val kmFromMkad: Int?,
    val location: String,
    val hasPool: Boolean,
    val hasSauna: Boolean,
    val checkIn: String,
    val checkOut: String,
    val depositRub: Int?,
    val galleryUrl: String,
    val videoUrl: String,
    val photoUrl: String,
    val tags: List<String>,
    val prices: Prices,
    val sortOrder: Int
)

data class Messenger(
    val id: String,
    val title: String,
    val linkTemplate: String,
    val copyText: Boolean
)

data class AppSettings(
    val greeting: String,
    val priceNote: String,
    val messengers: List<Messenger>
) {
    companion object {
        const val DEFAULT_GREETING = "Здравствуйте! Меня заинтересовали эти объекты:"
        const val DEFAULT_PRICE_NOTE = "Цены ориентировочные. Точную стоимость на ваши даты уточнит оператор."
        val DEFAULT = AppSettings(DEFAULT_GREETING, DEFAULT_PRICE_NOTE, emptyList())
    }
}

/* ---------------- теги ---------------- */

const val TAG_HIDDEN = "НЕсдается"
const val TAG_WEDDING = "СвадебныйДом"
const val TAG_BUDGET = "Малобюджетный"

val SIDE_TAGS: Map<String, String> = linkedMapOf(
    "север" to "Север",
    "северовосток" to "Северо-восток",
    "восток" to "Восток",
    "юговосток" to "Юго-восток",
    "юг" to "Юг",
    "югозапад" to "Юго-запад",
    "запад" to "Запад",
    "северозапад" to "Северо-запад"
)

val AREA_TAGS: Map<String, String> = linkedMapOf(
    "Москва" to "В Москве",
    "НоваяМосква" to "Новая Москва"
)

fun isHighwayTag(tag: String): Boolean = tag.endsWith("Шоссе")

/** "Рублево-УспенскоеШоссе" -> "Рублево-Успенское шоссе" */
fun prettyHighway(tag: String): String = tag.removeSuffix("Шоссе") + " шоссе"

fun House.highwayLabel(): String {
    val fromTag = tags.firstOrNull { isHighwayTag(it) }
    if (fromTag != null) return prettyHighway(fromTag)
    return if (highway.isNotBlank()) "$highway шоссе" else ""
}

/** "Новорязанское шоссе, 52 км от МКАД" */
fun House.locationLine(): String {
    val h = highwayLabel()
    val km = kmFromMkad
    return when {
        h.isNotEmpty() && km != null -> "$h, $km км от МКАД"
        h.isNotEmpty() -> h
        km != null -> "$km км от МКАД"
        else -> ""
    }
}

fun House.specsLine(): String {
    val parts = ArrayList<String>()
    if (houseType.isNotBlank()) parts.add(houseType)
    areaM2?.let { parts.add("$it м²") }
    bedrooms?.let { parts.add("$it спал.") }
    plotSot?.let { parts.add("$it сот.") }
    return parts.joinToString(" · ")
}

fun House.flagsLine(): String {
    val parts = ArrayList<String>()
    if (hasPool) parts.add("бассейн")
    if (hasSauna) parts.add("баня/сауна")
    return parts.joinToString(" · ")
}

fun House.facts(): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    areaM2?.let { out.add("Площадь дома" to "$it м²") }
    plotSot?.let { out.add("Участок" to "$it сот.") }
    bedrooms?.let { out.add("Спален" to it.toString()) }
    sleepingPlaces?.let { out.add("Спальных мест" to "до $it") }
    if (checkIn.isNotBlank() || checkOut.isNotBlank()) out.add("Заезд / выезд" to "${checkIn.ifBlank { "—" }} / ${checkOut.ifBlank { "—" }}")
    depositRub?.let { out.add("Депозит" to "${formatMoney(it)} ₽") }
    return out
}

/* ---------------- цены ---------------- */

/** 25000 -> "25 000" */
fun formatMoney(n: Int): String = n.toString().reversed().chunked(3).joinToString(" ").reversed()

fun priceLines(p: Prices): List<String> {
    val out = ArrayList<String>()
    p.weekdayFrom?.let {
        val who = p.weekdayGuests?.let { g -> " (на $g чел.)" } ?: ""
        out.add("Будни$who: от ${formatMoney(it)} ₽ за сутки")
    }
    p.weekendFrom?.let { out.add("Выходной: от ${formatMoney(it)} ₽ за сутки") }
    p.weekend2From?.let { out.add("2 суток выходных: от ${formatMoney(it)} ₽") }
    return out
}

/** Минимальная цена за сутки (будни / выходной) — для сортировки и фильтра */
fun House.minDayPrice(): Int? = listOfNotNull(prices.weekdayFrom, prices.weekendFrom).minOrNull()

/* ---------------- поиск, фильтры, сортировка ---------------- */

enum class SortMode(val title: String) {
    DEFAULT("По умолчанию"),
    DISTANCE("Ближе к МКАД"),
    PRICE("Дешевле"),
    BEDS("Больше спален")
}

data class Filters(
    val highways: Set<String> = emptySet(),
    val sides: Set<String> = emptySet(),
    val areas: Set<String> = emptySet(),
    val pool: Boolean = false,
    val sauna: Boolean = false,
    val wedding: Boolean = false,
    val budget: Boolean = false,
    val minBedrooms: Int = 0,
    val maxPrice: Int? = null
) {
    fun activeCount(): Int {
        var n = 0
        if (highways.isNotEmpty()) n++
        if (sides.isNotEmpty()) n++
        if (areas.isNotEmpty()) n++
        if (pool) n++
        if (sauna) n++
        if (wedding) n++
        if (budget) n++
        if (minBedrooms > 0) n++
        if (maxPrice != null) n++
        return n
    }
}

private fun matchesQuery(h: House, words: List<String>): Boolean {
    if (words.isEmpty()) return true
    val hay = (h.code + " " + h.title + " " + h.location + " " + h.houseType + " " +
        h.highwayLabel() + " " + h.description + " " + h.tags.joinToString(" ")).lowercase()
    return words.all { hay.contains(it) }
}

fun filterHouses(all: List<House>, query: String, f: Filters, sort: SortMode): List<House> {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val maxPrice = f.maxPrice
    val res = all.filter { h ->
        TAG_HIDDEN !in h.tags &&
            matchesQuery(h, words) &&
            (f.highways.isEmpty() || h.tags.any { it in f.highways }) &&
            (f.sides.isEmpty() || h.tags.any { it in f.sides }) &&
            (f.areas.isEmpty() || h.tags.any { it in f.areas }) &&
            (!f.pool || h.hasPool) &&
            (!f.sauna || h.hasSauna) &&
            (!f.wedding || TAG_WEDDING in h.tags) &&
            (!f.budget || TAG_BUDGET in h.tags) &&
            (f.minBedrooms == 0 || (h.bedrooms ?: 0) >= f.minBedrooms) &&
            // карточки без цены не скрываем: цена по запросу
            (maxPrice == null || (h.minDayPrice()?.let { it <= maxPrice } ?: true))
    }
    return when (sort) {
        SortMode.DEFAULT -> res.sortedWith(compareBy<House> { it.sortOrder }.thenBy { it.id })
        SortMode.DISTANCE -> res.sortedWith(compareBy<House, Int?>(nullsLast<Int>()) { it.kmFromMkad }.thenBy { it.id })
        SortMode.PRICE -> res.sortedWith(compareBy<House, Int?>(nullsLast<Int>()) { it.minDayPrice() }.thenBy { it.id })
        SortMode.BEDS -> res.sortedWith(compareByDescending<House> { it.bedrooms ?: 0 }.thenBy { it.id })
    }
}

/* ---------------- текст заявки оператору ---------------- */

fun buildRequestText(settings: AppSettings, houses: List<House>, note: String): String {
    val sb = StringBuilder()
    sb.append(settings.greeting.trim()).append("\n\n")
    houses.forEachIndexed { i, h ->
        sb.append("${i + 1}. ${h.code} ${h.title}")
        val loc = h.locationLine()
        if (loc.isNotEmpty()) sb.append(" (").append(loc).append(")")
        sb.append('\n')
        if (h.galleryUrl.isNotBlank()) sb.append(h.galleryUrl).append('\n')
    }
    if (note.isNotBlank()) sb.append('\n').append(note.trim()).append('\n')
    return sb.toString().trim()
}

/* ---------------- описание: убрать ссылки и разобрать *жирный* / _курсив_ ---------------- */

data class TextSpan(val start: Int, val end: Int, val bold: Boolean, val italic: Boolean)

data class RichText(val text: String, val spans: List<TextSpan>)

private val MARKUP = Regex("""\*_(.+?)_\*|\*(.+?)\*|(?<![\p{L}\p{N}])_(.+?)_(?![\p{L}\p{N}])""")

private fun isMediaLink(line: String): Boolean = line.contains("cli-k.ru/f-") || line.contains("cli-k.ru/v-")

/** Убирает ссылки на галерею/видео вместе с их заголовками (для них есть кнопки) и лишние пустые строки */
fun cleanDescription(text: String): String {
    val lines = text.replace("\r", "").split("\n")
    val keep = ArrayList<String>()
    for (i in lines.indices) {
        val line = lines[i]
        if (isMediaLink(line)) continue
        val low = line.lowercase()
        val isMediaHeader = (low.contains("видео") || low.contains("фотогалер")) &&
            i + 1 < lines.size && isMediaLink(lines[i + 1])
        if (isMediaHeader) continue
        keep.add(line)
    }
    return keep.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
}

fun parseMarkup(source: String): RichText {
    val out = StringBuilder()
    val spans = ArrayList<TextSpan>()
    var pos = 0
    for (m in MARKUP.findAll(source)) {
        out.append(source, pos, m.range.first)
        val inner: String
        val bold: Boolean
        val italic: Boolean
        when {
            m.groups[1] != null -> { inner = m.groupValues[1]; bold = true; italic = true }
            m.groups[2] != null -> { inner = m.groupValues[2]; bold = true; italic = false }
            else -> { inner = m.groupValues[3]; bold = false; italic = true }
        }
        val start = out.length
        out.append(inner)
        spans.add(TextSpan(start, out.length, bold, italic))
        pos = m.range.last + 1
    }
    out.append(source, pos, source.length)
    return RichText(out.toString(), spans)
}
