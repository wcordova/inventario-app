package com.desarrollocreativo.vendedoras.ui.sales

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.desarrollocreativo.vendedoras.core.ApiException
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.data.CatalogRepository
import com.desarrollocreativo.vendedoras.domain.CartLine
import com.desarrollocreativo.vendedoras.domain.allowsDiscount
import com.desarrollocreativo.vendedoras.domain.availableStock
import com.desarrollocreativo.vendedoras.domain.buildLine
import com.desarrollocreativo.vendedoras.domain.maxDiscountAmount
import com.desarrollocreativo.vendedoras.domain.money
import com.desarrollocreativo.vendedoras.domain.priceFor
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
import com.desarrollocreativo.vendedoras.ui.theme.Space
import com.desarrollocreativo.vendedoras.ui.theme.money as formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val methods = listOf("EFECTIVO", "DEPOSITO")

data class SaleUiState(
    val clientQuery: String = "",
    val clients: List<ClientSearchHit> = emptyList(),
    val client: ClientSearchHit? = null,
    val productQuery: String = "",
    val products: List<Product> = emptyList(),
    val cart: List<CartLine> = emptyList(),
    val warehouses: List<WarehouseOption> = emptyList(),
    val error: String? = null,
    val saved: Boolean = false,
    val loading: Boolean = false,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SaleViewModel @Inject constructor(
    private val repository: CatalogRepository,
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
        _state.update { it.copy(client = client, clients = emptyList(), clientQuery = client.fullName.orEmpty()) }
    }

    fun clearClient() {
        _state.update { it.copy(client = null, clientQuery = "", clients = emptyList(), products = emptyList(), productQuery = "") }
    }

    fun onProductQuery(value: String) {
        _state.update { it.copy(productQuery = value, error = null) }
        productJob?.cancel()
        productJob = viewModelScope.launch {
            delay(400)
            if (value.length < 2) {
                _state.update { it.copy(products = emptyList()) }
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

    fun addProduct(product: Product, quantity: Double, unitId: Int, sucursaleId: Int?, discount: Double) {
        val current = _state.value
        if (current.client == null) {
            _state.update { it.copy(error = "Selecciona un cliente antes de agregar productos.") }
            return
        }
        if (quantity <= 0) {
            _state.update { it.copy(error = "La cantidad debe ser mayor a 0.") }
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
            _state.update { it.copy(error = "Stock insuficiente para '${product.title}'. Disponible: $stock, solicitado: $quantity") }
            return
        }
        if (current.cart.any { it.product.id == product.id && it.unitId == unitId }) {
            _state.update { it.copy(error = "Ese producto y unidad ya están en el carrito.") }
            return
        }
        val typeClient = current.client.typeClient ?: 1
        val price = priceFor(product, typeClient, unitId, sucursaleId)
        val unitDiscount = if (allowsDiscount(product)) discount.money().coerceAtLeast(0.0) else 0.0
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
                _state.update { SaleUiState(warehouses = current.warehouses, saved = true) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun dismissSaved() {
        _state.update { it.copy(saved = false) }
    }
}

@Composable
fun SaleScreen(session: Session, viewModel: SaleViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(false) }
    var clientDialog by remember { mutableStateOf(false) }
    var pendingProduct by remember { mutableStateOf<Product?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val total = state.cart.sumOf { it.lineTotal }
    val igv = state.cart.sumOf { it.igvUnit * it.quantity }
    val discountTotal = state.cart.sumOf { it.discountTotal }
    ShowError(if (sheet) null else state.error, snackbar)
    LaunchedEffect(state.saved) {
        if (state.saved) sheet = false
    }
    ScreenScaffold(
        title = "Vender",
        subtitle = session.sucursaleName ?: "Nueva venta",
        snackbarHostState = snackbar,
        bottomBar = {
            if (state.cart.isNotEmpty()) {
                val discountLabel = if (discountTotal > 0) " · Desc. ${formatMoney(discountTotal)}" else ""
                TotalsBar(
                    label = "IGV ${formatMoney(igv)}$discountLabel · ${state.cart.size} ítem(s)",
                    amount = formatMoney(total),
                    action = "Cobrar",
                    onAction = { sheet = true },
                    enabled = !state.loading,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
        ) {
            item { SectionLabel("1 · Cliente") }
            item {
                if (state.client != null) {
                    SelectionCard(
                        title = state.client!!.fullName.orEmpty(),
                        subtitle = "${state.client!!.nDocument.orEmpty()} · ${if (state.client!!.typeClient == 2) "Empresa" else "Final"}",
                        onClear = viewModel::clearClient,
                    )
                } else {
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
            if (state.client == null) {
                items(state.clients) { client ->
                    ListRow(
                        title = client.fullName.orEmpty(),
                        subtitle = client.nDocument.orEmpty(),
                        onClick = { viewModel.selectClient(client) },
                    )
                }
            }
            item { SectionLabel("2 · Productos") }
            item {
                SearchField(
                    value = state.productQuery,
                    onValueChange = viewModel::onProductQuery,
                    label = "Buscar producto o SKU",
                    enabled = state.client != null,
                    supporting = if (state.client == null) "Primero elige un cliente." else "Toca un resultado para agregar.",
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.tight),
                )
            }
            items(state.products) { product ->
                ListRow(
                    title = product.title.orEmpty(),
                    subtitle = "SKU ${product.sku.orEmpty()}",
                    trailing = formatMoney(product.priceGeneral),
                    onClick = { pendingProduct = product },
                )
            }
            item {
                SectionLabel(
                    "3 · Carrito",
                    trailing = {
                        if (state.cart.isNotEmpty()) {
                            StatusChip("${state.cart.size}", emphasis = true)
                        }
                    },
                )
            }
            if (state.cart.isEmpty() && state.products.isEmpty() && state.clients.isEmpty()) {
                item {
                    EmptyState(
                        title = "Lista para vender",
                        body = "Elige cliente → agrega productos → cobra en contado o crédito.",
                        icon = Icons.Default.PointOfSale,
                        modifier = Modifier.padding(horizontal = Space.screen),
                    )
                }
            }
            items(state.cart) { line ->
                val discountPart = if (line.discount > 0) " · −${formatMoney(line.discount)} desc." else ""
                ListRow(
                    title = line.product.title.orEmpty(),
                    subtitle = "${line.quantity} ${line.unitName} · ${formatMoney(line.price)} c/u$discountPart",
                    trailing = formatMoney(line.lineTotal),
                    action = "Quitar",
                    onAction = { viewModel.removeLine(state.cart.indexOf(line)) },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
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
            body = "Ya quedó guardada. Puedes empezar otra.",
            confirmLabel = "Nueva venta",
            dismissLabel = "Cerrar",
            onConfirm = {
                sheet = false
                viewModel.dismissSaved()
            },
            onDismiss = {
                sheet = false
                viewModel.dismissSaved()
            },
        )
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
                items(state.items, key = { it.id ?: it.hashCode() }) { sale ->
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
