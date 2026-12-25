package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.model.Order
import com.example.ui.viewmodel.UiState

@Composable
fun OrdersScreen(
    currentUserId: String,
    language: AppLanguage,
    strings: SokoStrings,
    ordersState: UiState<List<Order>>,
    onSubmitPaymentRef: (orderId: String, ref: String, onDone: () -> Unit) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String) -> Unit,
    onConfirmPayment: (orderId: String, paymentStatus: String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var refDialogOrder by remember { mutableStateOf<Order?>(null) }
    var refInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.ordersTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("orders_tab_customer")
                ) {
                    Text(strings.tabMyPurchases)
                }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("orders_tab_seller")
                ) {
                    Text(strings.tabIncomingOrders)
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
            is UiState.Error -> ErrorStateCard(
                message = ordersState.message,
                retryLabel = strings.retry,
                onRetry = {}
            )
            is UiState.Success -> {
                val filtered = if (activeTab == 0) {
                    ordersState.data.filter { it.customerId == currentUserId }
                } else {
                    ordersState.data.filter { it.sellerId == currentUserId }
                }
                if (filtered.isEmpty()) {
                    EmptyMarketplaceState(
                        title = if (activeTab == 0) strings.emptyCustomerOrdersTitle else strings.emptySellerOrdersTitle,
                        body = if (activeTab == 0) strings.emptyCustomerOrdersBody else strings.emptySellerOrdersBody,
                        showIllustration = false
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            OrderSummaryCard(
                                order = order,
                                isSellerView = activeTab == 1,
                                language = language,
                                strings = strings,
                                onSubmitPaymentRef = {
                                    refInput = ""
                                    refDialogOrder = order
                                },
                                onCancel = { onUpdateOrderStatus(order.id, "cancelled") },
                                onAccept = { onUpdateOrderStatus(order.id, "accepted") },
                                onMarkInProgress = { onUpdateOrderStatus(order.id, "in_progress") },
                                onComplete = { onUpdateOrderStatus(order.id, "completed") },
                                onConfirmPayment = { onConfirmPayment(order.id, "confirmed") }
                            )
                        }
                    }
                }
            }
        }
    }

    refDialogOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { refDialogOrder = null },
            title = { Text(strings.submitPaymentRef) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.paymentRefHint, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it },
                        label = { Text(strings.paymentRefLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitPaymentRef(target.id, refInput) {
                            refDialogOrder = null
                        }
                    },
                    enabled = refInput.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text(strings.confirmPaymentRefBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { refDialogOrder = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
