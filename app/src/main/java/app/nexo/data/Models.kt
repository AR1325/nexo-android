package app.nexo.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

data class Account(
    val id: String = UUID.randomUUID().toString(),
    val alias: String,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val notes: String = "",
    val archived: Boolean = false,
    val createdAt: String = LocalDate.now().toString(),
    val sortOrder: Int = 0,
)

data class Service(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val waitDays: Int,
)

data class UsageEvent(
    val id: String = UUID.randomUUID().toString(),
    val accountId: String,
    val serviceId: String,
    val exhaustedOn: String,
    val availableOn: String,
    val note: String = "",
)

data class Vault(
    val accounts: List<Account> = emptyList(),
    val services: List<Service> = initialServices(),
    val events: List<UsageEvent> = emptyList(),
) {
    companion object {
        fun initial(): Vault = Vault(
            accounts = initialAccountSlots(),
            services = initialServices(),
        )


        fun fromJson(source: String): Vault {
            val root = JSONObject(source)
            val storedAccounts = root.optJSONArray("accounts").toAccountList()
            // Upgrade untouched alpha placeholders to the current 11-slot layout without
            // overwriting any account the user has already edited or added.
            val legacyEmptySeed = storedAccounts.map { it.alias } == (1..6).map { "multi${it.toString().padStart(2, '0')}" } &&
                storedAccounts.all { it.displayName.isBlank() && it.email.isBlank() && it.password.isBlank() && it.notes.isBlank() }
            val accounts = if (legacyEmptySeed) initialAccountSlots() else storedAccounts
            val services = root.optJSONArray("services").toServiceList().ifEmpty { initialServices() }
            val events = root.optJSONArray("events").toEventList()
            return Vault(accounts = accounts, services = services, events = events)
        }
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("accounts", JSONArray().apply {
            accounts.forEach { account ->
                put(JSONObject().apply {
                    put("id", account.id)
                    put("alias", account.alias)
                    put("displayName", account.displayName)
                    put("email", account.email)
                    put("password", account.password)
                    put("notes", account.notes)
                    put("archived", account.archived)
                    put("createdAt", account.createdAt)
                    put("sortOrder", account.sortOrder)
                })
            }
        })
        root.put("services", JSONArray().apply {
            services.forEach { service ->
                put(JSONObject().apply {
                    put("id", service.id)
                    put("name", service.name)
                    put("waitDays", service.waitDays)
                })
            }
        })
        root.put("events", JSONArray().apply {
            events.forEach { event ->
                put(JSONObject().apply {
                    put("id", event.id)
                    put("accountId", event.accountId)
                    put("serviceId", event.serviceId)
                    put("exhaustedOn", event.exhaustedOn)
                    put("availableOn", event.availableOn)
                    put("note", event.note)
                })
            }
        })
        return root.toString()
    }
}

private fun initialAccountSlots(): List<Account> = listOf(
    "cuenta-01",
    "cuenta-02",
    "cuenta-03",
    "multi01",
    "multi02",
    "multi03",
    "multi04",
    "multi05",
    "multi06",
    "multi07",
    "cuenta-11",
).mapIndexed { index, alias -> Account(alias = alias, sortOrder = index) }

private fun JSONArray?.toAccountList(): List<Account> = buildList {
    if (this@toAccountList == null) return@buildList
    for (index in 0 until length()) {
        val item = optJSONObject(index) ?: continue
        val alias = item.optString("alias").trim()
        if (alias.isEmpty()) continue
        add(
            Account(
                id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                alias = alias,
                displayName = item.optString("displayName"),
                email = item.optString("email"),
                password = item.optString("password"),
                notes = item.optString("notes"),
                archived = item.optBoolean("archived"),
                createdAt = item.optString("createdAt").ifBlank { LocalDate.now().toString() },
                sortOrder = item.optInt("sortOrder", index),
            ),
        )
    }
}

private fun JSONArray?.toServiceList(): List<Service> = buildList {
    if (this@toServiceList == null) return@buildList
    for (index in 0 until length()) {
        val item = optJSONObject(index) ?: continue
        val name = item.optString("name").trim()
        val days = item.optInt("waitDays", 7)
        if (name.isNotEmpty() && days in 1..365) {
            add(Service(item.optString("id").ifBlank { UUID.randomUUID().toString() }, name, days))
        }
    }
}

private fun JSONArray?.toEventList(): List<UsageEvent> = buildList {
    if (this@toEventList == null) return@buildList
    for (index in 0 until length()) {
        val item = optJSONObject(index) ?: continue
        val accountId = item.optString("accountId")
        val serviceId = item.optString("serviceId")
        val exhaustedOn = item.optString("exhaustedOn")
        val availableOn = item.optString("availableOn")
        if (accountId.isNotBlank() && serviceId.isNotBlank() && isIsoDate(exhaustedOn) && isIsoDate(availableOn)) {
            add(
                UsageEvent(
                    id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                    accountId = accountId,
                    serviceId = serviceId,
                    exhaustedOn = exhaustedOn,
                    availableOn = availableOn,
                    note = item.optString("note"),
                ),
            )
        }
    }
}

private fun initialServices() = listOf(
    Service(id = "antigravity", name = "Antigravity", waitDays = 7),
    Service(id = "codex", name = "Codex", waitDays = 30),
)

fun isIsoDate(value: String): Boolean = runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE) }.isSuccess
fun availableDate(exhaustedOn: String, days: Int): String = LocalDate.parse(exhaustedOn).plusDays(days.toLong()).toString()
fun daysRemaining(date: String): Long = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date))
fun Long.toSpanishCountdown(): String = when {
    this < 0 -> "Disponible"
    this == 0L -> "Disponible hoy"
    this == 1L -> "1 día restante"
    else -> "$this días restantes"
}
