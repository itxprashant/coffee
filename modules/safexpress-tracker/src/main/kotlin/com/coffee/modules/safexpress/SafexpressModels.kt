package com.coffee.modules.safexpress

import kotlinx.serialization.Serializable

@Serializable
data class TrackingRequest(
    val docNo: String,
    val docType: String = "WB",
)

@Serializable
data class TrackingResponse(
    val shipment: Shipment? = null,
)

@Serializable
data class Shipment(
    val result: String? = null,
    val message: String? = null,
    val error: String? = null,
    val waybill: String? = null,
    val status: String? = null,
    val origin: String? = null,
    val destination: String? = null,
    val edd: String? = null,
    val pickUpDate: String? = null,
    val pickUpTime: String? = null,
    val toAttention: String? = null,
    val senderName: String? = null,
    val productType: String? = null,
    val refNo: String? = null,
    val weight: String? = null,
    val tracking: List<TrackingEvent> = emptyList(),
)

@Serializable
data class TrackingEvent(
    val date: String? = null,
    val description: String? = null,
    val status: String? = null,
)

/** Normalized view model for the UI. */
data class ShipmentDetails(
    val waybill: String,
    val status: String,
    val origin: String,
    val destination: String,
    val edd: String,
    val pickup: String,
    val consignee: String,
    val sender: String,
    val productType: String,
    val refNo: String,
    val weight: String,
    val events: List<TrackingEvent>,
) {
    companion object {
        fun from(shipment: Shipment, waybillFallback: String): ShipmentDetails {
            val pickupDate = shipment.pickUpDate.orEmpty()
            val pickupTime = shipment.pickUpTime.orEmpty()
            val pickup = listOf(pickupDate, pickupTime).filter { it.isNotBlank() }.joinToString(" ")
            return ShipmentDetails(
                waybill = shipment.waybill ?: waybillFallback,
                status = shipment.status.orEmpty(),
                origin = shipment.origin.orEmpty(),
                destination = shipment.destination.orEmpty(),
                edd = formatEdd(shipment.edd),
                pickup = pickup,
                consignee = shipment.toAttention.orEmpty().trim(),
                sender = shipment.senderName.orEmpty().trim(),
                productType = shipment.productType.orEmpty(),
                refNo = shipment.refNo.orEmpty(),
                weight = shipment.weight.orEmpty(),
                events = shipment.tracking,
            )
        }

        private fun formatEdd(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw.substringBefore(" ").trim()
        }
    }
}
