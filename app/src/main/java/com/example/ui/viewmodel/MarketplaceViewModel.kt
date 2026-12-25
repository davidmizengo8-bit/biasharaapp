package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.MarketplaceRepository
import com.example.data.i18n.AppLanguage
import com.example.data.model.Business
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.data.model.Order
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DiscoverFilters(
    val query: String = "",
    val region: String? = null,
    val district: String? = null,
    val categoryKey: String? = null,
    val listingType: String? = null // null = all, "product", "service"
)

class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    val currentUserId: String?,
    val authEmail: String?,
    val authDisplayName: String?
) : ViewModel() {

    private val _filters = MutableStateFlow(DiscoverFilters())
    val filters: StateFlow<DiscoverFilters> = _filters.asStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error ($label)", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        if (currentUserId != null) {
            repository.observeUserProfile(currentUserId).toUiState("profile")
        } else {
            MutableStateFlow(UiState.Success(null))
        }

    val activeBusinesses: StateFlow<UiState<List<Business>>> =
        repository.observeActiveBusinesses().toUiState("businesses")

    val myBusinesses: StateFlow<UiState<List<Business>>> =
        if (currentUserId != null) {
            repository.observeMyBusinesses(currentUserId).toUiState("my businesses")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val activeListings: StateFlow<UiState<List<Listing>>> =
        repository.observeActiveListings().toUiState("listings")

    val myListings: StateFlow<UiState<List<Listing>>> =
        if (currentUserId != null) {
            repository.observeMyListings(currentUserId).toUiState("my listings")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val myOrders: StateFlow<UiState<List<Order>>> =
        if (currentUserId != null) {
            repository.observeMyOrders(currentUserId).toUiState("orders")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val myConversations: StateFlow<UiState<List<Conversation>>> =
        if (currentUserId != null) {
            repository.observeMyConversations(currentUserId).toUiState("conversations")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<UiState<List<ChatMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank() || currentUserId == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Stream error (messages)", root)
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load messages"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun updateSearchQuery(query: String) {
        _filters.value = _filters.value.copy(query = query)
    }

    fun updateLocationFilter(region: String?, district: String?) {
        _filters.value = _filters.value.copy(region = region, district = district)
    }

    fun updateCategoryFilter(categoryKey: String?) {
        _filters.value = _filters.value.copy(categoryKey = categoryKey)
    }

    fun updateListingTypeFilter(listingType: String?) {
        _filters.value = _filters.value.copy(listingType = listingType)
    }

    fun clearAllFilters() {
        _filters.value = DiscoverFilters()
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun currentDisplayName(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        return profile?.displayName?.takeIf { it.isNotBlank() }
            ?: authDisplayName?.takeIf { it.isNotBlank() }
            ?: authEmail?.substringBefore("@")
            ?: "SokoLink User"
    }

    fun syncLanguagePreference(language: AppLanguage) {
        if (currentUserId == null) return
        viewModelScope.launch {
            repository.updateLanguage(language.code)
        }
    }

    fun saveProfile(
        displayName: String,
        phone: String?,
        region: String,
        district: String,
        accountType: String,
        language: AppLanguage,
        successMessage: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertUserProfile(
                displayName = displayName,
                email = authEmail,
                phone = phone,
                region = region,
                district = district,
                accountType = accountType,
                preferredLanguage = language.code
            )
            _isBusy.value = false
            result.onSuccess { _events.tryEmit(successMessage) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save profile") }
        }
    }

    fun saveBusiness(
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
        isActive: Boolean,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveBusiness(
                businessId = businessId,
                name = name,
                category = category,
                description = description,
                region = region,
                district = district,
                streetAddress = streetAddress,
                businessPhone = businessPhone,
                offersDelivery = offersDelivery,
                offersServices = offersServices,
                isActive = isActive
            )
            _isBusy.value = false
            result.onSuccess { id -> onSuccess(id) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save storefront") }
        }
    }

    fun saveListing(
        listingId: String?,
        business: Business,
        title: String,
        description: String,
        listingType: String,
        category: String,
        priceTzs: Long,
        unit: String?,
        stockQty: Long?,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveListing(
                listingId = listingId,
                business = business,
                title = title,
                description = description,
                listingType = listingType,
                category = category,
                priceTzs = priceTzs,
                unit = unit,
                stockQty = stockQty,
                isActive = isActive
            )
            _isBusy.value = false
            result.onSuccess { onSuccess() }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save listing") }
        }
    }

    fun toggleListingStatus(listing: Listing) {
        viewModelScope.launch {
            val result = repository.toggleListingStatus(listing)
            result.onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update listing") }
        }
    }

    fun deleteListing(listing: Listing) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteListing(listing)
            _isBusy.value = false
            result.onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete listing") }
        }
    }

    fun placeOrder(
        listing: Listing,
        quantity: Long,
        deliveryAddress: String?,
        notes: String?,
        paymentMethod: String,
        successMessage: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createOrder(
                customerName = currentDisplayName(),
                listing = listing,
                quantity = quantity,
                deliveryAddress = deliveryAddress,
                notes = notes,
                paymentMethod = paymentMethod
            )
            _isBusy.value = false
            result.onSuccess { orderNum ->
                _events.tryEmit("$successMessage ($orderNum)")
                onSuccess()
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not place order")
            }
        }
    }

    fun submitPaymentReference(orderId: String, reference: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitPaymentReference(orderId, reference)
            _isBusy.value = false
            result.onSuccess { onSuccess() }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Invalid payment reference") }
        }
    }

    fun updateOrderStatus(orderId: String, status: String) {
        viewModelScope.launch {
            val result = repository.updateOrderStatus(orderId, status)
            result.onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update order") }
        }
    }

    fun confirmOrderPayment(orderId: String, paymentStatus: String) {
        viewModelScope.launch {
            val result = repository.confirmPayment(orderId, paymentStatus)
            result.onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update payment") }
        }
    }

    fun openConversation(business: Business, subject: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.openOrCreateConversation(
                customerName = currentDisplayName(),
                business = business,
                subject = subject
            )
            _isBusy.value = false
            result.onSuccess { convId ->
                _selectedConversationId.value = convId
                onReady(convId)
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not open chat")
            }
        }
    }

    fun sendMessage(conversation: Conversation, body: String, onSent: () -> Unit) {
        viewModelScope.launch {
            val result = repository.sendMessage(
                conversation = conversation,
                senderName = currentDisplayName(),
                body = body
            )
            result.onSuccess { onSent() }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send message") }
        }
    }

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
