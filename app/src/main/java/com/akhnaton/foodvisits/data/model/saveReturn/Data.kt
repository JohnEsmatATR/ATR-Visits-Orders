package com.akhnaton.foodvisits.data.model.saveReturn

data class Data(
    val return_percentage: Double? = null,
    val items_summary: List<ReturnItemSummary>? = null
)

data class ReturnItemSummary(
    val INVENTORY_ITEM_ID: String?,
    val MESSAGE: String?,
    val TOTAL_VALUE: Double?
)