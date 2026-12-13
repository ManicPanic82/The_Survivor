package com.manicpanic82.survivor.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.manicpanic82.survivor.di.AppContainer
import com.manicpanic82.survivor.domain.preparedness.PreparedItem
import com.manicpanic82.survivor.domain.preparedness.PreparedKind
import com.manicpanic82.survivor.domain.preparedness.PreparednessLogic
import kotlinx.coroutines.launch
import java.util.UUID

/** Phase 11 minimal preparedness + local emergency contacts. Glove rule: every action is an explicit button. */
@Composable
fun PreparednessScreen(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var label by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var expiryDay by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(PreparedKind.CHECKLIST) }
    var contactName by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }

    val checklists by container.preparednessRepository.items(PreparedKind.CHECKLIST).collectAsState(initial = emptyList())
    val inventory by container.preparednessRepository.items(PreparedKind.INVENTORY).collectAsState(initial = emptyList())
    val plans by container.preparednessRepository.items(PreparedKind.PLAN).collectAsState(initial = emptyList())
    val contacts by container.emergencyContactRepository.contacts().collectAsState(initial = emptyList())
    val todayEpochDay = System.currentTimeMillis() / 86_400_000L

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Preparedness", style = MaterialTheme.typography.titleLarge)
        Text(
            "Plans, checklists and inventory stored only on this device. Nothing here leaves the phone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Checklist completion: ${PreparednessLogic.completionPercent(checklists)}% done",
            style = MaterialTheme.typography.bodyLarge,
        )

        Text("Add an item", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in PreparedKind.entries) {
                if (k == kind) {
                    Button(
                        onClick = { kind = k },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(k.name) }
                } else {
                    OutlinedButton(
                        onClick = { kind = k },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(k.name) }
                }
            }
        }
        OutlinedTextField(
            value = label, onValueChange = { label = it },
            label = { Text("Label") }, placeholder = { Text("e.g. Torch and batteries") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        OutlinedTextField(
            value = quantity, onValueChange = { quantity = it },
            label = { Text("Quantity (inventory)") }, placeholder = { Text("e.g. 4 litres, 2") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        OutlinedTextField(
            value = expiryDay, onValueChange = { expiryDay = it.filter { c -> c.isDigit() } },
            label = { Text("Expiry — days since epoch (optional)") },
            placeholder = { Text("Leave blank if none") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Button(
            onClick = {
                val text = label.trim()
                if (text.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    scope.launch {
                        container.preparednessRepository.add(
                            PreparedItem(
                                id = UUID.randomUUID().toString(), label = text, kind = kind,
                                quantity = quantity.trim().ifBlank { null },
                                expiryEpochDay = expiryDay.trim().toLongOrNull(),
                                createdAt = now, updatedAt = now,
                            )
                        )
                    }
                    label = ""; quantity = ""; expiryDay = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = label.isNotBlank(),
        ) { Text("Add item") }

        HorizontalDivider()
        Text("Checklists", style = MaterialTheme.typography.titleMedium)
        if (checklists.isEmpty()) {
            Text("No checklist items yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (item in checklists) {
                PreparedRow(
                    item = item, todayEpochDay = todayEpochDay,
                    showToggle = true,
                    onToggle = { scope.launch { container.preparednessRepository.toggleDone(item.id, !item.done) } },
                    onDelete = { scope.launch { container.preparednessRepository.delete(item.id) } },
                )
            }
        }

        HorizontalDivider()
        Text("Inventory", style = MaterialTheme.typography.titleMedium)
        if (inventory.isEmpty()) {
            Text("No inventory items yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (item in inventory) {
                PreparedRow(
                    item = item, todayEpochDay = todayEpochDay, showToggle = false,
                    onToggle = {}, onDelete = { scope.launch { container.preparednessRepository.delete(item.id) } },
                )
            }
        }

        HorizontalDivider()
        Text("Plan notes", style = MaterialTheme.typography.titleMedium)
        if (plans.isEmpty()) {
            Text("No plan notes yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (item in plans) {
                PreparedRow(
                    item = item, todayEpochDay = todayEpochDay, showToggle = false,
                    onToggle = {}, onDelete = { scope.launch { container.preparednessRepository.delete(item.id) } },
                )
            }
        }

        HorizontalDivider()
        Text("Emergency contacts (this device only)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Stored locally. The Call button opens your phone dialler (ACTION_DIAL) — Survivor never places a call.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = contactName, onValueChange = { contactName = it },
            label = { Text("Contact name") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        OutlinedTextField(
            value = contactNumber, onValueChange = { contactNumber = it },
            label = { Text("Phone number") }, placeholder = { Text("e.g. 01632 960001") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Button(
            onClick = {
                val name = contactName.trim()
                val number = contactNumber.trim()
                if (name.isNotEmpty() && number.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    scope.launch {
                        container.emergencyContactRepository.add(
                            com.manicpanic82.survivor.domain.preparedness.EmergencyContactDraft(
                                id = UUID.randomUUID().toString(), name = name, phoneNumber = number,
                                createdAt = now, updatedAt = now,
                            )
                        )
                    }
                    contactName = ""; contactNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = contactName.isNotBlank() && contactNumber.isNotBlank(),
        ) { Text("Add contact") }

        if (contacts.isEmpty()) {
            Text("No emergency contacts stored yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (c in contacts) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.name, style = MaterialTheme.typography.bodyLarge)
                        Text(c.phoneNumber, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${c.phoneNumber}")
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Call (opens dialler)") }
                            OutlinedButton(
                                onClick = { scope.launch { container.emergencyContactRepository.delete(c.id) } },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Delete") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PreparedRow(
    item: PreparedItem,
    todayEpochDay: Long,
    showToggle: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val expiry = PreparednessLogic.expiryStatus(item.expiryEpochDay, todayEpochDay)
    val days = PreparednessLogic.daysUntilExpiry(item.expiryEpochDay, todayEpochDay)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                (if (item.done) "Done — " else "") + item.label,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (item.kind == PreparedKind.INVENTORY) {
                Text("Quantity: ${item.quantity ?: "not recorded"}", style = MaterialTheme.typography.bodyMedium)
                // Expiry is text first; colour is never the only carrier.
                Text(
                    "Expiry: ${PreparednessLogic.expiryLabel(expiry, days)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else if (item.expiryEpochDay != null) {
                Text("Expiry: ${PreparednessLogic.expiryLabel(expiry, days)}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Kind: ${item.kind.name}${if (item.done) " · done" else ""}", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showToggle) {
                    OutlinedButton(onClick = onToggle, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (item.done) "Mark not done" else "Mark done")
                    }
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete") }
            }
        }
    }
}
