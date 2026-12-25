package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Business
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.data.model.Order
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MarketplaceRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(operation: OperationType, path: String, expectedUid: String?): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(ex, operation, path)
            }
            throw error
        }

    // ---------- User Profile ----------
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user profile read." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String?,
        phone: String?,
        region: String,
        district: String,
        accountType: String,
        preferredLanguage: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "phone" to phone?.trim()?.takeIf { it.isNotEmpty() }?.take(25),
                    "region" to region.trim().take(60),
                    "district" to district.trim().take(60),
                    "accountType" to if (accountType == "business") "business" else "customer",
                    "preferredLanguage" to if (preferredLanguage == "sw") "sw" else "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "region" to region.trim().take(60),
                    "district" to district.trim().take(60),
                    "accountType" to if (accountType == "business") "business" else "customer",
                    "preferredLanguage" to if (preferredLanguage == "sw") "sw" else "en",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                email?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let { updates["email"] = it }
                phone?.trim()?.takeIf { it.isNotEmpty() }?.take(25)?.let { updates["phone"] = it }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(languageCode: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "preferredLanguage" to if (languageCode == "sw") "sw" else "en",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Businesses ----------
    fun observeActiveBusinesses(): Flow<List<Business>> =
        db.collection("businesses")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "businesses", null)

    fun observeMyBusinesses(userId: String): Flow<List<Business>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("businesses")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "businesses", uid)
        )
    }

    suspend fun saveBusiness(
        businessId: String?,
        name: String,
        category: String,
        description: String,
        region: String,
        district: String,
        streetAddress: String?,
        businessPhone: String?,
        offersDelivery: Boolean,
        offersServices: Boolean,
        isActive: Boolean
    ): Result<String> {
        var docPath = "businesses"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            require(cleanName.length in 2..100) { "Business name must be 2 to 100 characters." }
            require(cleanDesc.length in 5..600) { "Description must be 5 to 600 characters." }

            if (businessId.isNullOrBlank()) {
                val docRef = db.collection("businesses").document()
                docPath = docRef.path
                val payload = mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "category" to category,
                    "description" to cleanDesc,
                    "region" to region.trim().take(60),
                    "district" to district.trim().take(60),
                    "streetAddress" to streetAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "businessPhone" to businessPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(25),
                    "offersDelivery" to offersDelivery,
                    "offersServices" to offersServices,
                    "status" to "active",
                    "listingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()

                // Promote user's account type to business if profile exists
                val userRef = db.collection("users").document(uid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf("accountType" to "business", "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("businesses").document(businessId)
                docPath = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "category" to category,
                    "description" to cleanDesc,
                    "region" to region.trim().take(60),
                    "district" to district.trim().take(60),
                    "offersDelivery" to offersDelivery,
                    "offersServices" to offersServices,
                    "status" to if (isActive) "active" else "paused",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                streetAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let { updates["streetAddress"] = it }
                businessPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(25)?.let { updates["businessPhone"] = it }
                docRef.update(updates).await()
                Result.success(businessId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Listings (Products & Services) ----------
    fun observeActiveListings(): Flow<List<Listing>> =
        db.collection("listings")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "listings", null)

    fun observeMyListings(userId: String): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("listings")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "listings", uid)
        )
    }

    suspend fun saveListing(
        listingId: String?,
        business: Business,
        title: String,
        description: String,
        listingType: String,
        category: String,
        priceTzs: Long,
        unit: String?,
        stockQty: Long?,
        isActive: Boolean
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            require(business.id.isNotBlank()) { "Create a business storefront first." }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length in 2..100) { "Title must be 2 to 100 characters." }
            require(cleanDesc.length in 5..600) { "Description must be 5 to 600 characters." }
            require(priceTzs in 0L..500_000_000L) { "Price must be between 0 and 500,000,000 TZS." }

            if (listingId.isNullOrBlank()) {
                val docRef = db.collection("listings").document()
                docPath = docRef.path
                val payload = mapOf(
                    "ownerId" to uid,
                    "businessId" to business.id,
                    "businessName" to business.name,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "listingType" to if (listingType == "service") "service" else "product",
                    "category" to category,
                    "priceTzs" to priceTzs,
                    "unit" to unit?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                    "stockQty" to stockQty?.takeIf { it >= 0L },
                    "region" to business.region,
                    "district" to business.district,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()

                // Update listing count on parent business
                db.collection("businesses").document(business.id)
                    .update(
                        mapOf(
                            "listingCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("listings").document(listingId)
                docPath = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "businessName" to business.name,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "listingType" to if (listingType == "service") "service" else "product",
                    "category" to category,
                    "priceTzs" to priceTzs,
                    "region" to business.region,
                    "district" to business.district,
                    "status" to if (isActive) "active" else "paused",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                unit?.trim()?.takeIf { it.isNotEmpty() }?.take(30)?.let { updates["unit"] = it }
                stockQty?.takeIf { it >= 0L }?.let { updates["stockQty"] = it }
                docRef.update(updates).await()
                Result.success(listingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleListingStatus(listing: Listing): Result<Unit> {
        val docPath = "listings/${listing.id}"
        return try {
            requireUserId()
            val newStatus = if (listing.status == "active") "paused" else "active"
            db.collection("listings").document(listing.id)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listing: Listing): Result<Unit> {
        val docPath = "listings/${listing.id}"
        return try {
            requireUserId()
            db.collection("listings").document(listing.id).delete().await()
            val bizRef = db.collection("businesses").document(listing.businessId)
            val bizSnap = bizRef.get().await()
            val currentCount = bizSnap.getLong("listingCount") ?: 0L
            if (currentCount > 0L) {
                bizRef.update(
                    mapOf(
                        "listingCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Orders & Service Requests ----------
    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("orders")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "orders", uid)
        )
    }

    suspend fun createOrder(
        customerName: String,
        listing: Listing,
        quantity: Long,
        deliveryAddress: String?,
        notes: String?,
        paymentMethod: String
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(uid != listing.ownerId) { "Cannot place an order on your own business." }
            require(quantity in 1L..10_000L) { "Quantity must be between 1 and 10,000." }
            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val orderNum = "SKL-" + UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val total = (listing.priceTzs * quantity).coerceIn(0L, 1_000_000_000L)
            val orderKind = if (listing.listingType == "service") "service_request" else "order"
            val payload = mapOf(
                "orderNumber" to orderNum,
                "orderKind" to orderKind,
                "customerId" to uid,
                "customerName" to customerName.trim().ifEmpty { "Customer" }.take(100),
                "sellerId" to listing.ownerId,
                "businessId" to listing.businessId,
                "businessName" to listing.businessName,
                "listingId" to listing.id,
                "itemTitle" to listing.title.take(120),
                "quantity" to quantity,
                "unitPriceTzs" to listing.priceTzs,
                "totalTzs" to total,
                "region" to listing.region,
                "district" to listing.district,
                "deliveryAddress" to deliveryAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "paymentMethod" to paymentMethod,
                "paymentStatus" to "pending",
                "status" to "pending",
                "participantIds" to listOf(uid, listing.ownerId),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(orderNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPaymentReference(orderId: String, reference: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            val cleanRef = reference.trim().take(80)
            require(cleanRef.length >= 3) { "Reference code must be at least 3 characters." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "paymentReference" to cleanRef,
                        "paymentStatus" to "submitted",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmPayment(orderId: String, newPaymentStatus: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "paymentStatus" to newPaymentStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Conversations & Messages ----------
    fun observeMyConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun openOrCreateConversation(
        customerName: String,
        business: Business,
        subject: String
    ): Result<String> {
        var docPath = "conversations"
        return try {
            val uid = requireUserId()
            require(uid != business.ownerId) { "Cannot message your own storefront." }
            val convId = "conv_${business.id}_${uid}".take(120)
            val docRef = db.collection("conversations").document(convId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "customerId" to uid,
                    "customerName" to customerName.trim().ifEmpty { "Customer" }.take(100),
                    "sellerId" to business.ownerId,
                    "businessId" to business.id,
                    "businessName" to business.name,
                    "subject" to subject.trim().ifEmpty { business.name }.take(120),
                    "participantIds" to listOf(uid, business.ownerId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        body: String
    ): Result<Unit> {
        val convPath = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(1000)
            require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
            val msgRef = db.collection("conversations").document(conversation.id)
                .collection("messages").document()
            val msgPayload = mapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().ifEmpty { "User" }.take(100),
                "body" to cleanBody,
                "participantIds" to conversation.participantIds,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()
            db.collection("conversations").document(conversation.id)
                .update(
                    mapOf(
                        "lastMessage" to cleanBody.take(500),
                        "lastSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convPath)
            Result.failure(e)
        }
    }
}
