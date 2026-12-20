package com.example

import android.app.Application
import com.example.data.local.KwanzaDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.FinanceRepository

class KwanzaBudgetApp : Application() {
    val database: KwanzaDatabase by lazy { KwanzaDatabase.getInstance(this) }
    val repository: FinanceRepository by lazy { FinanceRepository(database) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
}
