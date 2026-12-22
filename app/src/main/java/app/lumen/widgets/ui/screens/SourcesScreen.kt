package app.lumen.widgets.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lumen.widgets.data.model.CustomApiConnector
import app.lumen.widgets.data.model.DiscoveredAppApi
import app.lumen.widgets.data.model.IntentPayload
import app.lumen.widgets.data.model.NotificationRecord
import java.util.UUID

@Composable
fun SourcesScreen(
    notifGranted: Boolean,
    calendarGranted: Boolean,
    usageGranted: Boolean,
    notifications: List<NotificationRecord>,
    connectors: List<CustomApiConnector>,
    discoveredApis: List<DiscoveredAppApi>,
    intentPayloads: List<IntentPayload>,
    onPermissionsChanged: () -> Unit,
    onClearNotifications: () -> Unit,
    onClearIntents: () -> Unit,
    onSaveConnector: (CustomApiConnector, String?) -> Unit,
    onDeleteConnector: (String) -> Unit,
    onTestConnector: (CustomApiConnector) -> Unit,
    onInspectContextJson: suspend () -> String
) {
    val context = LocalContext.current
    var showAddConnector by remember { mutableStateOf(false) }
    var inspectedJson by remember { mutableStateOf<String?>(null) }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onPermissionsChanged() }

    val scopeLauncher = remember { mutableStateOf(false) }
    if (scopeLauncher.value) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            inspectedJson = onInspectContextJson()
            scopeLauncher.value = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Context Sources", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Connect notifications, system settings & app APIs with full transparency",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = { scopeLauncher.value = true }) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inspect")
                }
            }
        }

        item {
            Text("Device & OS Permissions", style = MaterialTheme.typography.titleMedium)
        }

        item {
            PermissionRowCard(
                title = "Notification & Media Listener",
                subtitle = "Reads approved app notifications & active media sessions locally. OTPs are scrubbed automatically.",
                granted = notifGranted,
                buttonLabel = if (notifGranted) "Manage" else "Enable",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }.onFailure {
                        Toast.makeText(context, "Open Settings → Apps → Special app access → Notification access", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        item {
            PermissionRowCard(
                title = "Calendar Content Provider API",
                subtitle = "Reads upcoming 24-hour events for briefing and countdown widgets.",
                granted = calendarGranted,
                buttonLabel = if (calendarGranted) "Granted" else "Grant",
                onClick = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) }
            )
        }

        item {
            PermissionRowCard(
                title = "Usage Stats API (Screen Time)",
                subtitle = "Optional daily screen-time and top-app balance metrics for Focus widgets.",
                granted = usageGranted,
                buttonLabel = if (usageGranted) "Manage" else "Enable",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }.onFailure {
                        Toast.makeText(context, "Open Settings → Special app access → Usage access", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Custom REST / App API Connectors", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { showAddConnector = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add API")
                }
            }
        }

        items(connectors, key = { it.id }) { connector ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(connector.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = connector.enabled,
                            onCheckedChange = { onSaveConnector(connector.copy(enabled = it), null) }
                        )
                    }
                    Text(connector.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    Text("Status: ${connector.lastStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    if (connector.lastPayloadPreview.isNotBlank()) {
                        Text(
                            connector.lastPayloadPreview.take(140),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onTestConnector(connector) }) { Text("Test") }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onDeleteConnector(connector.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete connector")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tasker / MacroDroid / App Intent Bridge", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Any app can broadcast structured JSON or text directly into Lumen's Gemini context pool:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Action: app.lumen.widgets.ACTION_PUSH_CONTEXT\nExtras: source, tag, payload, refresh (bool)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (intentPayloads.isNotEmpty()) {
                        Text("${intentPayloads.size} bridged payloads buffered.", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = onClearIntents) { Text("Clear Intent Buffer") }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Buffered Notifications (${notifications.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onClearNotifications) { Text("Clear") }
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                Text(
                    "No notifications buffered yet. Enable Notification Access above to include live alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(notifications.take(5), key = { it.key }) { record ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${record.appLabel} · ${record.title}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (record.text.isNotBlank()) {
                                Text(record.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (discoveredApis.isNotEmpty()) {
            item {
                Text("Discovered Device App APIs (${discoveredApis.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(discoveredApis.take(6), key = { it.packageName }) { api ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(api.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(api.capability, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddConnector) {
        AddConnectorDialog(
            onDismiss = { showAddConnector = false },
            onAdd = { connector, token ->
                onSaveConnector(connector, token)
                showAddConnector = false
            }
        )
    }

    inspectedJson?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { inspectedJson = null },
            title = { Text("Live Context Payload") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Exact scrubbed JSON sent to Gemini when synthesizing:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(jsonText, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedJson = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onClick) { Text(buttonLabel) }
        }
    }
}

@Composable
private fun AddConnectorDialog(
    onDismiss: () -> Unit,
    onAdd: (CustomApiConnector, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var headerName by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add REST / App API") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Home Assistant)") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Endpoint URL (HTTPS or LAN)") }, singleLine = true)
                OutlinedTextField(value = headerName, onValueChange = { headerName = it }, label = { Text("Auth Header (optional, e.g. Authorization)") }, singleLine = true)
                OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Header Value / Token (Keystore encrypted)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && url.startsWith("http"),
                onClick = {
                    val id = "api_${UUID.randomUUID().toString().take(8)}"
                    onAdd(
                        CustomApiConnector(
                            id = id,
                            name = name.trim(),
                            url = url.trim(),
                            authHeaderName = headerName.trim(),
                            hasSecret = token.isNotBlank()
                        ),
                        token.takeIf { it.isNotBlank() }
                    )
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
