package com.example.platiappforcustomers.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiLoginRequest(
    @SerialName("seller_id") val sellerId: Long,
    @SerialName("timestamp") val timestamp: Long,
    @SerialName("sign") val sign: String
)

@Serializable
data class ApiLoginResponse(
    @SerialName("retval") val retval: Int,
    @SerialName("desc") val desc: String? = null,
    @SerialName("token") val token: String? = null,
    @SerialName("seller_id") val sellerId: Long? = null,
    @SerialName("valid_thru") val validThru: String? = null
)
