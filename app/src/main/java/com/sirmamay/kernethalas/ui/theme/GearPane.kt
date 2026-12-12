package com.sirmamay.kernethalas.ui.theme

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.model.ArmorZone
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.GearCatalog
import com.sirmamay.kernethalas.model.ItemWeight
import com.sirmamay.kernethalas.ui.KerNethalasViewModel
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GearPane(
    state: CharacterState,
    vm: KerNethalasViewModel,
    onOpenPotionAging: () -> Unit = {}
) {
    val gear = state.gear
    var pickerMode by remember { mutableStateOf<String?>(null) } // "WEAPON" | "SHIELD" | "ARMOR"
    var showAddItemDialog by remember { mutableStateOf(false) }
    var quickslotInput by remember { mutableStateOf("") }
    var lastBeltCheck by remember { mutableStateOf<String?>(null) }

    val overEncumbered = gear.usedBagSlots > gear.maxBagSlots
    val slotFraction = (gear.usedBagSlots.toFloat() / gear.maxBagSlots.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Encumbrance, Oro y Bolsas
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (overEncumbered) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Carga: ${gear.usedBagSlots} / ${gear.maxBagSlots} slots",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Maniobra: -${gear.totalManeuverabilityPenalty}  ·  Percepción: -${gear.totalPerceptionPenalty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Oro: ${gear.gold}", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { vm.adjustGold(-10) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("-10", style = MaterialTheme.typography.labelSmall) }
                        TextButton(
                            onClick = { vm.adjustGold(-1) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("-1", style = MaterialTheme.typography.labelSmall) }
                        TextButton(
                            onClick = { vm.adjustGold(1) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("+1", style = MaterialTheme.typography.labelSmall) }
                        TextButton(
                            onClick = { vm.adjustGold(10) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("+10", style = MaterialTheme.typography.labelSmall) }
                    }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { slotFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = gear.hasBackpack,
                                onCheckedChange = { vm.toggleBackpack(it) }
                            )
                            Text("Mochila (+20)", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bolsas (+5): ${gear.pouchesCount}/3", style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { vm.adjustPouches(-1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { vm.adjustPouches(1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Consumibles y suministros sincronizados con Campamento
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CryptSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Consumibles y Suministros",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberToughness
                    )
                    Text(
                        text = "Se sincronizan automáticamente con la pestaña Campamento.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Raciones", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(rations = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.rations}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(rations = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Suministros de artesano", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(crafting = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.craftingSupplies}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(crafting = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ingredientes de cocina", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(cooking = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.cookingIngredients}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(cooking = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Vendas", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(bandages = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.bandages}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(bandages = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Antorchas", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(torches = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.torches}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(torches = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Aceite de lámpara", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(lampOil = -1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("-") }
                            Text("${state.supplies.lampOil}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { vm.adjustSupplies(lampOil = 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp)
                            ) { Text("+") }
                        }
                    }
                }
            }
        }


        // 2. Arma principal y Escudo
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Armas y Escudo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { pickerMode = "WEAPON" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("Arma") }
                            OutlinedButton(
                                onClick = { pickerMode = "SHIELD" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("Escudo") }
                        }
                    }

                    val weapon = gear.mainHand
                    if (weapon != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${weapon.name} (${weapon.damageDie} ${weapon.damageType})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${weapon.skillName} · Vel: ${if (weapon.speed >= 0) "+${weapon.speed}" else "${weapon.speed}"}" +
                                            if (weapon.traits.isNotEmpty()) " · ${weapon.traits.joinToString(", ")}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { vm.clearEquippedWeapon() }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar arma")
                            }
                        }
                    } else {
                        Text("Sin arma equipada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    val shieldName = gear.offHandShieldName
                    if (shieldName != null) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$shieldName · Parada +${gear.offHandShieldParry}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Integridad: ${gear.offHandShieldIntegrity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { vm.adjustShieldIntegrity(-1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { vm.adjustShieldIntegrity(1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { vm.clearShield() }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Armadura por Zonas
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Armadura por Zonas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = { pickerMode = "ARMOR" },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) { Text("Equipar") }
                    }

                    ArmorZone.entries.forEach { zone ->
                        val piece = gear.armorPieces.firstOrNull { it.zone == zone }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (piece != null) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${zone.label}: ${piece.name} (Prot ${piece.protection})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Integridad ${piece.integrityDie}: ${piece.currentIntegrity}/${piece.maxIntegrity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { vm.adjustArmorIntegrity(zone, -1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { vm.adjustArmorIntegrity(zone, 1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { vm.removeArmorZone(zone) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Text(
                                    text = "${zone.label}: —",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Cinturón y Quickslots (hasta 4)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = gear.hasBelt,
                                onCheckedChange = { vm.toggleBelt(it) }
                            )
                            Text("Cinturón (${gear.beltQuickslots.size}/4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (gear.hasBelt && gear.beltQuickslots.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val roll = Random.nextInt(1, 5)
                                    val idx = roll - 1
                                    val lost = gear.beltQuickslots.getOrNull(idx)
                                    if (lost != null) {
                                        vm.removeBeltQuickslotAt(idx)
                                        lastBeltCheck = "Tirada de Cinturón D4=$roll: se destruyó '$lost'."
                                    } else {
                                        lastBeltCheck = "Tirada de Cinturón D4=$roll: ranura vacía."
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Casino, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tirada D4")
                            }
                        }
                    }

                    if (gear.hasBelt) {
                        if (gear.beltQuickslots.size < 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickslotInput,
                                    onValueChange = { quickslotInput = it },
                                    placeholder = { Text("Ítem en quickslot...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        vm.addBeltQuickslot(quickslotInput)
                                        quickslotInput = ""
                                    }
                                ) { Text("+") }
                            }
                        }

                        gear.beltQuickslots.forEachIndexed { idx, slotItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ranura ${idx + 1}: $slotItem", style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { vm.removeBeltQuickslotAt(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        lastBeltCheck?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = AmberToughness)
                        }
                    }
                }
            }
        }

        // 5. Mochila y Pociones
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mochila (${gear.bagItems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = onOpenPotionAging,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("Caducidad D20") }
                            Button(
                                onClick = { showAddItemDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ítem")
                            }
                        }
                    }

                    if (gear.bagItems.isEmpty()) {
                        Text(
                            "Sin objetos adicionales en mochila.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        gear.bagItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.name} x${item.quantity}" + if (item.isPotion) " [Poción]" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Peso: ${when (item.weight.name) { "NONE" -> "Nulo"; "LIGHT" -> "Ligero"; "HEAVY" -> "Pesado"; else -> "Normal" }}" +
                                                if (item.notes.isNotBlank()) " · ${item.notes}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.isPotion) {
                                        TextButton(
                                            onClick = onOpenPotionAging,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) { Text("Envejecer") }
                                    }
                                    IconButton(onClick = { vm.adjustBagItemQty(item.id, -1) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { vm.adjustBagItemQty(item.id, 1) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pickerMode?.let { mode ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { pickerMode = null }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (mode) {
                    "WEAPON" -> {
                        Text("Seleccionar Arma", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        LazyColumn(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(GearCatalog.weapons) { w ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(w.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${w.damageType} · Vel ${w.speed} · ${w.notes}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(onClick = {
                                            vm.equipWeaponFromTemplate(w)
                                            pickerMode = null
                                        }) { Text("Equipar") }
                                    }
                                }
                            }
                        }
                    }
                    "SHIELD" -> {
                        Text("Seleccionar Escudo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        GearCatalog.shields.forEach { s ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Parada +${s.parryBonus} · Integridad ${s.integrityDie}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(onClick = {
                                        vm.equipShieldFromTemplate(s)
                                        pickerMode = null
                                    }) { Text("Equipar") }
                                }
                            }
                        }
                    }
                    "ARMOR" -> {
                        Text("Equipar Armadura / Casco", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        val allArmors = remember {
                            GearCatalog.helmets + GearCatalog.torsoArmors + GearCatalog.vambraces + GearCatalog.greaves + GearCatalog.fullSuits
                        }
                        LazyColumn(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allArmors) { a ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(a.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "Prot ${a.protection} · Int ${a.integrityDie} · Zonas: ${a.zones.joinToString { it.label }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(onClick = {
                                            vm.equipArmorTemplate(a)
                                            pickerMode = null
                                        }) { Text("Equipar") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddItemDialog) {
        var name by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var weight by remember { mutableStateOf(ItemWeight.NORMAL) }
        var isPotion by remember { mutableStateOf(false) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("Agregar objeto a mochila") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cantidad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ItemWeight.entries.forEach { w ->
                            FilterChip(
                                selected = weight == w,
                                onClick = { weight = w },
                                label = { Text(w.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPotion, onCheckedChange = { isPotion = it })
                        Text("Es poción (usa Envejecimiento)", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addBagItem(
                        name = name,
                        quantity = qtyText.toIntOrNull() ?: 1,
                        weight = weight,
                        isPotion = isPotion,
                        notes = notes
                    )
                    showAddItemDialog = false
                }) { Text("Agregar") }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) { Text("Cancelar") }
            }
        )
    }
}