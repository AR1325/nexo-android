package app.nexo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.nexo.data.Account
import app.nexo.data.Service
import app.nexo.data.UsageEvent
import app.nexo.data.Vault
import app.nexo.data.VaultRepository
import app.nexo.data.availableDate
import app.nexo.data.daysRemaining
import app.nexo.data.isIsoDate
import app.nexo.data.toSpanishCountdown
import app.nexo.ui.theme.NexoTheme
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 11, 19)
        window.navigationBarColor = android.graphics.Color.rgb(8, 11, 19)
        setContent {
            NexoTheme {
                val repository = remember { VaultRepository(applicationContext) }
                NexoApp(repository)
            }
        }
    }
}

private enum class NexoTab(val title: String, val symbol: String) {
    HOME("Inicio", "⌂"), ACCOUNTS("Cuentas", "◉"), HISTORY("Historial", "◷"), SETTINGS("Ajustes", "⚙"),
}

@Composable
private fun NexoApp(repository: VaultRepository) {
    var vault by remember { mutableStateOf(Vault.initial()) }
    var selectedTab by remember { mutableStateOf(NexoTab.HOME) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var accountToEdit by remember { mutableStateOf<Account?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showUsageDialog by remember { mutableStateOf(false) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var serviceToEdit by remember { mutableStateOf<Service?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository) {
        try {
            vault = withContext(Dispatchers.IO) { repository.load() }
        } catch (error: Exception) {
            loadError = error.message ?: "No se pudo abrir la bóveda local."
        } finally {
            isLoading = false
        }
    }

    fun updateVault(transform: (Vault) -> Vault) {
        val updated = transform(vault)
        vault = updated
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.save(updated) } }
                .onFailure { saveError = "No se pudieron guardar los cambios: ${it.message}" }
        }
    }

    val activeAccounts = vault.accounts.filterNot { it.archived }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF090D18), Color(0xFF10192B), Color(0xFF080B13)),
                ),
            ),
    ) {
        AmbientGlow(Modifier.align(Alignment.TopEnd))
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                NexoBottomBar(selectedTab = selectedTab, onSelect = { selectedTab = it })
            },
        ) { innerPadding ->
            when {
                isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    Text("Preparando tu espacio…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                loadError != null -> LoadErrorScreen(
                    message = loadError.orEmpty(),
                    modifier = Modifier.padding(innerPadding),
                    onRetry = {
                        scope.launch {
                            isLoading = true
                            loadError = null
                            try {
                                vault = withContext(Dispatchers.IO) { repository.load() }
                            } catch (error: Exception) {
                                loadError = error.message ?: "No se pudo abrir la bóveda."
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                )
                else -> when (selectedTab) {
                    NexoTab.HOME -> HomeScreen(
                        vault = vault,
                        modifier = Modifier.padding(innerPadding),
                        onAddUsage = { showUsageDialog = true },
                        onOpenAccounts = { selectedTab = NexoTab.ACCOUNTS },
                        onOpenHistory = { selectedTab = NexoTab.HISTORY },
                    )
                    NexoTab.ACCOUNTS -> AccountsScreen(
                        accounts = vault.accounts,
                        showArchived = showArchived,
                        modifier = Modifier.padding(innerPadding),
                        onToggleArchived = { showArchived = !showArchived },
                        onAdd = { accountToEdit = null; showAccountDialog = true },
                        onEdit = { accountToEdit = it; showAccountDialog = true },
                        onArchive = { account ->
                            updateVault { current ->
                                current.copy(accounts = current.accounts.map {
                                    if (it.id == account.id) it.copy(archived = !it.archived) else it
                                })
                            }
                        },
                    )
                    NexoTab.HISTORY -> HistoryScreen(
                        vault = vault,
                        modifier = Modifier.padding(innerPadding),
                        onAdd = { showUsageDialog = true },
                    )
                    NexoTab.SETTINGS -> SettingsScreen(
                        services = vault.services,
                        modifier = Modifier.padding(innerPadding),
                        onEditService = { serviceToEdit = it; showServiceDialog = true },
                        onAddService = { serviceToEdit = null; showServiceDialog = true },
                    )
                }
            }
        }
        saveError?.let { message ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp, start = 18.dp, end = 18.dp)
                    .clickable { saveError = null },
                color = Color(0xFF39212B),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF9A5364)),
            ) {
                Text(message, color = Color(0xFFFFD9E0), fontSize = 11.sp, modifier = Modifier.padding(14.dp))
            }
        }
    }

    if (showAccountDialog) {
        AccountDialog(
            account = accountToEdit,
            onDismiss = { showAccountDialog = false },
            onSave = { updated ->
                updateVault { current ->
                    val exists = current.accounts.any { it.id == updated.id }
                    val accountToSave = if (exists) updated else updated.copy(
                        sortOrder = (current.accounts.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                    )
                    current.copy(accounts = if (exists) current.accounts.map { if (it.id == updated.id) accountToSave else it } else current.accounts + accountToSave)
                }
                showAccountDialog = false
            },
        )
    }

    if (showUsageDialog) {
        UsageDialog(
            accounts = activeAccounts,
            services = vault.services,
            onDismiss = { showUsageDialog = false },
            onSave = { event ->
                updateVault { it.copy(events = it.events + event) }
                showUsageDialog = false
            },
        )
    }

    if (showServiceDialog) {
        ServiceDialog(
            service = serviceToEdit,
            onDismiss = { showServiceDialog = false },
            onSave = { updated ->
                updateVault { current ->
                    val exists = current.services.any { it.id == updated.id }
                    current.copy(services = if (exists) current.services.map { if (it.id == updated.id) updated else it } else current.services + updated)
                }
                showServiceDialog = false
            },
        )
    }
}

@Composable
private fun AmbientGlow(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = 34.dp, end = 2.dp)
            .size(210.dp)
            .background(
                Brush.radialGradient(listOf(Color(0x333F7DFF), Color(0x003F7DFF))),
                CircleShape,
            ),
    )
}

@Composable
private fun NexoBottomBar(selectedTab: NexoTab, onSelect: (NexoTab) -> Unit) {
    Surface(
        color = Color(0xE6101726),
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, Color(0x333D5B87)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NexoTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(tab) }
                        .background(if (selected) Color(0x334D75B6) else Color.Transparent)
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(tab.symbol, color = if (selected) Color(0xFFB8D2FF) else Color(0xFF8290AA), fontSize = 19.sp)
                    Text(tab.title, color = if (selected) Color(0xFFEAF1FF) else Color(0xFF8E9AB0), fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

@Composable
private fun ScreenHeader(kicker: String, title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(kicker.uppercase(Locale.ROOT), color = Color(0xFF94B8F5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(title, color = Color(0xFFF5F7FC), fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
        if (subtitle != null) Text(subtitle, color = Color(0xFFA5B0C5), fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xCC1B2940), Color(0xA6121B2B), Color(0x99131A29))),
                RoundedCornerShape(24.dp),
            )
            .border(1.dp, Brush.linearGradient(listOf(Color(0x667DA7E8), Color(0x1AFFFFFF), Color(0x334A5C7B))), RoundedCornerShape(24.dp))
            .padding(16.dp),
        content = { content() },
    )
}

@Composable
private fun HomeScreen(
    vault: Vault,
    modifier: Modifier = Modifier,
    onAddUsage: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val active = vault.accounts.count { !it.archived }
    val today = LocalDate.now().toString()
    val waiting = vault.events.count { it.availableOn > today }
    val nextEvents = vault.events.filter { it.availableOn >= today }
        .sortedBy { it.availableOn }.take(3)

    ScreenColumn(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF456CB7), Color(0xFF8C7CF0))))
                        .border(1.dp, Color(0x8899BFFF), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("N", color = Color.White, fontWeight = FontWeight.Black, fontSize = 23.sp) }
                Column {
                    Text("NEXO", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                    Text("ACCOUNT MANAGEMENT", color = Color(0xFF94A4C0), fontSize = 8.sp, letterSpacing = 1.4.sp)
                }
            }
            Box(Modifier.clip(CircleShape).background(Color(0x222EBC91)).padding(horizontal = 11.dp, vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).background(Color(0xFF61D6AE), CircleShape))
                    Text("LOCAL", color = Color(0xFF93E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        ScreenHeader("Everything connected.", "Tu centro de control", "Tus cuentas, servicios y tiempos de espera en un solo lugar.")

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("CUENTAS", active.toString(), "registradas", Modifier.weight(1f))
            StatTile("EN ESPERA", waiting.toString(), "periodos activos", Modifier.weight(1f))
            StatTile("HISTORIAL", vault.events.size.toString(), "registros", Modifier.weight(1f))
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Próximas disponibilidades", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onOpenHistory) { Text("Ver historial  ›", color = Color(0xFF9ABEFF), fontSize = 11.sp) }
        }
        if (nextEvents.isEmpty()) {
            GlassPanel {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Todo despejado por ahora", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Cuando una cuota se agote, registra el evento y Nexo calculará la fecha de regreso.", color = Color(0xFFA8B4C9), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        } else {
            nextEvents.forEach { event ->
                EventCard(event, vault)
            }
        }

        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Acciones rápidas", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Button(
                    onClick = onAddUsage,
                    modifier = Modifier.fillMaxWidth().height(49.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8DB5FF), contentColor = Color(0xFF101D35)),
                ) { Text("＋  Registrar agotamiento", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onOpenAccounts, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Color(0x668DAFE8))) {
                    Text("Administrar cuentas", color = Color(0xFFDCE8FF))
                }
            }
        }
        Text("Nexo · Datos cifrados en este dispositivo", color = Color(0xFF74819A), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun StatTile(label: String, number: String, caption: String, modifier: Modifier = Modifier) {
    GlassPanel(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = Color(0xFF92A8C9), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
            Text(number, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(caption, color = Color(0xFF93A0B7), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EventCard(event: UsageEvent, vault: Vault) {
    val account = vault.accounts.firstOrNull { it.id == event.accountId }
    val service = vault.services.firstOrNull { it.id == event.serviceId }
    val remaining = daysRemaining(event.availableOn)
    GlassPanel {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(account?.alias ?: "Cuenta archivada", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(service?.name ?: "Servicio", color = Color(0xFFAAB7CC), fontSize = 11.sp)
                Text("Disponible: ${event.availableOn}", color = Color(0xFF8798B6), fontSize = 10.sp)
            }
            Text(
                remaining.toSpanishCountdown(),
                color = if (remaining <= 0) Color(0xFF79DDB8) else Color(0xFFBBD1FF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AccountsScreen(
    accounts: List<Account>,
    showArchived: Boolean,
    modifier: Modifier = Modifier,
    onToggleArchived: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Account) -> Unit,
    onArchive: (Account) -> Unit,
) {
    var query by remember(showArchived) { mutableStateOf("") }
    val filtered = accounts
        .filter { it.archived == showArchived }
        .filter { account ->
            val needle = query.trim().lowercase(Locale.ROOT)
            needle.isEmpty() || listOf(account.alias, account.displayName, account.email).any { it.lowercase(Locale.ROOT).contains(needle) }
        }
        .sortedBy { it.sortOrder }
    ScreenColumn(modifier) {
        ScreenHeader("Tu inventario", "Cuentas", "Cada cuenta conserva su identidad e historial aunque cambies el alias o el correo.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("＋ Añadir cuenta") }
            OutlinedButton(onClick = onToggleArchived, shape = RoundedCornerShape(14.dp)) { Text(if (showArchived) "Ver activas" else "Archivadas") }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar alias, nombre o correo") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Text("${filtered.size} ${if (showArchived) "archivadas" else "cuentas activas"}", color = Color(0xFF9BAAC2), fontSize = 11.sp)
        if (filtered.isEmpty()) {
            EmptyPanel(if (query.isNotBlank()) "Sin resultados" else if (showArchived) "No hay cuentas archivadas" else "Todavía no tienes cuentas aquí", "Prueba con otro término o cambia de vista para consultar las archivadas.")
        } else {
            filtered.forEach { account ->
                AccountCard(account, onEdit = { onEdit(account) }, onArchive = { onArchive(account) })
            }
        }
        Text("Las cuentas se archivan, no se borran, para conservar los registros asociados.", color = Color(0xFF78859C), fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun AccountCard(account: Account, onEdit: () -> Unit, onArchive: () -> Unit) {
    GlassPanel {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(account.alias, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(account.displayName.ifBlank { "Sin nombre visible" }, color = Color(0xFFA8B5CA), fontSize = 11.sp)
                    Text(account.email.ifBlank { "Correo pendiente de completar" }, color = Color(0xFF8294B3), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.clip(CircleShape).background(Color(0x334F80C7)).padding(10.dp)) {
                    Text(account.alias.take(1).uppercase(), color = Color(0xFFC7DAFF), fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Editar") }
                TextButton(onClick = onArchive) { Text(if (account.archived) "Restaurar" else "Archivar", color = Color(0xFFB8C9E8)) }
            }
        }
    }
}

@Composable
private fun HistoryScreen(vault: Vault, modifier: Modifier = Modifier, onAdd: () -> Unit) {
    val ordered = vault.events.sortedByDescending { it.exhaustedOn }
    ScreenColumn(modifier) {
        ScreenHeader("Actividad", "Historial", "Cada agotamiento queda guardado como un evento independiente.")
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("＋ Registrar agotamiento") }
        Text("${ordered.size} registros", color = Color(0xFF9BAAC2), fontSize = 11.sp)
        if (ordered.isEmpty()) {
            EmptyPanel("Aún no hay registros", "Registra cuándo se agota una cuota para calcular la próxima disponibilidad.")
        } else {
            ordered.forEach { event ->
                val account = vault.accounts.firstOrNull { it.id == event.accountId }
                val service = vault.services.firstOrNull { it.id == event.serviceId }
                GlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${account?.alias ?: "Cuenta archivada"} · ${service?.name ?: "Servicio"}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Agotado: ${event.exhaustedOn}", color = Color(0xFFA8B5CA), fontSize = 11.sp)
                        Text("Disponible: ${event.availableOn}", color = Color(0xFFBBD1FF), fontSize = 11.sp)
                        if (event.note.isNotBlank()) Text(event.note, color = Color(0xFF8291AA), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    services: List<Service>,
    modifier: Modifier = Modifier,
    onEditService: (Service) -> Unit,
    onAddService: () -> Unit,
) {
    ScreenColumn(modifier) {
        ScreenHeader("Preferencias", "Ajustes", "Configura los periodos que Nexo usa para calcular las fechas.")
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Periodos por servicio", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                services.forEach { service ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(service.name, color = Color.White, fontWeight = FontWeight.Medium)
                            Text("${service.waitDays} días de espera", color = Color(0xFF9BAAC2), fontSize = 11.sp)
                        }
                        TextButton(onClick = { onEditService(service) }) { Text("Editar") }
                    }
                }
                OutlinedButton(onClick = onAddService, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("＋ Añadir servicio") }
            }
        }
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privacidad", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("AES-256-GCM · Clave en Android Keystore", color = Color(0xFFBBD1FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("La bóveda se guarda en el almacenamiento privado de la app. No hay cuenta online, analíticas ni conexión con Google, OpenAI o servicios externos.", color = Color(0xFFA6B3C8), fontSize = 11.sp, lineHeight = 17.sp)
                Text("Las copias de seguridad automáticas de Android están desactivadas para evitar separar la bóveda cifrada de su clave local.", color = Color(0xFF8291AA), fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
        Text("NEXO · 0.1.0-alpha01", color = Color(0xFF71809A), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun EmptyPanel(title: String, body: String) {
    GlassPanel {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(body, color = Color(0xFFA8B4C9), fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun AccountDialog(account: Account?, onDismiss: () -> Unit, onSave: (Account) -> Unit) {
    var alias by remember(account?.id) { mutableStateOf(account?.alias.orEmpty()) }
    var displayName by remember(account?.id) { mutableStateOf(account?.displayName.orEmpty()) }
    var email by remember(account?.id) { mutableStateOf(account?.email.orEmpty()) }
    var password by remember(account?.id) { mutableStateOf(account?.password.orEmpty()) }
    var notes by remember(account?.id) { mutableStateOf(account?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (account == null) "Nueva cuenta" else "Editar cuenta") },
        text = {
            Column(Modifier.fillMaxWidth().height(430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(alias, { alias = it }, label = { Text("Alias") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Nombre visible") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                OutlinedTextField(password, { password = it }, label = { Text("Contraseña") }, singleLine = true, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text("Las credenciales se cifran antes de escribirse en el dispositivo.", color = Color(0xFF8E9DB5), fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(
                enabled = alias.isNotBlank(),
                onClick = {
                    onSave(
                        Account(
                            id = account?.id ?: UUID.randomUUID().toString(),
                            alias = alias.trim(),
                            displayName = displayName.trim(),
                            email = email.trim(),
                            password = password,
                            notes = notes.trim(),
                            archived = account?.archived ?: false,
                            createdAt = account?.createdAt ?: LocalDate.now().toString(),
                            sortOrder = account?.sortOrder ?: Int.MAX_VALUE,
                        ),
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun UsageDialog(
    accounts: List<Account>,
    services: List<Service>,
    onDismiss: () -> Unit,
    onSave: (UsageEvent) -> Unit,
) {
    var selectedAccount by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var selectedService by remember(services) { mutableStateOf(services.firstOrNull()?.id.orEmpty()) }
    var accountMenu by remember { mutableStateOf(false) }
    var serviceMenu by remember { mutableStateOf(false) }
    var exhaustedOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    var availableOverride by remember { mutableStateOf("") }

    val service = services.firstOrNull { it.id == selectedService }
    val calculatedAvailability = runCatching { availableDate(exhaustedOn, service?.waitDays ?: 7) }.getOrDefault("")
    val availableOn = availableOverride.ifBlank { calculatedAvailability }
    val valid = accounts.any { it.id == selectedAccount } && service != null && isIsoDate(exhaustedOn) && isIsoDate(availableOn)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar agotamiento") },
        text = {
            Column(Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    OutlinedButton(onClick = { accountMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(accounts.firstOrNull { it.id == selectedAccount }?.alias ?: "Seleccionar cuenta", maxLines = 1)
                    }
                    DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                        accounts.forEach { account ->
                            DropdownMenuItem(text = { Text(account.alias) }, onClick = { selectedAccount = account.id; accountMenu = false })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { serviceMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(service?.name ?: "Seleccionar servicio", maxLines = 1)
                    }
                    DropdownMenu(expanded = serviceMenu, onDismissRequest = { serviceMenu = false }) {
                        services.forEach { item ->
                            DropdownMenuItem(text = { Text("${item.name} · ${item.waitDays} días") }, onClick = { selectedService = item.id; availableOverride = ""; serviceMenu = false })
                        }
                    }
                }
                OutlinedTextField(exhaustedOn, { exhaustedOn = it; availableOverride = "" }, label = { Text("Fecha de agotamiento · AAAA-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(calculatedAvailability, {}, label = { Text("Fecha calculada") }, readOnly = true, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(availableOverride, { availableOverride = it }, label = { Text("Cambiar disponibilidad (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Nota (opcional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text("El periodo depende del servicio y se suma a la fecha de agotamiento.", color = Color(0xFF8E9DB5), fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(
                    UsageEvent(
                        accountId = selectedAccount,
                        serviceId = selectedService,
                        exhaustedOn = exhaustedOn,
                        availableOn = availableOn,
                        note = note.trim(),
                    ),
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun ServiceDialog(service: Service?, onDismiss: () -> Unit, onSave: (Service) -> Unit) {
    var name by remember(service?.id) { mutableStateOf(service?.name.orEmpty()) }
    var days by remember(service?.id) { mutableStateOf((service?.waitDays ?: 7).toString()) }
    val waitDays = days.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (service == null) "Nuevo servicio" else "Editar servicio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(days, { days = it.filter(Char::isDigit).take(3) }, label = { Text("Días de espera") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text("Puedes usar entre 1 y 365 días.", color = Color(0xFF8E9DB5), fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && waitDays != null && waitDays in 1..365, onClick = {
                onSave(Service(id = service?.id ?: UUID.randomUUID().toString(), name = name.trim(), waitDays = waitDays ?: 7))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun LoadErrorScreen(message: String, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No se pudo abrir Nexo", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(message, color = Color(0xFFAAB7CC), fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Reintentar") }
    }
}
