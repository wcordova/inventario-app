package com.desarrollocreativo.vendedoras.ui.products

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.desarrollocreativo.vendedoras.core.ApiException
import com.desarrollocreativo.vendedoras.data.CatalogRepository
import com.desarrollocreativo.vendedoras.openapi.models.Product
import com.desarrollocreativo.vendedoras.ui.components.AppTextField
import com.desarrollocreativo.vendedoras.ui.components.EmptyState
import com.desarrollocreativo.vendedoras.ui.components.ListRow
import com.desarrollocreativo.vendedoras.ui.components.PrimaryButton
import com.desarrollocreativo.vendedoras.ui.components.ScreenScaffold
import com.desarrollocreativo.vendedoras.ui.components.SearchField
import com.desarrollocreativo.vendedoras.ui.components.SecondaryButton
import com.desarrollocreativo.vendedoras.ui.components.ShowError
import com.desarrollocreativo.vendedoras.ui.theme.AppColors
import com.desarrollocreativo.vendedoras.ui.theme.Space
import com.desarrollocreativo.vendedoras.ui.theme.money
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductListState(
    val query: String = "",
    val items: List<Product> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val loading: Boolean = false,
    val error: String? = null,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class ProductListViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProductListState())
    val state = _state.asStateFlow()
    private val query = MutableStateFlow("")

    init {
        viewModelScope.launch {
            query.debounce(400).collect { load(reset = true) }
        }
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        query.value = value
    }

    fun loadMore() {
        val current = _state.value
        if (current.page >= current.totalPages || current.loading) return
        viewModelScope.launch { load(reset = false) }
    }

    private suspend fun load(reset: Boolean) {
        val page = if (reset) 1 else _state.value.page + 1
        _state.update { it.copy(loading = true, error = null) }
        try {
            val (items, pages) = repository.listProducts(_state.value.query, page)
            _state.update {
                it.copy(
                    items = if (reset) items else it.items + items,
                    page = page,
                    totalPages = pages,
                    loading = false,
                )
            }
        } catch (e: ApiException) {
            _state.update { it.copy(loading = false, error = e.message) }
        }
    }
}

@Composable
fun ProductListScreen(
    canCreate: Boolean,
    canEdit: Boolean,
    onOpen: (Int?) -> Unit,
    viewModel: ProductListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ShowError(state.error, snackbar)
    ScreenScaffold(
        title = "Productos",
        subtitle = "Catálogo de la tienda",
        snackbarHostState = snackbar,
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { onOpen(null) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo producto")
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SearchField(
                value = state.query,
                onValueChange = viewModel::onQuery,
                label = "Buscar título o SKU",
                modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
            )
            if (!state.loading && state.items.isEmpty() && state.error == null) {
                EmptyState(
                    title = "Sin productos",
                    body = "Prueba otra búsqueda o registra uno con el botón +.",
                    icon = Icons.Default.Inventory2,
                    modifier = Modifier.padding(horizontal = Space.screen),
                )
            }
            LazyColumn(Modifier.weight(1f)) {
                items(state.items, key = { it.id ?: it.hashCode() }) { product ->
                    ListRow(
                        title = product.title.orEmpty(),
                        subtitle = if (product.productKind == 2) {
                            "SKU ${product.sku.orEmpty()} · ${product.variants.orEmpty().count { (it.state ?: 1) != 0 }} tallas"
                        } else {
                            "SKU ${product.sku.orEmpty()}"
                        },
                        trailing = money(product.priceGeneral),
                        badge = if (product.productKind == 2) "Tallas" else null,
                        onClick = if (canEdit && product.id != null) {
                            { onOpen(product.id) }
                        } else {
                            null
                        },
                        leading = {
                            if (!product.imagen.isNullOrBlank()) {
                                AsyncImage(
                                    model = product.imagen,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.medium),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(AppColors.blush),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        product.title.orEmpty().take(1).uppercase().ifBlank { "?" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        },
                    )
                }
                item {
                    if (state.loading) {
                        Text(
                            "Cargando…",
                            modifier = Modifier.padding(Space.screen),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (state.page < state.totalPages) {
                        TextButton(onClick = viewModel::loadMore, modifier = Modifier.padding(horizontal = Space.screen)) {
                            Text("Cargar más")
                        }
                    }
                }
            }
        }
    }
}

data class ProductFormState(
    val title: String = "",
    val sku: String = "",
    val price: String = "",
    val imageUrl: String = "",
    val imageUri: Uri? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
    val locked: Boolean = false,
)

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProductFormState())
    val state = _state.asStateFlow()
    private var productId: Int? = null

    fun load(id: Int?) {
        productId = id
        if (id == null) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val product = repository.showProduct(id)
                val locked = product.productKind == 2 || product.productKind == 3
                _state.update {
                    it.copy(
                        title = product.title.orEmpty(),
                        sku = product.sku.orEmpty(),
                        price = (product.priceGeneral ?: 0.0).toString(),
                        imageUrl = product.imagen.orEmpty(),
                        loading = false,
                        locked = locked,
                        error = when (product.productKind) {
                            2 -> "Este modelo se edita en el administrador. En una venta elige la talla."
                            3 -> "La talla hereda nombre, precio e imagen del modelo."
                            else -> null
                        },
                    )
                }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun update(title: String? = null, sku: String? = null, price: String? = null, imageUrl: String? = null, imageUri: Uri? = null) {
        _state.update {
            it.copy(
                title = title ?: it.title,
                sku = sku ?: it.sku,
                price = price ?: it.price,
                imageUrl = imageUrl ?: it.imageUrl,
                imageUri = imageUri ?: it.imageUri,
                error = null,
            )
        }
    }

    fun save() {
        val current = _state.value
        if (current.locked) return
        val price = current.price.replace(",", ".").toDoubleOrNull()
        val url = current.imageUrl.trim()
        if (current.title.isBlank()) {
            _state.update { it.copy(error = "El título es obligatorio.") }
            return
        }
        if (price == null || price < 0) {
            _state.update { it.copy(error = "El precio debe ser un número mayor o igual a 0.") }
            return
        }
        if (url.isNotBlank() && !url.startsWith("http://") && !url.startsWith("https://")) {
            _state.update { it.copy(error = "La URL de la imagen debe empezar con http:// o https://.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                repository.saveProduct(productId, current.title.trim(), current.sku.trim(), price, url, current.imageUri)
                _state.update { it.copy(loading = false, saved = true) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }
}

@Composable
fun ProductFormScreen(productId: Int?, onDone: () -> Unit, viewModel: ProductFormViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.update(imageUri = uri)
    }
    LaunchedEffect(productId) { viewModel.load(productId) }
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    val titleError = state.error?.takeIf { it.contains("título", ignoreCase = true) }
    val priceError = state.error?.takeIf { it.contains("precio", ignoreCase = true) }
    val urlError = state.error?.takeIf { it.contains("URL", ignoreCase = true) }
    val generalError = state.error?.takeIf { titleError == null && priceError == null && urlError == null }
    ScreenScaffold(
        title = if (productId == null) "Nuevo producto" else "Editar producto",
        onBack = onDone,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.tight),
        ) {
            AppTextField(state.title, { viewModel.update(title = it) }, "Título", error = titleError)
            AppTextField(
                state.sku,
                { viewModel.update(sku = it) },
                "SKU",
                supporting = "Si lo dejas vacío, el sistema puede asignar uno.",
            )
            AppTextField(
                state.price,
                { viewModel.update(price = it) },
                "Precio",
                error = priceError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            AppTextField(
                state.imageUrl,
                { viewModel.update(imageUrl = it) },
                "URL de la imagen",
                error = urlError,
                supporting = "Opcional. Debe empezar con http:// o https://.",
            )
            val preview = state.imageUri ?: state.imageUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            if (preview != null) {
                AsyncImage(
                    model = preview,
                    contentDescription = "Vista previa",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(vertical = Space.tight)
                        .clip(MaterialTheme.shapes.large),
                    contentScale = ContentScale.Crop,
                )
            }
            TextButton(onClick = { picker.launch("image/*") }) { Text("Elegir foto") }
            generalError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = Space.tight))
            }
            if (!state.locked) {
                PrimaryButton(
                    text = "Guardar",
                    onClick = viewModel::save,
                    loading = state.loading,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SecondaryButton(
                text = "Cancelar",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().padding(top = Space.tight, bottom = Space.section),
            )
        }
    }
}
