package com.akhnaton.foodvisits.domin

import com.akhnaton.foodvisits.data.interfaces.apis.IOrder
import com.akhnaton.foodvisits.data.interfaces.apis.IOrder2
import com.akhnaton.foodvisits.data.model.editOrder.EditOrderReq
import com.akhnaton.foodvisits.data.model.saveOrder.SaveOrderReq
import com.akhnaton.foodvisits.shared.RetrofitClient
import java.io.File
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.JsonElement
import com.google.gson.JsonObject

class Order2Repository {

    private val retrofit = RetrofitClient.getInstance(IOrder2::class.java)

    suspend fun getStartOrderData(
        partySiteId: String,
        orderType: String,
        customerCode: String
    ) =
        retrofit.getStartOrderData(
            partySiteId,
            orderType,
            customerCode
        )

    suspend fun saveOrder(
        saveOrderReq: JsonObject
    ) =
        retrofit.saveOrder(
            saveOrderReq,
        )

    suspend fun getItems(
        orderId: String
    ) = retrofit.getItems(
        orderId
    )

    suspend fun editOrder(
        editOrderReq: EditOrderReq
    ) = retrofit.editOrder(
        editOrderReq
    )

    suspend fun getItemDetails(
        itemId: String,
        priceList: String,
        storeId: String,
    ) = retrofit.getItemDetails(
        itemId,
        priceList,
        storeId,
    )

    suspend fun scanItems(
        image: File,
        partySiteId: String,
        orderType: String,
        customerCode: String
    ) =
        retrofit.scanItems(
            image.toImagePart(),
            partySiteId.toTextBody(),
            orderType.toTextBody(),
            customerCode.toTextBody()
        )

    private fun File.toImagePart() = MultipartBody.Part.createFormData(
        "image", name, asRequestBody("image/jpeg".toMediaType())
    )

    private fun String.toTextBody() = toRequestBody("text/plain".toMediaType())

}
