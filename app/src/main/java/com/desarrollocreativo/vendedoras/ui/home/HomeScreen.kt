package com.desarrollocreativo.vendedoras.ui.home

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.data.CatalogRepository
import com.desarrollocreativo.vendedoras.ui.OfflineScreen
import com.desarrollocreativo.vendedoras.ui.products.ProductFormScreen
import com.desarrollocreativo.vendedoras.ui.products.ProductListScreen
import com.desarrollocreativo.vendedoras.ui.profile.ProfileScreen
import com.desarrollocreativo.vendedoras.ui.sales.MySalesScreen
import com.desarrollocreativo.vendedoras.ui.sales.SaleScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _apiUp = MutableStateFlow<Boolean?>(null)
    val apiUp = _apiUp.asStateFlow()

    fun check() {
        viewModelScope.launch { _apiUp.value = repository.ping() }
    }

    init {
        check()
    }
}

@Composable
fun HomeScreen(
    session: Session,
    onLogout: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val apiUp by viewModel.apiUp.collectAsStateWithLifecycle()
    LaunchedEffect(session.baseUrl) { viewModel.check() }
    if (apiUp == false) {
        OfflineScreen("No hay conexión con el servidor. No se puede vender ni guardar.") {
            viewModel.check()
        }
        return
    }

    val tabs = remember(session.permissions) {
        buildList {
            if (session.can("register_sale")) add(Tab("vender", "Vender", Icons.Default.PointOfSale))
            if (session.can("list_product")) add(Tab("productos", "Productos", Icons.Default.Inventory2))
            if (session.can("list_sale")) add(Tab("ventas", "Mis ventas", Icons.AutoMirrored.Filled.ReceiptLong))
            add(Tab("perfil", "Perfil", Icons.Default.Person))
        }
    }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val showBar = tabs.any { it.route == route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                selectedTextColor = MaterialTheme.colorScheme.tertiary,
                                indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        NavHost(
            navController = nav,
            startDestination = tabs.first().route,
            modifier = Modifier.padding(
                start = padding.calculateStartPadding(layoutDirection),
                end = padding.calculateEndPadding(layoutDirection),
                bottom = padding.calculateBottomPadding(),
            ),
        ) {
            composable("vender") { SaleScreen(session) }
            composable("productos") {
                ProductListScreen(
                    canCreate = session.can("register_product"),
                    canEdit = session.can("edit_product"),
                    onOpen = { id ->
                        nav.navigate(if (id == null) "producto/nuevo" else "producto/$id")
                    },
                )
            }
            composable("producto/nuevo") { ProductFormScreen(productId = null, onDone = { nav.popBackStack() }) }
            composable("producto/{id}") { entry ->
                ProductFormScreen(
                    productId = entry.arguments?.getString("id")?.toIntOrNull(),
                    onDone = { nav.popBackStack() },
                )
            }
            composable("ventas") { MySalesScreen() }
            composable("perfil") { ProfileScreen(session, onLogout) }
        }
    }
}
