package com.desarrollocreativo.vendedoras.domain

import com.desarrollocreativo.vendedoras.openapi.models.Product
import com.desarrollocreativo.vendedoras.openapi.models.WarehouseOption
import kotlin.math.round

fun Double.money(): Double = round(this * 100.0) / 100.0

data class CartLine(
    val product: Product,
    val unitId: Int,
    val unitName: String,
    val warehouseId: Int,
    val quantity: Double,
    val price: Double,
    /** Descuento monetario por unidad (misma semántica que admin). */
    val discount: Double,
    val igvUnit: Double,
    /** Precio unitario neto: price - discount + igv. */
    val lineSubtotal: Double,
    /** lineSubtotal × quantity. */
    val lineTotal: Double,
) {
    val discountTotal: Double get() = (discount * quantity).money()
}

fun unitChoices(product: Product): List<Pair<Int, String>> {
    val fromStock = product.warehouses.orEmpty().mapNotNull { row ->
        val id = row.unitId ?: return@mapNotNull null
        id to (row.unit?.name ?: "Unidad $id")
    }
    val fromPrice = product.wallets.orEmpty().mapNotNull { row ->
        val id = row.unitId ?: return@mapNotNull null
        id to (row.unit?.name ?: "Unidad $id")
    }
    return (fromStock + fromPrice).distinctBy { it.first }
}

fun priceFor(product: Product, typeClient: Int, unitId: Int, sucursaleId: Int?): Double {
    val wallets = product.wallets.orEmpty()
    wallets.firstOrNull { it.typeClient == typeClient && it.unitId == unitId && it.sucursaleId == sucursaleId }
        ?.price?.let { return it }
    wallets.firstOrNull { it.typeClient == typeClient && it.unitId == unitId && it.sucursaleId == null }
        ?.price?.let { return it }
    return if (typeClient == 2) product.priceCompany ?: 0.0 else product.priceGeneral ?: 0.0
}

fun warehouseFor(
    product: Product,
    warehouses: List<WarehouseOption>,
    sucursaleId: Int?,
    unitId: Int,
): Int? {
    val branch = warehouses.filter { sucursaleId == null || it.sucursaleId == sucursaleId }.mapNotNull { it.id }
    val rows = product.warehouses.orEmpty()
    val match = rows.firstOrNull { row ->
        row.unitId == unitId && row.warehouseId != null && (branch.isEmpty() || row.warehouseId in branch)
    }
    return match?.warehouseId ?: branch.firstOrNull() ?: rows.firstOrNull { it.unitId == unitId }?.warehouseId
}

fun allowsDiscount(product: Product): Boolean = product.isDiscount == 2

/** Monto máximo de descuento por unidad (max_discount es porcentaje del precio). */
fun maxDiscountAmount(product: Product, price: Double): Double {
    if (!allowsDiscount(product)) return 0.0
    val percent = product.maxDiscount ?: 0.0
    return (price * (percent / 100.0)).money()
}

/**
 * Alineado a admin (`sales/add.vue`):
 * IGV sobre precio; subtotal unitario = price - discount + igv; total = subtotal × qty.
 */
fun buildLine(
    product: Product,
    unitId: Int,
    unitName: String,
    warehouseId: Int,
    quantity: Double,
    price: Double,
    discount: Double = 0.0,
): CartLine {
    val unitPrice = price.money()
    val unitDiscount = discount.money().coerceAtLeast(0.0)
    val iva = if (product.taxSelected == 2) 0.0 else (product.importeIva ?: 0.0)
    val igv = (unitPrice * (iva / 100.0)).money()
    val subtotal = (unitPrice - unitDiscount + igv).money()
    val total = (subtotal * quantity).money()
    return CartLine(
        product = product,
        unitId = unitId,
        unitName = unitName,
        warehouseId = warehouseId,
        quantity = quantity,
        price = unitPrice,
        discount = unitDiscount,
        igvUnit = igv,
        lineSubtotal = subtotal,
        lineTotal = total,
    )
}

fun Product.isSizeModel(): Boolean = productKind == 2

fun Product.sellableSizes(): List<Product> {
    return variants.orEmpty().filter { (it.state ?: 1) != 0 && it.id != null }
}

fun stockSummary(product: Product): String {
    val total = product.warehouses.orEmpty().sumOf { it.stock ?: 0.0 }
    val unit = product.warehouses.orEmpty().firstOrNull()?.unit?.name
    val label = if (unit.isNullOrBlank() || unit.equals("Unidad", ignoreCase = true)) "Unidad(es)" else unit
    val qty = if (total % 1.0 == 0.0) total.toInt().toString() else total.toString()
    return "$qty $label"
}

fun availableStock(product: Product, warehouseId: Int, unitId: Int): Double {
    return product.warehouses.orEmpty()
        .firstOrNull { it.warehouseId == warehouseId && it.unitId == unitId }
        ?.stock ?: 0.0
}
