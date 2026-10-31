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
    val igvUnit: Double,
    val lineSubtotal: Double,
    val lineTotal: Double,
)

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

fun buildLine(product: Product, unitId: Int, unitName: String, warehouseId: Int, quantity: Double, price: Double): CartLine {
    val iva = product.importeIva ?: 0.0
    val igv = (price * (iva / 100.0)).money()
    val subtotal = (price + igv).money()
    val total = (subtotal * quantity).money()
    return CartLine(product, unitId, unitName, warehouseId, quantity, price.money(), igv, subtotal, total)
}

fun availableStock(product: Product, warehouseId: Int, unitId: Int): Double {
    return product.warehouses.orEmpty()
        .firstOrNull { it.warehouseId == warehouseId && it.unitId == unitId }
        ?.stock ?: 0.0
}
