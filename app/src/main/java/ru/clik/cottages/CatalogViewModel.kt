package ru.clik.cottages

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Catalog : Screen
    data class Detail(val id: Int) : Screen
    data object Favorites : Screen
    data object FilterPanel : Screen
}

class CatalogViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(app)

    var houses by mutableStateOf<List<House>>(emptyList())
        private set
    var settings by mutableStateOf(AppSettings.DEFAULT)
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var favorites by mutableStateOf<Set<Int>>(emptySet())
        private set

    var query by mutableStateOf("")
    var filters by mutableStateOf(Filters())
    var sort by mutableStateOf(SortMode.DEFAULT)
    var note by mutableStateOf("")

    private val stack = mutableStateListOf<Screen>(Screen.Catalog)
    val screen: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    private var syncing = false

    init {
        favorites = repo.loadFavorites()
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repo.loadCache() }
            if (cached != null) accept(cached)
            refresh()
        }
    }

    private fun accept(s: Repository.Snapshot) {
        houses = s.houses
        settings = s.settings
        if (s.houses.isNotEmpty()) {
            // убираем из избранного карточки, которых больше нет в каталоге
            val ids = s.houses.map { it.id }.toSet()
            val kept = favorites.filter { it in ids }.toSet()
            if (kept != favorites) {
                favorites = kept
                repo.saveFavorites(kept)
            }
        }
    }

    fun refresh() {
        if (syncing) return
        syncing = true
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val snap = withContext(Dispatchers.IO) { repo.fetch() }
                accept(snap)
            } catch (e: Exception) {
                error = if (houses.isEmpty()) {
                    "Не удалось загрузить каталог. Проверьте интернет и нажмите «Обновить»."
                } else {
                    "Нет связи с сервером — показаны сохранённые данные."
                }
            } finally {
                loading = false
                syncing = false
            }
        }
    }

    fun visible(): List<House> = filterHouses(houses, query, filters, sort)

    fun favoriteHouses(): List<House> =
        houses.filter { it.id in favorites }.sortedWith(compareBy<House> { it.sortOrder }.thenBy { it.id })

    fun toggleFavorite(id: Int) {
        val next = if (id in favorites) favorites - id else favorites + id
        favorites = next
        repo.saveFavorites(next)
    }

    fun clearFavorites() {
        favorites = emptySet()
        repo.saveFavorites(emptySet())
    }

    fun resetFilters() {
        filters = Filters()
        query = ""
    }

    fun open(id: Int) = push(Screen.Detail(id))

    fun push(s: Screen) {
        stack.add(s)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.size - 1)
    }
}
