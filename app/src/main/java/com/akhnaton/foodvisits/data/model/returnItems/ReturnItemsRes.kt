package com.akhnaton.foodvisits.data.model.returnItems

import com.google.gson.annotations.SerializedName
import com.google.gson.JsonElement

data class ReturnItem(
    @SerializedName("INVENTORY_ITEM_ID")
    val inventoryItemId: String?,

    @SerializedName("ITEM_CODE")
    val itemCode: String?,

    @SerializedName("ITEM_NAME")
    val itemName: String?,

    @SerializedName("DESCRIPTION")
    val description: String?,

    @SerializedName("QUANTITY")
    val quantity: String?,

    @SerializedName("UNIT_PRICE")
    val unitPrice: String?,

    @SerializedName("CUSTOMER_PRICE")
    val customerPrice: String?,

    @SerializedName("TOTAL_VALUE")
    val totalValue: String?
)


data class ReturnItemsRes(
    val `data`: JsonElement?,
    val message: String,
    val status: Int,
    val type: String
)

