package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val region: String = TanzaniaLocations.defaultRegion(),
    val district: String = TanzaniaLocations.defaultDistrict(TanzaniaLocations.defaultRegion()),
    val accountType: String = "customer",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Business(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val category: String = MarketplaceCategory.RETAIL.key,
    val description: String = "",
    val region: String = TanzaniaLocations.defaultRegion(),
    val district: String = TanzaniaLocations.defaultDistrict(TanzaniaLocations.defaultRegion()),
    val streetAddress: String? = null,
    val businessPhone: String? = null,
    val offersDelivery: Boolean = false,
    val offersServices: Boolean = false,
    val status: String = "active",
    val listingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val title: String = "",
    val description: String = "",
    val listingType: String = "product",
    val category: String = MarketplaceCategory.RETAIL.key,
    val priceTzs: Long = 0L,
    val unit: String? = null,
    val stockQty: Long? = null,
    val region: String = TanzaniaLocations.defaultRegion(),
    val district: String = TanzaniaLocations.defaultDistrict(TanzaniaLocations.defaultRegion()),
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val orderKind: String = "order",
    val customerId: String = "",
    val customerName: String = "",
    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val listingId: String? = null,
    val itemTitle: String = "",
    val quantity: Long = 1L,
    val unitPriceTzs: Long = 0L,
    val totalTzs: Long = 0L,
    val region: String = TanzaniaLocations.defaultRegion(),
    val district: String = TanzaniaLocations.defaultDistrict(TanzaniaLocations.defaultRegion()),
    val deliveryAddress: String? = null,
    val notes: String? = null,
    val paymentMethod: String = PaymentMethodOption.MPESA.key,
    val paymentStatus: String = "pending",
    val paymentReference: String? = null,
    val status: String = "pending",
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val subject: String = "",
    val lastMessage: String? = null,
    val lastSenderId: String? = null,
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
