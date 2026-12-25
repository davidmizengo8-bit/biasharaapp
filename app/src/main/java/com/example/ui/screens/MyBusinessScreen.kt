package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.model.Business
import com.example.data.model.Listing
import com.example.data.model.MarketplaceCategory
import com.example.data.model.Order
import com.example.data.model.TanzaniaLocations
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenText
import com.example.ui.viewmodel.UiState

@Composable
fun MyBusinessScreen(
    currentUserId: String,
    language: AppLanguage,
    strings: SokoStrings,
    myBusinessesState: UiState<List<Business>>,
    myListingsState: UiState<List<Listing>>,
    myOrdersState: UiState<List<Order>>,
    isBusy: Boolean,
    conversationCount: Int,
    onSaveBusiness: (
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
        onDone: () -> Unit
    ) -> Unit,
    onSaveListing: (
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
        onDone: () -> Unit
    ) -> Unit,
    onToggleListingStatus: (Listing) -> Unit,
    onDeleteListing: (Listing) -> Unit
) {
    var showBusinessSheet by remember { mutableStateOf(false) }
    var editingBusiness by remember { mutableStateOf<Business?>(null) }
    var showListingSheet by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<Listing?>(null) }
    var listingToDelete by remember { mutableStateOf<Listing?>(null) }

    val myBusinesses = (myBusinessesState as? UiState.Success)?.data ?: emptyList()
    val primaryBusiness = myBusinesses.firstOrNull()
    val myListings = (myListingsState as? UiState.Success)?.data ?: emptyList()
    val incomingOrders = ((myOrdersState as? UiState.Success)?.data ?: emptyList())
        .count { it.sellerId == currentUserId }
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_business_banner) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.myShopTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }

        if (myBusinessesState is UiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
        } else if (primaryBusiness == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .aspectRatio(16f / 8f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_business_banner,
                        contentDescription = strings.sellerHeroTitle,
                        placeholder = previewBanner,
                        error = previewBanner,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Navy950.copy(alpha = 0.55f), Navy900.copy(alpha = 0.92f))
                                )
                            )
                            .padding(20.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Text(strings.sellerHeroTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(strings.sellerHeroSubtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        editingBusiness = null
                        showBusinessSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(54.dp)
                        .testTag("create_business_button")
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.createBusinessBtn, style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            // Active Storefront Dashboard
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_business_banner,
                        contentDescription = primaryBusiness.name,
                        placeholder = previewBanner,
                        error = previewBanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Navy950.copy(alpha = 0.35f), Navy900.copy(alpha = 0.93f))
                                )
                            )
                            .padding(18.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = if (primaryBusiness.status == "active") strings.storefrontLive else strings.storefrontPaused,
                                    bgColor = if (primaryBusiness.status == "active") StatusGreenBg else StatusAmberBg,
                                    textColor = if (primaryBusiness.status == "active") StatusGreenText else StatusAmberText
                                )
                                TextButton(
                                    onClick = {
                                        editingBusiness = primaryBusiness
                                        showBusinessSheet = true
                                    }
                                ) {
                                    Text(strings.editBusinessBtn, color = Emerald400)
                                }
                            }
                            Text(primaryBusiness.name, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                            Text(
                                text = "${primaryBusiness.district}, ${primaryBusiness.region}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Stats Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(strings.publishedItemsStat, myListings.size.toString(), Modifier.weight(1f))
                    StatTile(strings.incomingOrdersStat, incomingOrders.toString(), Modifier.weight(1f))
                    StatTile(strings.inquiriesStat, conversationCount.toString(), Modifier.weight(1f))
                }
            }

            // Add Listing Action
            item {
                Button(
                    onClick = {
                        editingListing = null
                        showListingSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp)
                        .testTag("add_listing_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.addListingBtn, style = MaterialTheme.typography.titleSmall)
                }
            }

            item {
                Text(
                    text = "${strings.myListingsTitle} (${myListings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            items(myListings, key = { it.id }) { listing ->
                SellerListingCard(
                    listing = listing,
                    language = language,
                    strings = strings,
                    onEdit = {
                        editingListing = listing
                        showListingSheet = true
                    },
                    onToggleStatus = { onToggleListingStatus(listing) },
                    onDelete = { listingToDelete = listing },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    if (showBusinessSheet) {
        BusinessEditorSheet(
            existing = editingBusiness,
            language = language,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showBusinessSheet = false },
            onSave = { name, cat, desc, reg, dist, street, phone, delivery, services, active ->
                onSaveBusiness(
                    editingBusiness?.id, name, cat, desc, reg, dist, street, phone, delivery, services, active
                ) { showBusinessSheet = false }
            }
        )
    }

    if (showListingSheet && primaryBusiness != null) {
        ListingEditorSheet(
            existing = editingListing,
            business = primaryBusiness,
            language = language,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showListingSheet = false },
            onSave = { title, desc, type, cat, price, unit, stock, active ->
                onSaveListing(
                    editingListing?.id, primaryBusiness, title, desc, type, cat, price, unit, stock, active
                ) { showListingSheet = false }
            }
        )
    }

    listingToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(target)
                        listingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SellerListingCard(
    listing: Listing,
    language: AppLanguage,
    strings: SokoStrings,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(listing.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${formatTzs(listing.priceTzs, strings)} · ${MarketplaceCategory.fromKey(listing.category).label(language)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                StatusPill(
                    label = if (listing.status == "active") strings.activeBadge else strings.pausedBadge,
                    bgColor = if (listing.status == "active") StatusGreenBg else StatusAmberBg,
                    textColor = if (listing.status == "active") StatusGreenText else StatusAmberText
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onToggleStatus) {
                    Icon(
                        imageVector = if (listing.status == "active") Icons.Rounded.PauseCircleOutline else Icons.Rounded.PlayCircleOutline,
                        contentDescription = if (listing.status == "active") strings.pauseListing else strings.resumeListing
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.editListingBtn)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.deleteListingBtn, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessEditorSheet(
    existing: Business?,
    language: AppLanguage,
    strings: SokoStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String, category: String, description: String,
        region: String, district: String, street: String?, phone: String?,
        offersDelivery: Boolean, offersServices: Boolean, isActive: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(MarketplaceCategory.fromKey(existing?.category)) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var region by remember { mutableStateOf(existing?.region ?: TanzaniaLocations.defaultRegion()) }
    var district by remember { mutableStateOf(existing?.district ?: TanzaniaLocations.defaultDistrict(region)) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var street by remember { mutableStateOf(existing?.streetAddress ?: "") }
    var phone by remember { mutableStateOf(existing?.businessPhone ?: "") }
    var offersDelivery by remember { mutableStateOf(existing?.offersDelivery ?: false) }
    var offersServices by remember { mutableStateOf(existing?.offersServices ?: false) }
    var isActive by remember { mutableStateOf(existing?.status != "paused") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) strings.createBusinessBtn else strings.editBusinessBtn,
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.businessNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("business_name_input")
            )
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category.label(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    MarketplaceCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.label(language)) },
                            onClick = { category = cat; categoryExpanded = false }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.descriptionLabel) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("business_desc_input")
            )
            OutlinedButton(
                onClick = { showLocationPicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("$district, $region")
            }
            OutlinedTextField(
                value = street,
                onValueChange = { street = it },
                label = { Text(strings.streetAddressLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.businessPhoneLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.offersDeliveryLabel, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = offersDelivery, onCheckedChange = { offersDelivery = it })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.offersServicesLabel, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = offersServices, onCheckedChange = { offersServices = it })
            }
            if (existing != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.activeToggleLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
            validationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (name.trim().length < 2 || description.trim().length < 5) {
                        validationError = strings.validationRequiredFields
                    } else {
                        validationError = null
                        onSave(
                            name, category.key, description, region, district,
                            street.ifBlank { null }, phone.ifBlank { null },
                            offersDelivery, offersServices, isActive
                        )
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_business_button")
            ) {
                Text(strings.saveBusiness, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showLocationPicker) {
        RegionDistrictPickerSheet(
            strings = strings,
            allowAllTanzania = false,
            initialRegion = region,
            initialDistrict = district,
            onDismiss = { showLocationPicker = false },
            onSelected = { reg, dist ->
                if (reg != null) region = reg
                if (dist != null) district = dist
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListingEditorSheet(
    existing: Listing?,
    business: Business,
    language: AppLanguage,
    strings: SokoStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String, description: String, listingType: String,
        category: String, priceTzs: Long, unit: String?, stockQty: Long?, isActive: Boolean
    ) -> Unit
) {
    var listingType by remember { mutableStateOf(existing?.listingType ?: "product") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(MarketplaceCategory.fromKey(existing?.category ?: business.category)) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf(existing?.priceTzs?.toString() ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "") }
    var stockText by remember { mutableStateOf(existing?.stockQty?.toString() ?: "") }
    var isActive by remember { mutableStateOf(existing?.status != "paused") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) strings.addListingBtn else strings.editListingBtn,
                style = MaterialTheme.typography.headlineSmall
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = listingType == "product",
                    onClick = { listingType = "product" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(strings.productBadge) }
                SegmentedButton(
                    selected = listingType == "service",
                    onClick = { listingType = "service" },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(strings.serviceBadge) }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.listingTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("listing_title_input")
            )
            ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                OutlinedTextField(
                    value = category.label(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                    MarketplaceCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.label(language)) },
                            onClick = { category = cat; categoryExpanded = false }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.descriptionLabel) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("listing_desc_input")
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.priceTzsLabel) },
                supportingText = { Text(strings.priceZeroHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("listing_price_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(strings.unitLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                if (listingType == "product") {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.stockQtyLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            validationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    if (title.trim().length < 2 || description.trim().length < 5) {
                        validationError = strings.validationRequiredFields
                    } else if (price == null || price < 0L) {
                        validationError = strings.validationPriceInvalid
                    } else {
                        validationError = null
                        onSave(
                            title, description, listingType, category.key, price,
                            unit.ifBlank { null }, stockText.toLongOrNull(), isActive
                        )
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_listing_button")
            ) {
                Text(strings.saveListing, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
