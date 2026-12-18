package ru.clik.cottages

import org.json.JSONObject

/* Разбор ответа сервера (api.php) в модели приложения. */

private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key, "")

private fun JSONObject.intOrNull(key: String): Int? = if (isNull(key)) null else optInt(key)

fun parseHouse(o: JSONObject): House {
    val tags = ArrayList<String>()
    val arr = o.optJSONArray("tags")
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val t = arr.optString(i, "")
            if (t.isNotEmpty()) tags.add(t)
        }
    }
    val p = o.optJSONObject("prices")
    val prices = Prices(
        weekdayGuests = p?.intOrNull("weekday_guests"),
        weekdayFrom = p?.intOrNull("weekday_from"),
        weekendFrom = p?.intOrNull("weekend_from"),
        weekend2From = p?.intOrNull("weekend2_from")
    )
    return House(
        id = o.getInt("id"),
        code = o.str("code"),
        title = o.str("title"),
        description = o.str("description"),
        houseType = o.str("house_type"),
        areaM2 = o.intOrNull("area_m2"),
        plotSot = o.intOrNull("plot_sot"),
        bedrooms = o.intOrNull("bedrooms"),
        sleepingPlaces = o.intOrNull("sleeping_places"),
        highway = o.str("highway"),
        kmFromMkad = o.intOrNull("km_from_mkad"),
        location = o.str("location"),
        hasPool = o.optBoolean("has_pool", false),
        hasSauna = o.optBoolean("has_sauna", false),
        checkIn = o.str("check_in"),
        checkOut = o.str("check_out"),
        depositRub = o.intOrNull("deposit_rub"),
        galleryUrl = o.str("gallery_url"),
        videoUrl = o.str("video_url"),
        photoUrl = o.str("photo_url"),
        tags = tags,
        prices = prices,
        sortOrder = o.optInt("sort_order", 0)
    )
}

fun parseSettings(o: JSONObject?): AppSettings {
    if (o == null) return AppSettings.DEFAULT
    val list = ArrayList<Messenger>()
    val arr = o.optJSONArray("messengers")
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val link = m.str("link_template")
            if (link.isEmpty()) continue
            list.add(Messenger(m.str("id"), m.str("title"), link, m.optBoolean("copy_text", false)))
        }
    }
    return AppSettings(
        greeting = o.str("greeting").ifBlank { AppSettings.DEFAULT_GREETING },
        priceNote = o.str("price_note").ifBlank { AppSettings.DEFAULT_PRICE_NOTE },
        messengers = list
    )
}
