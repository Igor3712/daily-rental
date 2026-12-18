package ru.clik.cottages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val HeartRed = Color(0xFFD32F2F)

/* ======================= общие мелочи ======================= */

@Composable
private fun Heart(fav: Boolean, onClick: () -> Unit) {
    Text(
        text = if (fav) "♥" else "♡",
        fontSize = 30.sp,
        color = if (fav) HeartRed else Color.Gray,
        modifier = Modifier.clickable { onClick() }.padding(10.dp)
    )
}

@Composable
private fun Pill(text: String) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun House.badges(): List<String> {
    val out = ArrayList<String>()
    val hw = highwayLabel()
    if (hw.isNotEmpty()) out.add(hw)
    for (t in tags) {
        SIDE_TAGS[t]?.let { out.add(it) }
        AREA_TAGS[t]?.let { out.add(it) }
    }
    if (TAG_WEDDING in tags) out.add("Для свадеб")
    if (TAG_BUDGET in tags) out.add("Малобюджетный")
    if (hasPool) out.add("Бассейн")
    if (hasSauna) out.add("Баня / сауна")
    return out
}

/* ======================= главный экран: каталог ======================= */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(vm: CatalogViewModel) {
    val shown = vm.visible()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Загородные дома") },
                actions = { TextButton(onClick = { vm.refresh() }) { Text("Обновить") } }
            )
        },
        floatingActionButton = {
            if (vm.favorites.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { vm.push(Screen.Favorites) },
                    icon = { Text("♥", fontSize = 20.sp) },
                    text = { Text("Избранное: ${vm.favorites.size}") }
                )
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = { vm.query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Поиск: название, шоссе, код…") },
                    trailingIcon = {
                        if (vm.query.isNotEmpty()) {
                            Text("✕", modifier = Modifier.clickable { vm.query = "" }.padding(12.dp))
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                val n = vm.filters.activeCount()
                FilledTonalButton(onClick = { vm.push(Screen.FilterPanel) }) {
                    Text(if (n > 0) "Фильтры ($n)" else "Фильтры")
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (m in SortMode.values()) {
                    FilterChip(selected = vm.sort == m, onClick = { vm.sort = m }, label = { Text(m.title) })
                }
            }
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 6.dp))
            val err = vm.error
            if (err != null) {
                Text(
                    err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Text(
                "Найдено: ${shown.size} из ${vm.houses.size}",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (shown.isEmpty() && !vm.loading) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (vm.houses.isEmpty()) "Каталог пока пуст." else "По вашему запросу ничего не найдено.")
                    if (vm.houses.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { vm.resetFilters() }) { Text("Сбросить поиск и фильтры") }
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(shown, key = { it.id }) { h -> HouseRow(vm, h) }
                }
            }
        }
    }
}

@Composable
private fun HouseRow(vm: CatalogViewModel, h: House) {
    val fav = h.id in vm.favorites
    val price = priceLines(h.prices)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clickable { vm.open(h.id) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row {
            AsyncImage(
                model = h.photoUrl,
                contentDescription = h.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(108.dp).height(192.dp)
            )
            Column(Modifier.weight(1f).padding(vertical = 10.dp, horizontal = 10.dp)) {
                Text(
                    h.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(h.code, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                val loc = h.locationLine()
                if (loc.isNotEmpty()) Text(loc, style = MaterialTheme.typography.bodySmall)
                val specs = h.specsLine()
                if (specs.isNotEmpty()) Text(specs, style = MaterialTheme.typography.bodySmall)
                val flags = h.flagsLine()
                if (flags.isNotEmpty()) Text(flags, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                if (price.isEmpty()) {
                    Text("Цена по запросу", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    for (line in price) {
                        Text(
                            line,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Heart(fav) { vm.toggleFavorite(h.id) }
        }
    }
}

/* ======================= карточка объекта ======================= */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(vm: CatalogViewModel, id: Int) {
    val h = vm.houses.firstOrNull { it.id == id }
    if (h == null) {
        LaunchedEffect(id) { vm.back() }
        return
    }
    val ctx = LocalContext.current
    val fav = h.id in vm.favorites
    val rich = remember(h.id, h.description) { parseMarkup(cleanDescription(h.description)) }
    val annotated = remember(rich) {
        buildAnnotatedString {
            append(rich.text)
            for (s in rich.spans) {
                addStyle(
                    SpanStyle(
                        fontWeight = if (s.bold) FontWeight.Bold else null,
                        fontStyle = if (s.italic) FontStyle.Italic else null
                    ),
                    s.start,
                    s.end
                )
            }
        }
    }
    val prices = priceLines(h.prices)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(h.code) },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 24.sp) } },
                actions = { Heart(fav) { vm.toggleFavorite(h.id) } }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            AsyncImage(
                model = h.photoUrl,
                contentDescription = h.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f)
            )
            Column(Modifier.padding(16.dp)) {
                Text(h.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                val loc = h.locationLine()
                if (loc.isNotEmpty()) Text(loc, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (b in h.badges()) Pill(b)
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { Messaging.openUrl(ctx, h.galleryUrl) },
                        enabled = h.galleryUrl.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Фотогалерея") }
                    Button(
                        onClick = { Messaging.openUrl(ctx, h.videoUrl) },
                        enabled = h.videoUrl.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Видео") }
                }

                Spacer(Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Цена (ориентировочно)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        if (prices.isEmpty()) {
                            Text("Цена по запросу")
                        } else {
                            for (line in prices) Text(line, style = MaterialTheme.typography.bodyLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(vm.settings.priceNote, style = MaterialTheme.typography.bodySmall)
                    }
                }

                val facts = h.facts()
                if (facts.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    for ((k, v) in facts) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(k, modifier = Modifier.weight(1f), color = Color.Gray)
                            Text(v, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (rich.text.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(annotated, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(18.dp))
                Button(onClick = { vm.toggleFavorite(h.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (fav) "♥ В избранном — убрать" else "♡ Добавить в избранное")
                }
                if (vm.favorites.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { vm.push(Screen.Favorites) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Отправить выбранное оператору (${vm.favorites.size})")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/* ======================= избранное и отправка оператору ======================= */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(vm: CatalogViewModel) {
    val ctx = LocalContext.current
    val favs = vm.favoriteHouses()
    val text = buildRequestText(vm.settings, favs, vm.note)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Избранное") },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 24.sp) } },
                actions = {
                    if (favs.isNotEmpty()) TextButton(onClick = { vm.clearFavorites() }) { Text("Очистить") }
                }
            )
        }
    ) { padding ->
        if (favs.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize().padding(24.dp)) {
                Text("Пока ничего не выбрано. Нажимайте ♡ на карточках, а потом отправьте список оператору.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.back() }) { Text("К каталогу") }
            }
        } else {
            LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                item {
                    Text(
                        "Выбрано объектов: ${favs.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                }
                items(favs, key = { it.id }) { h ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { vm.open(h.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = h.photoUrl,
                                contentDescription = h.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(54.dp).height(96.dp)
                            )
                            Column(Modifier.weight(1f).padding(10.dp)) {
                                Text(h.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOf(h.code, h.locationLine()).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                            Text(
                                "✕",
                                fontSize = 22.sp,
                                modifier = Modifier.clickable { vm.toggleFavorite(h.id) }.padding(16.dp)
                            )
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = vm.note,
                        onValueChange = { vm.note = it },
                        label = { Text("Даты заезда, число гостей, пожелания") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Текст сообщения оператору", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Отправить оператору:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (vm.settings.messengers.isEmpty()) {
                        Text(
                            "Контакты оператора пока не загружены. Нажмите «Обновить» на главном экране или отправьте через другое приложение.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    for (m in vm.settings.messengers) {
                        Button(onClick = { Messaging.send(ctx, m, text) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Отправить в ${m.title}")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(onClick = { Messaging.share(ctx, text) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Другой способ (поделиться)…")
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/* ======================= фильтры ======================= */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(
    options: List<Pair<String, String>>,
    selected: Set<String>,
    onChange: (Set<String>) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((key, label) in options) {
            FilterChip(
                selected = key in selected,
                onClick = { onChange(if (key in selected) selected - key else selected + key) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(16.dp))
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterScreen(vm: CatalogViewModel) {
    val allTags = remember(vm.houses) { vm.houses.flatMap { it.tags }.toSet() }
    val highwayOptions = remember(allTags) {
        allTags.filter { isHighwayTag(it) }.sortedBy { prettyHighway(it) }.map { it to prettyHighway(it) }
    }
    val sideOptions = remember(allTags) { SIDE_TAGS.entries.filter { it.key in allTags }.map { it.key to it.value } }
    val areaOptions = remember(allTags) { AREA_TAGS.entries.filter { it.key in allTags }.map { it.key to it.value } }
    val f = vm.filters

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Фильтры") },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 24.sp) } },
                actions = { TextButton(onClick = { vm.filters = Filters() }) { Text("Сбросить") } }
            )
        },
        bottomBar = {
            Button(
                onClick = { vm.back() },
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) { Text("Показать: ${vm.visible().size}") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (highwayOptions.isNotEmpty()) {
                SectionTitle("Шоссе")
                ChipGroup(highwayOptions, f.highways) { vm.filters = vm.filters.copy(highways = it) }
            }
            if (sideOptions.isNotEmpty()) {
                SectionTitle("Сторона света")
                ChipGroup(sideOptions, f.sides) { vm.filters = vm.filters.copy(sides = it) }
            }
            if (areaOptions.isNotEmpty()) {
                SectionTitle("Расположение")
                ChipGroup(areaOptions, f.areas) { vm.filters = vm.filters.copy(areas = it) }
            }

            SectionTitle("Что должно быть")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = f.pool, onClick = { vm.filters = vm.filters.copy(pool = !vm.filters.pool) }, label = { Text("Бассейн") })
                FilterChip(selected = f.sauna, onClick = { vm.filters = vm.filters.copy(sauna = !vm.filters.sauna) }, label = { Text("Баня / сауна") })
                FilterChip(selected = f.wedding, onClick = { vm.filters = vm.filters.copy(wedding = !vm.filters.wedding) }, label = { Text("Для свадеб") })
                FilterChip(selected = f.budget, onClick = { vm.filters = vm.filters.copy(budget = !vm.filters.budget) }, label = { Text("Малобюджетный") })
            }

            SectionTitle("Спален не меньше")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((n, label) in listOf(0 to "Любое", 3 to "3+", 5 to "5+", 8 to "8+", 10 to "10+")) {
                    FilterChip(
                        selected = f.minBedrooms == n,
                        onClick = { vm.filters = vm.filters.copy(minBedrooms = n) },
                        label = { Text(label) }
                    )
                }
            }

            SectionTitle("Цена за сутки до, ₽")
            OutlinedTextField(
                value = f.maxPrice?.toString() ?: "",
                onValueChange = { s ->
                    val digits = s.filter { ch -> ch.isDigit() }.take(7)
                    vm.filters = vm.filters.copy(maxPrice = digits.toIntOrNull())
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("например 30000") }
            )
            Text(
                "Сравнивается с минимальной ценой «от». Объекты без цены не скрываются: цена по запросу.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
