package ru.clik.cottages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val vm: CatalogViewModel = viewModel()
    BackHandler(enabled = vm.canGoBack) { vm.back() }
    when (val s = vm.screen) {
        is Screen.Catalog -> CatalogScreen(vm)
        is Screen.Detail -> DetailScreen(vm, s.id)
        is Screen.Favorites -> FavoritesScreen(vm)
        is Screen.FilterPanel -> FilterScreen(vm)
    }
}
