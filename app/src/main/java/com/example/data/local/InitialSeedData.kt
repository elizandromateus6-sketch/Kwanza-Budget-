package com.example.data.local

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity

object InitialSeedData {
    // Contas iniciais vazias (saldo 0,00 Kz) — nunca misturar movimentações fictícias
    val starterAccounts: List<AccountEntity> = listOf(
        AccountEntity(
            name = "Dinheiro físico",
            type = "CASH",
            initialBalanceCents = 0L,
            colorIndex = 0,
            iconKey = "payments",
            note = "Carteira e numerário em mãos",
        ),
        AccountEntity(
            name = "Banco",
            type = "BANK",
            initialBalanceCents = 0L,
            colorIndex = 3,
            iconKey = "account_balance",
            note = "Conta bancária principal",
        ),
        AccountEntity(
            name = "Carteira digital",
            type = "DIGITAL_WALLET",
            initialBalanceCents = 0L,
            colorIndex = 1,
            iconKey = "phone_android",
            note = "Pagamentos móveis e carteira digital",
        ),
    )

    val incomeCategories: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Salário", type = "INCOME", colorIndex = 0, iconKey = "work", isSystemDefault = true),
        CategoryEntity(name = "Negócios", type = "INCOME", colorIndex = 1, iconKey = "storefront", isSystemDefault = true),
        CategoryEntity(name = "Serviços", type = "INCOME", colorIndex = 2, iconKey = "build", isSystemDefault = true),
        CategoryEntity(name = "Investimentos", type = "INCOME", colorIndex = 3, iconKey = "trending_up", isSystemDefault = true),
        CategoryEntity(name = "Outros rendimentos", type = "INCOME", colorIndex = 7, iconKey = "attach_money", isSystemDefault = true),
    )

    val expenseCategories: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Alimentação", type = "EXPENSE", colorIndex = 4, iconKey = "restaurant", isSystemDefault = true),
        CategoryEntity(name = "Transporte", type = "EXPENSE", colorIndex = 3, iconKey = "directions_car", isSystemDefault = true),
        CategoryEntity(name = "Educação", type = "EXPENSE", colorIndex = 8, iconKey = "school", isSystemDefault = true),
        CategoryEntity(name = "Saúde", type = "EXPENSE", colorIndex = 5, iconKey = "local_hospital", isSystemDefault = true),
        CategoryEntity(name = "Habitação", type = "EXPENSE", colorIndex = 0, iconKey = "home", isSystemDefault = true),
        CategoryEntity(name = "Comunicação", type = "EXPENSE", colorIndex = 2, iconKey = "wifi", isSystemDefault = true),
        CategoryEntity(name = "Lazer", type = "EXPENSE", colorIndex = 9, iconKey = "sports_esports", isSystemDefault = true),
        CategoryEntity(name = "Compras", type = "EXPENSE", colorIndex = 6, iconKey = "shopping_bag", isSystemDefault = true),
        CategoryEntity(name = "Família", type = "EXPENSE", colorIndex = 1, iconKey = "family_restroom", isSystemDefault = true),
        CategoryEntity(name = "Outros", type = "EXPENSE", colorIndex = 7, iconKey = "category", isSystemDefault = true),
    )

    val starterCategories: List<CategoryEntity> = incomeCategories + expenseCategories
}
