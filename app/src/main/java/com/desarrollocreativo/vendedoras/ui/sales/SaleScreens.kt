package com.desarrollocreativo.vendedoras.ui.sales

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyListItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.desarrollocreativo.vendedoras.core.ApiException
import com.desarrollocreativo.vendedoras.core.PosStore
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.data.CatalogRepository
import com.desarrollocreativo.vendedoras.domain.CartLine
import com.desarrollocreativo.vendedoras.domain.allowsDiscount
import com.desarrollocreativo.vendedoras.domain.availableStock
import com.desarrollocreativo.vendedoras.domain.buildLine
import com.desarrollocreativo.vendedoras.domain.maxDiscountAmount
import com.desarrollocreativo.vendedoras.domain.money
import com.desarrollocreativo.vendedoras.domain.isSizeModel
import com.desarrollocreativo.vendedoras.domain.priceFor
import com.desarrollocreativo.vendedoras.domain.sellableSizes
import com.desarrollocreativo.vendedoras.domain.stockSummary
import com.desarrollocreativo.vendedoras.domain.unitChoices
import com.desarrollocreativo.vendedoras.domain.warehouseFor
import com.desarrollocreativo.vendedoras.openapi.models.ClientSearchHit
import com.desarrollocreativo.vendedoras.openapi.models.PaymentInput
import com.desarrollocreativo.vendedoras.openapi.models.Product
import com.desarrollocreativo.vendedoras.openapi.models.Sale
import com.desarrollocreativo.vendedoras.openapi.models.SaleCreateRequest
import com.desarrollocreativo.vendedoras.openapi.models.SaleDetailInput
import com.desarrollocreativo.vendedoras.openapi.models.SaleProductRef
import com.desarrollocreativo.vendedoras.openapi.models.WarehouseOption
import com.desarrollocreativo.vendedoras.ui.components.AppTextField
import com.desarrollocreativo.vendedoras.ui.components.EmptyState
import com.desarrollocreativo.vendedoras.ui.components.ListRow
import com.desarrollocreativo.vendedoras.ui.components.PrimaryButton
import com.desarrollocreativo.vendedoras.ui.components.ScreenScaffold
import com.desarrollocreativo.vendedoras.ui.components.SearchField
import com.desarrollocreativo.vendedoras.ui.components.SectionLabel
import com.desarrollocreativo.vendedoras.ui.components.SelectionCard
import com.desarrollocreativo.vendedoras.ui.components.ShowError
import com.desarrollocreativo.vendedoras.ui.components.StatusChip
import com.desarrollocreativo.vendedoras.ui.components.TotalsBar
import com.desarrollocreativo.vendedoras.ui.theme.AppColors
import com.desarrollocreativo.vendedoras.ui.theme.Space
import com.desarrollocreativo.vendedoras.ui.theme.money as formatMoney
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val methods = listOf("EFECTIVO", "DEPOSITO")

data class SaleUiState(
    val clientQuery: String = "",
    val clients: List<ClientSearchHit> = emptyList(),
    val client: ClientSearchHit? = null,
    val lastClient: ClientSearchHit? = null,
    val productQuery: String = "",
    val products: List<Product> = emptyList(),
    val catalog: List<Product> = emptyList(),
    val favorites: List<Product> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val cart: List<CartLine> = emptyList(),
    val warehouses: List<WarehouseOption> = emptyList(),
    val error: String? = null,
    val saved: Boolean = false,
    val loading: Boolean = false,
    val busyClient: Boolean = false,
    val sizePrompt: Product? = null,
) {
    val gridProducts: List<Product>
        get() = if (productQuery.trim().length >= 2) {
            products
        } else {
            val favIds = favoriteIds
            val favFirst = favorites.filter { it.id != null && it.id in favIds }
            val rest = catalog.filter { it.id == null || it.id !in favIds }
            (favFirst + rest).distinctBy { it.id }
        }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class SaleViewModel @Inject constructor(
    private val repository: CatalogRepository,
    private val posStore: PosStore,
) : ViewModel() {
    private val _state = MutableStateFlow(SaleUiState())
    val state = _state.asStateFlow()
    private var clientJob: Job? = null
    private var productJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { repository.salesConfig() }.onSuccess { config ->
                _state.update { it.copy(warehouses = config.warehouses.orEmpty()) }
            }
        }
        viewModelScope.launch {
            posStore.lastClient.collect { last ->
                _state.update { it.copy(lastClient = last) }
            }
        }
        viewModelScope.launch {
            posStore.favoriteIds.collect { ids ->
                _state.update { it.copy(favoriteIds = ids) }
                if (_state.value.client != null && _state.value.productQuery.length < 2) {
                    refreshFavorites(ids)
                }
            }
        }
    }

    fun onClientQuery(value: String) {
        _state.update { it.copy(clientQuery = value, error = null) }
        clientJob?.cancel()
        clientJob = viewModelScope.launch {
            delay(400)
            if (value.length < 2) {
                _state.update { it.copy(clients = emptyList()) }
                return@launch
            }
            try {
                val clients = repository.searchClients(value)
                _state.update { it.copy(clients = clients) }
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun selectClient(client: ClientSearchHit) {
        _state.update {
            it.copy(
                client = client,
                clients = emptyList(),
                clientQuery = client.fullName.orEmpty(),
                error = null,
            )
        }
        viewModelScope.launch { posStore.saveLastClient(client) }
        loadCatalog()
    }

    fun useLastClient() {
        val last = _state.value.lastClient ?: return
        selectClient(last)
    }

    fun useConsumidorFinal(canCreate: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busyClient = true, error = null) }
            try {
                val matches = (
                    repository.searchClients("C/F") + repository.searchClients("CF") + repository.searchClients("Consumidor")
                    ).distinctBy { it.id }
                val found = matches.firstOrNull {
                    val doc = it.nDocument.orEmpty().trim()
                    doc.equals("C/F", true) || doc.equals("CF", true) || doc.equals("C\\/F", true)
                } ?: matches.firstOrNull {
                    it.fullName.orEmpty().contains("consumidor", ignoreCase = true)
                }
                when {
                    found != null -> selectClient(found)
                    canCreate -> {
                        val created = repository.createClient("Consumidor Final", "C/F", "", 1)
                        selectClient(created)
                    }
                    else -> _state.update {
                        it.copy(error = "No hay cliente C/F. Crea uno o pide permiso de alta.")
                    }
                }
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _state.update { it.copy(busyClient = false) }
            }
        }
    }

    fun clearClient() {
        _state.update {
            it.copy(
                client = null,
                clientQuery = "",
                clients = emptyList(),
                products = emptyList(),
                productQuery = "",
                catalog = emptyList(),
            )
        }
    }

    fun onProductQuery(value: String) {
        _state.update { it.copy(productQuery = value, error = null) }
        productJob?.cancel()
        productJob = viewModelScope.launch {
            delay(350)
            if (value.length < 2) {
                _state.update { it.copy(products = emptyList()) }
                if (_state.value.client != null) loadCatalog()
                return@launch
            }
            try {
                val products = repository.searchProducts(value)
                _state.update { it.copy(products = products) }
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun loadCatalog() {
        viewModelScope.launch {
            try {
                val (items, _) = repository.listProducts("", 1)
                val ids = posStore.favoriteIds.first()
                val favs = ids.mapNotNull { id -> runCatching { repository.showProduct(id) }.getOrNull() }
                _state.update { it.copy(catalog = items, favorites = favs, favoriteIds = ids) }
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    private suspend fun refreshFavorites(ids: Set<Int>) {
        val favs = ids.mapNotNull { id -> runCatching { repository.showProduct(id) }.getOrNull() }
        _state.update { it.copy(favorites = favs) }
    }

    fun toggleFavorite(product: Product) {
        val id = product.id ?: return
        viewModelScope.launch {
            posStore.toggleFavorite(id)
        }
    }

    fun onBarcode(code: String, sucursaleId: Int?) {
        val trimmed = code.trim()
        if (trimmed.isBlank()) return
        if (_state.value.client == null) {
            _state.update { it.copy(error = "Selecciona un cliente antes de escanear.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(error = null) }
            try {
                val products = repository.searchProducts(trimmed)
                val match = products.firstOrNull { it.sku.equals(trimmed, ignoreCase = true) }
                    ?: products.firstOrNull()
                if (match == null) {
                    _state.update { it.copy(error = "No hay producto con código $trimmed") }
                    return@launch
                }
                if (match.isSizeModel()) {
                    _state.update { it.copy(sizePrompt = match, error = null) }
                    return@launch
                }
                val units = unitChoices(match)
                val unitId = units.firstOrNull()?.first
                if (unitId == null) {
                    _state.update { it.copy(error = "El producto no tiene unidad configurada.") }
                    return@launch
                }
                // Escaneo rápido: +1 sin diálogo (descuento 0; ajustar qty en carrito)
                addProduct(match, 1.0, unitId, sucursaleId, 0.0, fromScan = true)
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun addProduct(
        product: Product,
        quantity: Double,
        unitId: Int,
        sucursaleId: Int?,
        discount: Double,
        fromScan: Boolean = false,
    ) {
        val current = _state.value
        if (product.isSizeModel()) {
            _state.update { it.copy(sizePrompt = product, error = "Elige una talla. El modelo no se vende.") }
            return
        }
        if (current.client == null) {
            _state.update { it.copy(error = "Selecciona un cliente antes de agregar productos.") }
            return
        }
        if (quantity <= 0) {
            _state.update { it.copy(error = "La cantidad debe ser mayor a 0.") }
            return
        }
        val existingIndex = current.cart.indexOfFirst { it.product.id == product.id && it.unitId == unitId }
        if (existingIndex >= 0) {
            changeQuantity(existingIndex, quantity, sucursaleId)
            _state.update { it.copy(products = emptyList(), productQuery = "", error = null) }
            return
        }
        val units = unitChoices(product)
        val unitName = units.firstOrNull { it.first == unitId }?.second ?: "Unidad"
        val warehouseId = warehouseFor(product, current.warehouses, sucursaleId, unitId)
        if (warehouseId == null) {
            _state.update { it.copy(error = "Este producto no tiene almacén para la sucursal.") }
            return
        }
        if (product.disponibilidad == 2 && availableStock(product, warehouseId, unitId) < quantity) {
            val stock = availableStock(product, warehouseId, unitId)
            _state.update { it.copy(error = "Stock insuficiente para '${product.title}'. Disponible: $stock") }
            return
        }
        val typeClient = current.client.typeClient ?: 1
        val price = priceFor(product, typeClient, unitId, sucursaleId)
        val unitDiscount = if (allowsDiscount(product) && !fromScan) discount.money().coerceAtLeast(0.0) else 0.0
        val max = maxDiscountAmount(product, price)
        if (unitDiscount > max) {
            _state.update {
                it.copy(error = "El descuento máximo de '${product.title}' es Q ${"%.2f".format(max)} por unidad.")
            }
            return
        }
        if (unitDiscount > price) {
            _state.update { it.copy(error = "El descuento no puede ser mayor al precio.") }
            return
        }
        val line = buildLine(product, unitId, unitName, warehouseId, quantity, price, unitDiscount)
        _state.update { it.copy(cart = it.cart + line, products = emptyList(), productQuery = "", error = null) }
    }

    fun changeQuantity(index: Int, delta: Double, sucursaleId: Int?) {
        val current = _state.value
        val line = current.cart.getOrNull(index) ?: return
        val newQty = (line.quantity + delta).money()
        if (newQty <= 0) {
            removeLine(index)
            return
        }
        if (line.product.disponibilidad == 2 && availableStock(line.product, line.warehouseId, line.unitId) < newQty) {
            val stock = availableStock(line.product, line.warehouseId, line.unitId)
            _state.update { it.copy(error = "Stock insuficiente. Disponible: $stock") }
            return
        }
        val rebuilt = buildLine(
            product = line.product,
            unitId = line.unitId,
            unitName = line.unitName,
            warehouseId = line.warehouseId,
            quantity = newQty,
            price = line.price,
            discount = line.discount,
        )
        _state.update {
            it.copy(
                cart = it.cart.mapIndexed { i, item -> if (i == index) rebuilt else item },
                error = null,
            )
        }
    }

    fun promptSize(product: Product) {
        _state.update { it.copy(sizePrompt = product, error = null) }
    }

    fun dismissSize() {
        _state.update { it.copy(sizePrompt = null) }
    }

    fun removeLine(index: Int) {
        _state.update { it.copy(cart = it.cart.filterIndexed { i, _ -> i != index }) }
    }

    fun createClient(name: String, document: String, phone: String, typeClient: Int) {
        viewModelScope.launch {
            try {
                val client = repository.createClient(name, document, phone, typeClient)
                selectClient(client)
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun charge(contado: Boolean, method: String, paid: Double) {
        val current = _state.value
        val client = current.client
        val clientId = client?.id
        if (client == null || clientId == null) {
            _state.update { it.copy(error = "Selecciona un cliente.") }
            return
        }
        if (current.cart.isEmpty()) {
            _state.update { it.copy(error = "Agrega al menos un producto.") }
            return
        }
        val total = current.cart.sumOf { it.lineTotal }.money()
        val igv = current.cart.sumOf { it.igvUnit * it.quantity }.money()
        val subtotal = current.cart.sumOf { it.price * it.quantity }.money()
        val discountTotal = current.cart.sumOf { it.discountTotal }.money()
        val paidOut = if (contado) total else paid.money()
        if (paidOut < 0 || paidOut > total) {
            _state.update { it.copy(error = "El pago no puede ser mayor al total ni negativo.") }
            return
        }
        val statePayment = when {
            paidOut == 0.0 -> 1
            paidOut < total -> 2
            else -> 3
        }
        val payments = if (paidOut == 0.0) {
            emptyList()
        } else {
            listOf(PaymentInput(methodPayment = method, amount = paidOut))
        }
        val details = current.cart.map { line ->
            SaleDetailInput(
                product = SaleProductRef(
                    id = line.product.id ?: 0,
                    productCategorieId = line.product.productCategorieId,
                ),
                unitId = line.unitId,
                warehouseId = line.warehouseId,
                quantity = line.quantity,
                price = line.price,
                discount = line.discount,
                subtotal = line.lineSubtotal,
                igv = line.igvUnit,
                total = line.lineTotal,
            )
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                repository.createSale(
                    SaleCreateRequest(
                        clientId = clientId,
                        typeClient = client.typeClient ?: 1,
                        subtotal = subtotal,
                        discount = discountTotal,
                        total = total,
                        igv = igv,
                        stateSale = 1,
                        statePayment = statePayment,
                        debt = (total - paidOut).money(),
                        paidOut = paidOut,
                        saleDetails = details,
                        payments = payments,
                        description = "",
                    ),
                )
                _state.update {
                    it.copy(
                        cart = emptyList(),
                        saved = true,
                        loading = false,
                        client = client,
                        lastClient = client,
                        productQuery = "",
                        products = emptyList(),
                    )
                }
                loadCatalog()
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun dismissSaved() {
        _state.update { it.copy(saved = false) }
    }

    fun notify(message: String) {
        _state.update { it.copy(error = message) }
    }
}

@Composable
fun SaleScreen(session: Session, viewModel: SaleViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(false) }
    var clientDialog by remember { mutableStateOf(false) }
    var pendingProduct by remember { mutableStateOf<Product?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val total = state.cart.sumOf { it.lineTotal }
    val igv = state.cart.sumOf { it.igvUnit * it.quantity }
    val discountTotal = state.cart.sumOf { it.discountTotal }
    ShowError(if (sheet) null else state.error, snackbar)
    LaunchedEffect(state.saved) {
        if (state.saved) sheet = false
    }
    ScreenScaffold(
        title = session.sucursaleName?.takeIf { it.isNotBlank() } ?: "Vender",
        subtitle = "Nueva venta",
        accent = true,
        snackbarHostState = snackbar,
        actions = {
            if (state.client != null) {
                IconButton(
                    onClick = {
                        val activity = context as? Activity
                        if (activity == null) {
                            viewModel.notify("No se pudo abrir el escáner.")
                            return@IconButton
                        }
                        startBarcodeScan(
                            activity = activity,
                            onCode = { code -> viewModel.onBarcode(code, session.sucursaleId) },
                            onError = viewModel::notify,
                        )
                    },
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                ) {
                    Icon(
                        Icons.Default.QrCodeScanner,
                        contentDescription = "Escanear código",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        bottomBar = {
            if (state.client != null) {
                val discountLabel = if (discountTotal > 0) " · Desc. ${formatMoney(discountTotal)}" else ""
                val countLabel = if (state.cart.isEmpty()) "Sin productos" else "${state.cart.size} ítem(s)"
                TotalsBar(
                    label = "IGV ${formatMoney(igv)}$discountLabel · $countLabel",
                    amount = formatMoney(total),
                    action = "Cobrar",
                    onAction = { sheet = true },
                    enabled = state.cart.isNotEmpty() && !state.loading,
                )
            }
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Cliente") }
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (state.client != null) {
                    SelectionCard(
                        title = state.client!!.fullName.orEmpty(),
                        subtitle = "${state.client!!.nDocument.orEmpty()} · ${if (state.client!!.typeClient == 2) "Empresa" else "Final"}",
                        initials = personInitials(state.client!!.fullName.orEmpty()),
                        onClear = viewModel::clearClient,
                    )
                } else {
                    Column {
                        Row(
                            Modifier.padding(horizontal = Space.screen),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.useConsumidorFinal(session.can("register_client")) },
                                enabled = !state.busyClient,
                                label = { Text("Cliente C/F") },
                            )
                            if (state.lastClient != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = viewModel::useLastClient,
                                    label = {
                                        Text(
                                            "Último: ${state.lastClient!!.fullName.orEmpty().take(18)}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                        SearchField(
                            value = state.clientQuery,
                            onValueChange = viewModel::onClientQuery,
                            label = "Buscar por nombre o documento",
                            supporting = "Escribe al menos 2 caracteres.",
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
                        )
                        if (session.can("register_client")) {
                            TextButton(
                                onClick = { clientDialog = true },
                                modifier = Modifier.padding(horizontal = Space.screen),
                            ) {
                                Text("Crear cliente nuevo")
                            }
                        }
                    }
                }
            }
            if (state.client == null) {
                items(
                    items = state.clients,
                    span = { GridItemSpan(maxLineSpan) },
                    key = { "c-${it.id}" },
                ) { client ->
                    ListRow(
                        title = client.fullName.orEmpty(),
                        subtitle = client.nDocument.orEmpty(),
                        onClick = { viewModel.selectClient(client) },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionLabel(
                    "Productos",
                    trailing = {
                        if (state.client != null) {
                            TextButton(onClick = {
                                val activity = context as? Activity
                                if (activity == null) {
                                    viewModel.notify("No se pudo abrir el escáner.")
                                    return@TextButton
                                }
                                startBarcodeScan(
                                    activity = activity,
                                    onCode = { code -> viewModel.onBarcode(code, session.sucursaleId) },
                                    onError = viewModel::notify,
                                )
                            }) {
                                Text("Escanear")
                            }
                        }
                    },
                )
            }
            if (state.client != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchField(
                        value = state.productQuery,
                        onValueChange = viewModel::onProductQuery,
                        label = "Buscar o escanear SKU",
                        supporting = "Toca una foto para agregar. Si tiene tallas, elige una.",
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
                    )
                }
                if (state.gridProducts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            title = "Sin productos para mostrar",
                            body = "Busca por nombre/SKU, marca favoritos o escanea un código.",
                            icon = Icons.Default.PointOfSale,
                            modifier = Modifier.padding(horizontal = Space.screen),
                        )
                    }
                }
                items(state.gridProducts, key = { "p-${it.id}-${it.sku}" }) { product ->
                    ProductCard(
                        product = product,
                        favorite = product.id != null && product.id in state.favoriteIds,
                        onToggleFavorite = { viewModel.toggleFavorite(product) },
                        onClick = {
                            if (product.isSizeModel()) viewModel.promptSize(product) else pendingProduct = product
                        },
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = "Elige un cliente",
                        body = "Usa C/F, el último cliente o búscala para empezar a vender.",
                        icon = Icons.Default.PointOfSale,
                        modifier = Modifier.padding(horizontal = Space.screen),
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionLabel(
                    "Carrito",
                    trailing = {
                        if (state.cart.isNotEmpty()) {
                            StatusChip("${state.cart.size}", emphasis = true)
                        }
                    },
                )
            }
            itemsIndexed(
                items = state.cart,
                span = { _, _ -> GridItemSpan(maxLineSpan) },
                key = { index, line -> "cart-${line.product.id}-${line.unitId}-$index" },
            ) { index, line ->
                CartLineRow(
                    line = line,
                    onMinus = { viewModel.changeQuantity(index, -1.0, session.sucursaleId) },
                    onPlus = { viewModel.changeQuantity(index, 1.0, session.sucursaleId) },
                    onRemove = { viewModel.removeLine(index) },
                )
            }
            if (state.cart.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "El carrito está vacío.",
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (clientDialog) {
        ClientDialog(
            onDismiss = { clientDialog = false },
            onSave = { name, document, phone, type ->
                viewModel.createClient(name, document, phone, type)
                clientDialog = false
            },
        )
    }
    state.sizePrompt?.let { model ->
        SizeDialog(
            product = model,
            onDismiss = viewModel::dismissSize,
            onPick = { variant ->
                viewModel.dismissSize()
                pendingProduct = variant
            },
        )
    }
    pendingProduct?.let { product ->
        QuantityDialog(
            product = product,
            typeClient = state.client?.typeClient ?: 1,
            sucursaleId = session.sucursaleId,
            onDismiss = { pendingProduct = null },
            onAdd = { qty, unitId, discount ->
                viewModel.addProduct(product, qty, unitId, session.sucursaleId, discount)
                pendingProduct = null
            },
        )
    }
    if (sheet) {
        ChargeSheet(
            total = total,
            discountTotal = discountTotal,
            loading = state.loading,
            error = state.error,
            onDismiss = { sheet = false },
            onConfirm = { contado, method, paid ->
                viewModel.charge(contado, method, paid)
            },
        )
    }
    if (state.saved) {
        com.desarrollocreativo.vendedoras.ui.components.ConfirmDialog(
            title = "Venta registrada",
            body = "Lista para la siguiente. El cliente se mantiene seleccionado.",
            confirmLabel = "Seguir vendiendo",
            dismissLabel = "Cerrar",
            onConfirm = { viewModel.dismissSaved() },
            onDismiss = { viewModel.dismissSaved() },
        )
    }
}

private fun personInitials(name: String): String =
    name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

private fun startBarcodeScan(
    activity: Activity,
    onCode: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_CODE_39,
            Barcode.FORMAT_QR_CODE,
        )
        .enableAutoZoom()
        .build()
    val scanner = GmsBarcodeScanning.getClient(activity, options)
    scanner.startScan()
        .addOnSuccessListener { barcode ->
            val value = barcode.rawValue?.trim().orEmpty()
            if (value.isEmpty()) onError("Código vacío.") else onCode(value)
        }
        .addOnFailureListener { error ->
            onError(error.message ?: "No se pudo escanear. ¿Play Services actualizado?")
        }
}

@Composable
private fun ProductCard(
    product: Product,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column {
            Box {
                if (!product.imagen.isNullOrBlank()) {
                    AsyncImage(
                        model = product.imagen,
                        contentDescription = product.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(AppColors.blush),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            product.title.orEmpty().take(1).uppercase().ifBlank { "?" },
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    Text(
                        formatMoney(product.priceGeneral),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorito",
                        tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    product.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (product.isSizeModel()) {
                    StatusChip("Tallas", emphasis = true)
                } else if (!product.sku.isNullOrBlank()) {
                    Text(
                        product.sku.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CartLineRow(
    line: CartLine,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onRemove: () -> Unit,
) {
    val discountPart = if (line.discount > 0) " · −${formatMoney(line.discount)}" else ""
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = 6.dp),
    ) {
        Row(
            Modifier.padding(horizontal = Space.mid, vertical = Space.mid),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(line.product.title.orEmpty(), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(
                    "${formatMoney(line.price)} c/u$discountPart · ${line.unitName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(formatMoney(line.lineTotal), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinus) {
                    Icon(Icons.Default.Remove, contentDescription = "Menos")
                }
                Text(
                    line.quantity.toInt().takeIf { it.toDouble() == line.quantity }?.toString()
                        ?: line.quantity.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = onPlus) {
                    Icon(Icons.Default.Add, contentDescription = "Más")
                }
            }
            TextButton(onClick = onRemove) { Text("Quitar") }
        }
    }
}

@Composable
private fun ClientDialog(onDismiss: () -> Unit, onSave: (String, String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var document by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var company by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var documentError by remember { mutableStateOf<String?>(null) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo cliente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppTextField(name, { name = it; nameError = null }, "Nombre", error = nameError)
                AppTextField(
                    document,
                    { document = it; documentError = null },
                    "Documento",
                    error = documentError,
                    supporting = "Puede repetirse. Si no tiene NIT, usa C/F.",
                )
                AppTextField(phone, { phone = it }, "Teléfono", supporting = "Opcional.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !company, onClick = { company = false }, label = { Text("Cliente final") })
                    FilterChip(selected = company, onClick = { company = true }, label = { Text("Empresa") })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val missingName = name.isBlank()
                val missingDoc = document.isBlank()
                nameError = if (missingName) "El nombre es obligatorio." else null
                documentError = if (missingDoc) "El documento es obligatorio." else null
                if (!missingName && !missingDoc) {
                    onSave(name.trim(), document.trim(), phone.trim(), if (company) 2 else 1)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SizeDialog(
    product: Product,
    onDismiss: () -> Unit,
    onPick: (Product) -> Unit,
) {
    val sizes = product.sellableSizes()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.title.orEmpty()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Elige la talla. El modelo no se vende.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (sizes.isEmpty()) {
                    Text("Este modelo no tiene tallas activas.")
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sizes.forEach { size ->
                            FilterChip(
                                selected = false,
                                onClick = { onPick(size) },
                                label = { Text("Talla ${size.sizeLabel.orEmpty()} · ${stockSummary(size)}") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun QuantityDialog(
    product: Product,
    typeClient: Int,
    sucursaleId: Int?,
    onDismiss: () -> Unit,
    onAdd: (Double, Int, Double) -> Unit,
) {
    val units = unitChoices(product)
    var unitId by remember { mutableStateOf(units.firstOrNull()?.first ?: 0) }
    var quantity by remember { mutableStateOf("1") }
    var discount by remember { mutableStateOf("") }
    var quantityError by remember { mutableStateOf<String?>(null) }
    var discountError by remember { mutableStateOf<String?>(null) }
    val price = priceFor(product, typeClient, unitId, sucursaleId)
    val canDiscount = allowsDiscount(product)
    val maxDiscount = maxDiscountAmount(product, price)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.title.orEmpty()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Precio ${formatMoney(price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (units.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        units.forEach { (id, name) ->
                            FilterChip(selected = unitId == id, onClick = { unitId = id }, label = { Text(name) })
                        }
                    }
                } else {
                    Text(units.firstOrNull()?.second ?: "Sin unidad", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AppTextField(
                    value = quantity,
                    onValueChange = { quantity = it; quantityError = null },
                    label = "Cantidad",
                    error = quantityError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (canDiscount) {
                    AppTextField(
                        value = discount,
                        onValueChange = { discount = it; discountError = null },
                        label = "Descuento por unidad",
                        error = discountError,
                        supporting = "Máximo ${formatMoney(maxDiscount)} (${product.maxDiscount?.toInt() ?: 0}% del precio). Opcional.",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val qty = quantity.replace(",", ".").toDoubleOrNull()
                val disc = discount.replace(",", ".").toDoubleOrNull() ?: 0.0
                quantityError = if (qty == null || qty <= 0) "La cantidad debe ser mayor a 0." else null
                discountError = when {
                    !canDiscount && disc > 0 -> "Este producto no admite descuento."
                    disc < 0 -> "El descuento no puede ser negativo."
                    disc > maxDiscount -> "Máximo ${formatMoney(maxDiscount)} por unidad."
                    disc > price -> "No puede superar el precio."
                    else -> null
                }
                if (quantityError == null && discountError == null && qty != null) {
                    onAdd(qty, unitId, if (canDiscount) disc else 0.0)
                }
            }) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChargeSheet(
    total: Double,
    discountTotal: Double,
    loading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, String, Double) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var credit by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf(methods.first()) }
    var paid by remember { mutableStateOf("") }
    var paidError by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.padding(horizontal = Space.screen, vertical = Space.tight).imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Cobrar venta", style = MaterialTheme.typography.titleLarge)
            Text(formatMoney(total), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            if (discountTotal > 0) {
                Text(
                    "Descuento aplicado ${formatMoney(discountTotal)}",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                "Al confirmar, se guarda la venta y se descuenta stock.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("Forma de pago", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !credit, onClick = { credit = false }, label = { Text("Contado") })
                FilterChip(selected = credit, onClick = { credit = true }, label = { Text("Crédito") })
            }
            if (credit) {
                AppTextField(
                    value = paid,
                    onValueChange = { paid = it; paidError = null },
                    label = "Pago inicial",
                    error = paidError,
                    supporting = "Puede ser 0 o un abono menor al total.",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.forEach { item ->
                    FilterChip(selected = method == item, onClick = { method = item }, label = { Text(item) })
                }
            }
            PrimaryButton(
                text = "Registrar venta",
                loading = loading,
                modifier = Modifier.fillMaxWidth().padding(bottom = Space.section),
                onClick = {
                    val amount = if (credit) paid.replace(",", ".").toDoubleOrNull() ?: 0.0 else total
                    if (credit && amount > total) {
                        paidError = "El abono no puede ser mayor al total."
                    } else {
                        onConfirm(!credit, method, amount)
                    }
                },
            )
        }
    }
}

data class MySalesState(
    val todayOnly: Boolean = true,
    val items: List<Sale> = emptyList(),
    val error: String? = null,
    val loading: Boolean = false,
)

@HiltViewModel
class MySalesViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MySalesState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun toggle(today: Boolean) {
        _state.update { it.copy(todayOnly = today) }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val (items, _) = if (_state.value.todayOnly) {
                    repository.listSales(today, today, 1)
                } else {
                    repository.listSales(null, null, 1)
                }
                _state.update { it.copy(items = items, loading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }
}

@Composable
fun MySalesScreen(viewModel: MySalesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ShowError(state.error, snackbar)
    ScreenScaffold(
        title = "Mis ventas",
        subtitle = if (state.todayOnly) "Resumen del día" else "Últimas registradas",
        snackbarHostState = snackbar,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = state.todayOnly, onClick = { viewModel.toggle(true) }, label = { Text("Hoy") })
                FilterChip(selected = !state.todayOnly, onClick = { viewModel.toggle(false) }, label = { Text("Recientes") })
            }
            if (state.loading) {
                Text(
                    "Cargando…",
                    modifier = Modifier.padding(horizontal = Space.screen),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (state.items.isEmpty() && state.error == null) {
                EmptyState(
                    title = if (state.todayOnly) "Sin ventas hoy" else "Sin ventas recientes",
                    body = "Cuando registres una venta, aparecerá aquí.",
                    icon = Icons.Default.PointOfSale,
                    modifier = Modifier.padding(horizontal = Space.screen),
                )
            }
            LazyColumn(Modifier.weight(1f)) {
                lazyListItems(state.items, key = { it.id ?: it.hashCode() }) { sale ->
                    ListRow(
                        title = sale.client?.fullName ?: "Cliente",
                        subtitle = sale.createdAt.orEmpty(),
                        trailing = formatMoney(sale.total),
                        badge = paymentLabel(sale.statePayment),
                    )
                }
            }
        }
    }
}

private fun paymentLabel(state: Int?): String = when (state) {
    3 -> "Pagado"
    2 -> "Pago parcial"
    else -> "Pendiente"
}
