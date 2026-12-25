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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.model.Business
import com.example.data.model.Listing
import com.example.data.model.MarketplaceCategory
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.DiscoverFilters
import com.example.ui.viewmodel.UiState

@Composable
fun DiscoverScreen(
    language: AppLanguage,
    strings: SokoStrings,
    isDarkTheme: Boolean,
    filters: DiscoverFilters,
    listingsState: UiState<List<Listing>>,
    businessesState: UiState<List<Business>>,
    onSearchChange: (String) -> Unit,
    onLocationChange: (String?, String?) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onListingTypeChange: (String?) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onBusinessClick: (Business) -> Unit,
    onOpenMyShop: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Listings, 1 = Businesses
    var showLocationSheet by remember { mutableStateOf(false) }

    val filteredListings by remember(listingsState, filters) {
        derivedStateOf {
            val all = (listingsState as? UiState.Success)?.data ?: emptyList()
            all.filter { item ->
                val q = filters.query.trim()
                val matchesQuery = q.isEmpty() ||
                    item.title.contains(q, ignoreCase = true) ||
                    item.description.contains(q, ignoreCase = true) ||
                    item.businessName.contains(q, ignoreCase = true) ||
                    item.region.contains(q, ignoreCase = true) ||
                    item.district.contains(q, ignoreCase = true)
                val matchesRegion = filters.region == null || item.region == filters.region
                val matchesDistrict = filters.district == null || item.district == filters.district
                val matchesCategory = filters.categoryKey == null || item.category == filters.categoryKey
                val matchesType = filters.listingType == null || item.listingType == filters.listingType
                matchesQuery && matchesRegion && matchesDistrict && matchesCategory && matchesType
            }
        }
    }

    val filteredBusinesses by remember(businessesState, filters) {
        derivedStateOf {
            val all = (businessesState as? UiState.Success)?.data ?: emptyList()
            all.filter { biz ->
                val q = filters.query.trim()
                val matchesQuery = q.isEmpty() ||
                    biz.name.contains(q, ignoreCase = true) ||
                    biz.description.contains(q, ignoreCase = true) ||
                    biz.region.contains(q, ignoreCase = true) ||
                    biz.district.contains(q, ignoreCase = true)
                val matchesRegion = filters.region == null || biz.region == filters.region
                val matchesDistrict = filters.district == null || biz.district == filters.district
                val matchesCategory = filters.categoryKey == null || biz.category == filters.categoryKey
                val matchesType = filters.listingType != "service" || biz.offersServices
                matchesQuery && matchesRegion && matchesDistrict && matchesCategory && matchesType
            }
        }
    }

    val locationLabel = when {
        filters.region != null && filters.district != null -> "${filters.district}, ${filters.region}"
        filters.region != null -> filters.region
        else -> strings.allTanzania
    }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_marketplace) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_sokolink_mark_fg) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header + Instant Language Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = R.drawable.ic_sokolink_mark_fg,
                        contentDescription = strings.appName,
                        placeholder = previewLogo,
                        error = previewLogo,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SokoLink",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "TANZANIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("discover_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = strings.toggleThemeDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    LanguageTogglePill(
                        language = language,
                        strings = strings,
                        onToggle = onToggleLanguage
                    )
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_marketplace,
                    contentDescription = strings.heroTitle,
                    placeholder = previewHero,
                    error = previewHero,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Navy950.copy(alpha = 0.88f), Navy900.copy(alpha = 0.30f))
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(modifier = Modifier.fillMaxWidth(0.78f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Emerald500.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = strings.heroEyebrow,
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald400,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.heroTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.84f),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Search + Region/District Filter
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = filters.query,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filters.query.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.clearFilter)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showLocationSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (filters.region != null) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_filter_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = locationLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilterChip(
                        selected = filters.listingType == null,
                        onClick = { onListingTypeChange(null) },
                        label = { Text(strings.filterAll) },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = filters.listingType == "product",
                        onClick = { onListingTypeChange(if (filters.listingType == "product") null else "product") },
                        label = { Text(strings.filterProducts) },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = filters.listingType == "service",
                        onClick = { onListingTypeChange(if (filters.listingType == "service") null else "service") },
                        label = { Text(strings.filterServices) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Category Horizontal Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filters.categoryKey == null,
                        onClick = { onCategoryChange(null) },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(MarketplaceCategory.entries) { category ->
                    FilterChip(
                        selected = filters.categoryKey == category.key,
                        onClick = {
                            onCategoryChange(if (filters.categoryKey == category.key) null else category.key)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(category.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = Emerald400
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Segmented Toggle: Products & Services vs Businesses
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("discover_tab_listings")
                ) {
                    Text("${strings.tabListings} (${filteredListings.size})")
                }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("discover_tab_businesses")
                ) {
                    Text("${strings.tabBusinesses} (${filteredBusinesses.size})")
                }
            }
        }

        // Results Section
        if (activeTab == 0) {
            when (listingsState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                }
                is UiState.Error -> item {
                    ErrorStateCard(
                        message = listingsState.message,
                        retryLabel = strings.retry,
                        onRetry = { onCategoryChange(filters.categoryKey) }
                    )
                }
                is UiState.Success -> {
                    if (filteredListings.isEmpty()) {
                        item {
                            EmptyMarketplaceState(
                                title = strings.emptyListingsTitle,
                                body = strings.emptyListingsBody,
                                ctaLabel = strings.openStorefrontCta,
                                onCtaClick = onOpenMyShop
                            )
                        }
                    } else {
                        items(filteredListings, key = { it.id }) { listing ->
                            ListingCard(
                                listing = listing,
                                language = language,
                                strings = strings,
                                onClick = { onListingClick(listing) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            when (businessesState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                }
                is UiState.Error -> item {
                    ErrorStateCard(
                        message = businessesState.message,
                        retryLabel = strings.retry,
                        onRetry = { onCategoryChange(filters.categoryKey) }
                    )
                }
                is UiState.Success -> {
                    if (filteredBusinesses.isEmpty()) {
                        item {
                            EmptyMarketplaceState(
                                title = strings.emptyBusinessesTitle,
                                body = strings.emptyBusinessesBody,
                                ctaLabel = strings.openStorefrontCta,
                                onCtaClick = onOpenMyShop
                            )
                        }
                    } else {
                        items(filteredBusinesses, key = { it.id }) { business ->
                            BusinessCard(
                                business = business,
                                language = language,
                                strings = strings,
                                onClick = { onBusinessClick(business) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        RegionDistrictPickerSheet(
            strings = strings,
            allowAllTanzania = true,
            initialRegion = filters.region,
            initialDistrict = filters.district,
            onDismiss = { showLocationSheet = false },
            onSelected = { reg, dist -> onLocationChange(reg, dist) }
        )
    }
}
