package com.example.domain.service

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.BackupPayload
import com.example.domain.model.TransactionType
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

object BackupExportService {
    private const val BACKUP_SCHEMA_VERSION = 1

    fun toJsonBackup(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
    ): String {
        val root = JSONObject()
        root.put("app", "Kwanza Budget")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("currency", "AOA")

        val accountsArr = JSONArray()
        accounts.forEach { acc ->
            accountsArr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("name", acc.name)
                    put("type", acc.type)
                    put("initialBalanceCents", acc.initialBalanceCents)
                    put("colorIndex", acc.colorIndex)
                    put("iconKey", acc.iconKey)
                    put("note", acc.note)
                    put("createdAtMillis", acc.createdAtMillis)
                    put("bankName", acc.bankName)
                    put("cardTitle", acc.cardTitle)
                    put("cardStartHex", acc.cardStartHex)
                    put("cardEndHex", acc.cardEndHex)
                    put("cardAccentHex", acc.cardAccentHex)
                    put("cardTextDark", acc.cardTextDark)
                    put("isCustomVisual", acc.isCustomVisual)
                },
            )
        }
        root.put("accounts", accountsArr)

        val categoriesArr = JSONArray()
        categories.forEach { cat ->
            categoriesArr.put(
                JSONObject().apply {
                    put("id", cat.id)
                    put("name", cat.name)
                    put("type", cat.type)
                    put("colorIndex", cat.colorIndex)
                    put("iconKey", cat.iconKey)
                    put("isSystemDefault", cat.isSystemDefault)
                },
            )
        }
        root.put("categories", categoriesArr)

        val txArr = JSONArray()
        transactions.forEach { tx ->
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("amountCents", tx.amountCents)
                    put("description", tx.description)
                    if (tx.categoryId != null) put("categoryId", tx.categoryId) else put("categoryId", JSONObject.NULL)
                    put("accountId", tx.accountId)
                    if (tx.destinationAccountId != null) put("destinationAccountId", tx.destinationAccountId)
                    else put("destinationAccountId", JSONObject.NULL)
                    put("dateMillis", tx.dateMillis)
                    put("notes", tx.notes)
                    put("clientRequestId", tx.clientRequestId)
                    put("createdAtMillis", tx.createdAtMillis)
                },
            )
        }
        root.put("transactions", txArr)

        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): Result<BackupPayload> {
        return runCatching {
            val root = JSONObject(jsonText)
            val version = root.optInt("schemaVersion", 1)
            val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())
            val currency = root.optString("currency", "AOA")

            val accounts = mutableListOf<AccountEntity>()
            val accArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accArr.length()) {
                val obj = accArr.getJSONObject(i)
                accounts.add(
                    AccountEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name").trim(),
                        type = obj.optString("type", "BANK"),
                        initialBalanceCents = obj.optLong("initialBalanceCents", 0L),
                        colorIndex = obj.optInt("colorIndex", 0),
                        iconKey = obj.optString("iconKey", "wallet"),
                        note = obj.optString("note", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        bankName = obj.optString("bankName", ""),
                        cardTitle = obj.optString("cardTitle", ""),
                        cardStartHex = obj.optString("cardStartHex", ""),
                        cardEndHex = obj.optString("cardEndHex", ""),
                        cardAccentHex = obj.optString("cardAccentHex", ""),
                        cardTextDark = obj.optBoolean("cardTextDark", false),
                        isCustomVisual = obj.optBoolean("isCustomVisual", false),
                    ),
                )
            }

            val categories = mutableListOf<CategoryEntity>()
            val catArr = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArr.length()) {
                val obj = catArr.getJSONObject(i)
                categories.add(
                    CategoryEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name").trim(),
                        type = obj.optString("type", "EXPENSE"),
                        colorIndex = obj.optInt("colorIndex", 0),
                        iconKey = obj.optString("iconKey", "category"),
                        isSystemDefault = obj.optBoolean("isSystemDefault", false),
                    ),
                )
            }

            val transactions = mutableListOf<TransactionEntity>()
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val catId = if (obj.isNull("categoryId")) null else obj.optLong("categoryId")
                val destId = if (obj.isNull("destinationAccountId")) null else obj.optLong("destinationAccountId")
                transactions.add(
                    TransactionEntity(
                        id = obj.getLong("id"),
                        type = obj.getString("type"),
                        amountCents = obj.getLong("amountCents"),
                        description = obj.getString("description"),
                        categoryId = catId,
                        accountId = obj.getLong("accountId"),
                        destinationAccountId = destId,
                        dateMillis = obj.getLong("dateMillis"),
                        notes = obj.optString("notes", ""),
                        clientRequestId = obj.optString("clientRequestId").ifBlank { UUID.randomUUID().toString() },
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    ),
                )
            }

            require(accounts.isNotEmpty()) { "O ficheiro de cópia de segurança não contém contas válidas." }
            BackupPayload(version, exportedAt, currency, accounts, categories, transactions)
        }
    }

    fun toCsvExport(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
    ): String {
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }

        val sb = StringBuilder()
        // UTF-8 BOM for proper Excel/Sheets opening
        sb.append('\uFEFF')
        sb.appendLine("Data;Tipo;Descrição;Categoria;Conta Origem;Conta Destino;Valor (AOA);Observações")

        transactions.sortedByDescending { it.dateMillis }.forEach { tx ->
            val date = DateUtils.formatDate(tx.dateMillis)
            val typeLabel = TransactionType.fromRaw(tx.type).label
            val categoryName = tx.categoryId?.let { catMap[it]?.name } ?: "—"
            val sourceName = accMap[tx.accountId]?.name ?: "—"
            val destName = tx.destinationAccountId?.let { accMap[it]?.name } ?: "—"
            val amountStr = String.format(Locale.US, "%.2f", tx.amountCents / 100.0).replace('.', ',')
            sb.appendLine(
                listOf(
                    csvEscape(date),
                    csvEscape(typeLabel),
                    csvEscape(tx.description),
                    csvEscape(categoryName),
                    csvEscape(sourceName),
                    csvEscape(destName),
                    csvEscape(amountStr),
                    csvEscape(tx.notes),
                ).joinToString(";"),
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(";") || clean.contains("\"") || clean.contains(",")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
