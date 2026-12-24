$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

Copy-Item $screen "$screen.dialog.bak" -Force
$raw = [System.IO.File]::ReadAllText($screen, $utf8NoBom)

# 1. Import ConditionCatalog si falta
if ($raw -notmatch 'import com\.sirmamay\.kernethalasv2\.data\.ConditionCatalog') {
    $raw = $raw -replace '(import com\.sirmamay\.kernethalasv2\.model\.\*)', "`$1`r`nimport com.sirmamay.kernethalasv2.data.ConditionCatalog"
}

# 2. Pasar conditionSuggestions en la llamada a QuickEditPlayerDialog
if ($raw -notmatch 'conditionSuggestions\s*=\s*ui\.conditionSuggestions') {
    $raw = $raw -replace '(onToggleCondition\s*=\s*\{ cond -> vm\.toggleCondition\(cond\) \},)', "`$1`r`n            conditionSuggestions = ui.conditionSuggestions,"
}

# 3. Localizar inicio exacto de QuickEditPlayerDialog (incluyendo su @OptIn / @Composable)
$marker = "@OptIn(ExperimentalLayoutApi::class)`r`n@Composable`r`nprivate fun QuickEditPlayerDialog("
$idx = $raw.IndexOf($marker)
if ($idx -lt 0) {
    $marker = "@OptIn(ExperimentalLayoutApi::class)`n@Composable`nprivate fun QuickEditPlayerDialog("
    $idx = $raw.IndexOf($marker)
}
if ($idx -lt 0) {
    throw "No se encontró el marcador exacto de QuickEditPlayerDialog."
}

$prefix = $raw.Substring(0, $idx)

# Construir cadenas con acentos via [char] para evitar cualquier problema de encoding en el script
$aacute = [char]0x00E1
$eacute = [char]0x00E9
$oacute = [char]0x00F3
$ntilde = [char]0x00F1

$tAjuste   = "Ajuste r${aacute}pido de `${player.name}"
$tPerc     = "Percepci${oacute}n base"
$tSlots    = "Slots de da${ntilde}o"
$tEstados  = "Estados r${aacute}pidos"

$newDialog = @"
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickEditPlayerDialog(
    player: CharacterState,
    conditionSuggestions: List<String> = ConditionCatalog.quickConditions,
    onToggleSlot: (Int) -> Unit,
    onToggleCondition: (String) -> Unit,
    onSave: (String, (CharacterState) -> CharacterState) -> Unit,
    onDismiss: () -> Unit
) {
    var hp by remember { mutableStateOf(player.health.toString()) }
    var tough by remember { mutableStateOf(player.toughness.toString()) }
    var sanity by remember { mutableStateOf(player.sanity.toString()) }
    var aether by remember { mutableStateOf(player.aether.toString()) }
    var perc by remember { mutableStateOf((player.skills["perception"] ?: 40).toString()) }
    var bladed by remember { mutableStateOf((player.skills["bladed"] ?: 70).toString()) }
    var customCond by remember { mutableStateOf("") }

    val quickConditions = ConditionCatalog.quickConditions
    val extraActive = player.activeConditions.filterNot { active ->
        quickConditions.any { it.equals(active, ignoreCase = true) }
    }
    val filteredSuggestions = remember(customCond, conditionSuggestions, player.activeConditions) {
        val q = customCond.trim()
        val base = if (q.isEmpty()) conditionSuggestions
        else conditionSuggestions.filter { it.contains(q, ignoreCase = true) }
        base.filterNot { s -> player.activeConditions.any { it.equals(s, ignoreCase = true) } }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$tAjuste") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickNumberDieField("Health (max `${player.maxHealth})", 99, hp, { hp = it })
                QuickNumberDieField("Toughness (max `${player.maxToughness})", 99, tough, { tough = it })
                QuickNumberDieField("Aether (eff max `${player.effectiveMaxAether})", 99, aether, { aether = it })
                QuickNumberDieField("Sanity (max `${player.maxSanity})", 99, sanity, { sanity = it })
                QuickNumberDieField("$tPerc", 95, perc, { perc = it })
                QuickNumberDieField("Bladed Weapons base", 95, bladed, { bladed = it })

                Text("$tSlots", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.activeExtraDamageSlots.forEachIndexed { i, slot ->
                        FilterChip(
                            selected = slot.enabled,
                            onClick = { onToggleSlot(i) },
                            label = { Text(slot.label) }
                        )
                    }
                }

                Text("$tEstados", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickConditions.forEach { cond ->
                        val active = player.activeConditions.any { it.equals(cond, ignoreCase = true) }
                        FilterChip(
                            selected = active,
                            onClick = { onToggleCondition(cond) },
                            label = { Text(cond) }
                        )
                    }
                }

                if (extraActive.isNotEmpty()) {
                    Text("Otros estados activos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        extraActive.forEach { cond ->
                            FilterChip(
                                selected = true,
                                onClick = { onToggleCondition(cond) },
                                label = { Text(cond) }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = customCond,
                        onValueChange = { customCond = it },
                        label = { Text("Estado / stack (ej. Dazed (2))") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = customCond.trim()
                            if (clean.isNotEmpty()) {
                                onToggleCondition(clean)
                                customCond = ""
                            }
                        },
                        enabled = customCond.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar estado")
                    }
                }

                if (filteredSuggestions.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredSuggestions.forEach { sug ->
                            AssistChip(
                                onClick = { onToggleCondition(sug) },
                                label = { Text("+ $sug", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave("HP=`$hp Tough=`$tough Aeth=`$aether San=`$sanity Perc=`$perc Filo=`$bladed") { p ->
                    p.copy(
                        health = (hp.toIntOrNull() ?: p.health).coerceIn(0, p.maxHealth),
                        toughness = (tough.toIntOrNull() ?: p.toughness).coerceIn(0, p.maxToughness),
                        aether = (aether.toIntOrNull() ?: p.aether).coerceIn(0, p.effectiveMaxAether),
                        sanity = (sanity.toIntOrNull() ?: p.sanity).coerceIn(0, p.maxSanity),
                        skills = p.skills + mapOf(
                            "perception" to (perc.toIntOrNull() ?: (p.skills["perception"] ?: 40)),
                            "bladed" to (bladed.toIntOrNull() ?: (p.skills["bladed"] ?: 70))
                        )
                    )
                }
            }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
"@

$updated = $prefix + $newDialog
[System.IO.File]::WriteAllText($screen, $updated, $utf8NoBom)

# Verificar que el archivo empiece con package
$firstLine = ([System.IO.File]::ReadAllLines($screen, $utf8NoBom))[0]

Push-Location $root
$build = & .\gradlew :app:compileDebugKotlin --console=plain 2>&1
Pop-Location
$errs = $build | Where-Object { $_ -match 'e:\s+file:|FAILURE:' } | Select-Object -First 20

@(
    "=== DIALOG SAFE APPLY ===",
    "First line: $firstLine",
    "Errors: $($errs.Count)",
    ($errs -join "`n")
) -join "`n" | Set-Clipboard

Write-Host "Listo. Errores: $($errs.Count)"
