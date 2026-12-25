package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.i18n.AppLanguage

enum class MarketplaceCategory(
    val key: String,
    val labelEn: String,
    val labelSw: String,
    val icon: ImageVector
) {
    RETAIL("retail", "Retail & Shops", "Maduka & Rejareja", Icons.Rounded.Storefront),
    ELECTRONICS("electronics", "Electronics", "Vifaa vya Kielektroniki", Icons.Rounded.Devices),
    FASHION("fashion", "Fashion & Clothing", "Mitindo & Mavazi", Icons.Rounded.Checkroom),
    FOOD_GROCERIES("food_groceries", "Food & Groceries", "Chakula & Vyakula", Icons.Rounded.LocalGroceryStore),
    AGRICULTURE("agriculture", "Agriculture", "Kilimo & Mifugo", Icons.Rounded.Agriculture),
    CONSTRUCTION("construction", "Construction", "Ujenzi & Vifaa", Icons.Rounded.Construction),
    AUTOMOTIVE("automotive", "Automotive", "Magari & Vipuri", Icons.Rounded.DirectionsCar),
    HOME_SERVICES("home_services", "Home Services", "Huduma za Nyumbani", Icons.Rounded.Build),
    PROFESSIONAL("professional", "Professional", "Huduma za Kitaalamu", Icons.Rounded.BusinessCenter),
    HEALTH_BEAUTY("health_beauty", "Health & Beauty", "Afya & Urembo", Icons.Rounded.Spa),
    TRANSPORT_LOGISTICS("transport_logistics", "Transport & Delivery", "Usafiri & Usambazaji", Icons.Rounded.LocalShipping),
    OTHER("other", "Other", "Nyinginezo", Icons.Rounded.Category);

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.SW) labelSw else labelEn

    companion object {
        fun fromKey(key: String?): MarketplaceCategory =
            entries.firstOrNull { it.key == key } ?: OTHER
    }
}

enum class PaymentMethodOption(
    val key: String,
    val labelEn: String,
    val labelSw: String,
    val hintEn: String,
    val hintSw: String
) {
    MPESA("mpesa", "M-Pesa (Vodacom)", "M-Pesa (Vodacom)", "Pay via M-Pesa and submit the confirmation code.", "Lipa kwa M-Pesa kisha weka namba ya muamala."),
    TIGOPESA("tigopesa", "Mixx by Yas / Tigo Pesa", "Mixx by Yas / Tigo Pesa", "Pay via Tigo Pesa and submit the reference code.", "Lipa kwa Tigo Pesa kisha weka kumbukumbu."),
    AIRTEL_MONEY("airtel_money", "Airtel Money", "Airtel Money", "Pay via Airtel Money and share your transaction ID.", "Lipa kwa Airtel Money kisha weka kumbukumbu."),
    HALOPESA("halopesa", "HaloPesa", "HaloPesa", "Pay via HaloPesa and submit the receipt reference.", "Lipa kwa HaloPesa kisha weka namba ya risiti."),
    BANK_TRANSFER("bank_transfer", "Bank Transfer", "Uhamisho wa Benki", "Transfer via CRDB, NMB, or bank and enter reference.", "Hamisha kupitia benki kisha weka kumbukumbu."),
    CASH_ON_DELIVERY("cash_on_delivery", "Cash on Delivery", "Lipa Ukipokea", "Pay in cash directly upon delivery or completion.", "Lipa taslimu unapopokea bidhaa au huduma.");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.SW) labelSw else labelEn

    fun hint(language: AppLanguage): String =
        if (language == AppLanguage.SW) hintSw else hintEn

    companion object {
        fun fromKey(key: String?): PaymentMethodOption =
            entries.firstOrNull { it.key == key } ?: MPESA
    }
}
