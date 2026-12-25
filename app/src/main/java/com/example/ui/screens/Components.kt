package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MiscellaneousServices
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.model.Business
import com.example.data.model.Listing
import com.example.data.model.MarketplaceCategory
import com.example.data.model.Order
import com.example.data.model.PaymentMethodOption
import com.example.data.model.TanzaniaLocations
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusBlueText
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedText
import java.text.NumberFormat
import java.util.Locale

fun formatTzs(amount: Long, strings: SokoStrings): String {
    if (amount <= 0L) return strings.quoteOnRequest
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
    return "TZS $formatted"
}

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    strings: SokoStrings,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("language_toggle_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = strings.languageSectionTitle,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (language == AppLanguage.SW) "SW → EN" else "EN → SW",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun orderStatusStyle(status: String, strings: SokoStrings): Triple<String, Color, Color> =
    when (status) {
        "accepted" -> Triple(strings.statusAccepted, StatusBlueBg, StatusBlueText)
        "in_progress" -> Triple(strings.statusInProgress, StatusBlueBg, StatusBlueText)
        "completed" -> Triple(strings.statusCompleted, StatusGreenBg, StatusGreenText)
        "cancelled" -> Triple(strings.statusCancelled, StatusRedBg, StatusRedText)
        else -> Triple(strings.statusPending, StatusAmberBg, StatusAmberText)
    }

fun paymentStatusStyle(status: String, strings: SokoStrings): Triple<String, Color, Color> =
    when (status) {
        "submitted" -> Triple(strings.paySubmitted, StatusBlueBg, StatusBlueText)
        "confirmed" -> Triple(strings.payConfirmed, StatusGreenBg, StatusGreenText)
        "refunded" -> Triple(strings.payRefunded, StatusRedBg, StatusRedText)
        else -> Triple(strings.payPending, StatusAmberBg, StatusAmberText)
    }

@Composable
fun ListingCard(
    listing: Listing,
    language: AppLanguage,
    strings: SokoStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = MarketplaceCategory.fromKey(listing.category)
    val isService = listing.listingType == "service"
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isService) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.label(language),
                    tint = if (isService) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (isService) strings.serviceBadge else strings.productBadge,
                        bgColor = if (isService) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        textColor = if (isService) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (listing.status != "active") {
                        StatusPill(strings.pausedBadge, StatusAmberBg, StatusAmberText)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listing.businessName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(formatTzs(listing.priceTzs, strings))
                            if (!listing.unit.isNullOrBlank() && listing.priceTzs > 0L) {
                                append(" / ${listing.unit}")
                            }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${listing.district}, ${listing.region}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessCard(
    business: Business,
    language: AppLanguage,
    strings: SokoStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = MarketplaceCategory.fromKey(business.category)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("business_card_${business.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Navy900),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.label(language),
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = business.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.label(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                StatusPill(
                    label = if (business.status == "active") strings.activeBadge else strings.pausedBadge,
                    bgColor = if (business.status == "active") StatusGreenBg else StatusAmberBg,
                    textColor = if (business.status == "active") StatusGreenText else StatusAmberText
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = business.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${business.district}, ${business.region}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (business.offersDelivery) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = strings.deliveryBadge,
                        tint = Emerald600,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (business.offersServices) {
                    Icon(
                        imageVector = Icons.Rounded.MiscellaneousServices,
                        contentDescription = strings.servicesBadge,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    order: Order,
    isSellerView: Boolean,
    language: AppLanguage,
    strings: SokoStrings,
    onSubmitPaymentRef: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onAccept: (() -> Unit)? = null,
    onMarkInProgress: (() -> Unit)? = null,
    onComplete: (() -> Unit)? = null,
    onConfirmPayment: (() -> Unit)? = null
) {
    val (stLabel, stBg, stFg) = orderStatusStyle(order.status, strings)
    val (payLabel, payBg, payFg) = paymentStatusStyle(order.paymentStatus, strings)
    val paymentOption = PaymentMethodOption.fromKey(order.paymentMethod)
    val isTerminal = order.status == "completed" || order.status == "cancelled"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.orderNumberLabel}: ${order.orderNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(stLabel, stBg, stFg)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = order.itemTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isSellerView) order.customerName else order.businessName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.quantityLabel}: ${order.quantity}  ·  ${formatTzs(order.totalTzs, strings)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(payLabel, payBg, payFg)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${strings.paymentLabel}: ${paymentOption.label(language)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!order.paymentReference.isNullOrBlank()) {
                Text(
                    text = "${strings.referenceLabel}: ${order.paymentReference}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (!order.deliveryAddress.isNullOrBlank()) {
                Text(
                    text = "${strings.locationLabel}: ${order.deliveryAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isTerminal) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isSellerView) {
                        if (order.paymentStatus == "pending" && order.paymentMethod != "cash_on_delivery" && onSubmitPaymentRef != null) {
                            Button(
                                onClick = onSubmitPaymentRef,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("submit_payment_ref_btn")
                            ) {
                                Text(strings.submitPaymentRef, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (order.status == "pending" && onCancel != null) {
                            OutlinedButton(
                                onClick = onCancel,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("cancel_order_btn")
                            ) {
                                Text(strings.cancelOrder)
                            }
                        }
                    } else {
                        if (order.status == "pending" && onAccept != null) {
                            Button(
                                onClick = onAccept,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.acceptOrder) }
                        }
                        if (order.status == "accepted" && onMarkInProgress != null) {
                            Button(
                                onClick = onMarkInProgress,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.startProgress) }
                        }
                        if ((order.status == "accepted" || order.status == "in_progress") && onComplete != null) {
                            Button(
                                onClick = onComplete,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.markCompleted) }
                        }
                        if (order.paymentStatus == "submitted" && onConfirmPayment != null) {
                            OutlinedButton(
                                onClick = onConfirmPayment,
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(strings.confirmPaymentReceived) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyMarketplaceState(
    title: String,
    body: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_marketplace) else null
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showIllustration) {
            AsyncImage(
                model = R.drawable.img_empty_marketplace,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (ctaLabel != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_cta")
            ) {
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onRetry) {
                Text(retryLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionDistrictPickerSheet(
    strings: SokoStrings,
    allowAllTanzania: Boolean,
    initialRegion: String?,
    initialDistrict: String?,
    onDismiss: () -> Unit,
    onSelected: (region: String?, district: String?) -> Unit
) {
    var selectingDistrictFor by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectingDistrictFor != null) {
                        IconButton(onClick = { selectingDistrictFor = null }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    }
                    Text(
                        text = if (selectingDistrictFor == null) strings.chooseRegionTitle
                        else "${strings.chooseDistrictTitle} · $selectingDistrictFor",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (allowAllTanzania) {
                    TextButton(onClick = { onSelected(null, null); onDismiss() }) {
                        Text(strings.clearFilter)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (selectingDistrictFor == null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    if (allowAllTanzania) {
                        item {
                            PickerRow(
                                label = strings.allTanzania,
                                selected = initialRegion == null,
                                onClick = { onSelected(null, null); onDismiss() }
                            )
                        }
                    }
                    items(TanzaniaLocations.regions) { region ->
                        PickerRow(
                            label = region,
                            selected = initialRegion == region,
                            onClick = { selectingDistrictFor = region }
                        )
                    }
                }
            } else {
                val region = selectingDistrictFor!!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    if (allowAllTanzania) {
                        item {
                            PickerRow(
                                label = "${strings.filterAll} ($region)",
                                selected = initialRegion == region && initialDistrict == null,
                                onClick = { onSelected(region, null); onDismiss() }
                            )
                        }
                    }
                    items(TanzaniaLocations.districtsFor(region)) { district ->
                        PickerRow(
                            label = district,
                            selected = initialRegion == region && initialDistrict == district,
                            onClick = { onSelected(region, district); onDismiss() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
