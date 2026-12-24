package com.akhnaton.foodvisits.data.model.scanItems

import com.akhnaton.foodvisits.data.model.getStartOrderData.Product
import com.google.gson.JsonElement

data class ScanItemsRes(
    val data: JsonElement?,
    val message: String,
    val status: Int,
    val type: String
)

data class ScanData(
    val items: List<ScanItem>,
    val scan_id: Int
)

data class ScanItem(
    val name: String,
    val quantity: Int,
    val raw_line: String,
    val needs_review: Boolean,
    val selection_required: Boolean,
    val matches: List<ScanMatch>
)

data class ScanMatch(
    val code: String,
    val name_en: String,
    val name_ar: String,
    val product: Product?
)