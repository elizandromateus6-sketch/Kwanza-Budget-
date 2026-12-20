package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object IconCatalog {
    fun iconFor(key: String): ImageVector = when (key) {
        "payments" -> Icons.Rounded.Payments
        "account_balance" -> Icons.Rounded.AccountBalance
        "phone_android" -> Icons.Rounded.PhoneAndroid
        "savings" -> Icons.Rounded.Savings
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        "work" -> Icons.Rounded.Work
        "storefront" -> Icons.Rounded.Storefront
        "build" -> Icons.Rounded.Build
        "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
        "attach_money" -> Icons.Rounded.AttachMoney
        "restaurant" -> Icons.Rounded.Restaurant
        "directions_car" -> Icons.Rounded.DirectionsCar
        "school" -> Icons.Rounded.School
        "local_hospital" -> Icons.Rounded.LocalHospital
        "home" -> Icons.Rounded.Home
        "wifi" -> Icons.Rounded.Wifi
        "sports_esports" -> Icons.Rounded.SportsEsports
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "family_restroom" -> Icons.Rounded.FamilyRestroom
        else -> Icons.Rounded.Category
    }

    val categoryIconOptions: List<Pair<String, String>> = listOf(
        "restaurant" to "Alimentação",
        "directions_car" to "Transporte",
        "home" to "Habitação",
        "school" to "Educação",
        "local_hospital" to "Saúde",
        "wifi" to "Comunicação",
        "sports_esports" to "Lazer",
        "shopping_bag" to "Compras",
        "family_restroom" to "Família",
        "work" to "Trabalho",
        "storefront" to "Negócio",
        "build" to "Serviços",
        "trending_up" to "Investimento",
        "attach_money" to "Dinheiro",
        "category" to "Geral",
    )

    val accountIconOptions: List<Pair<String, String>> = listOf(
        "payments" to "Numerário",
        "account_balance" to "Banco",
        "phone_android" to "Carteira digital",
        "savings" to "Poupança",
        "wallet" to "Geral",
    )
}
