import re
from pathlib import Path

ROOT = Path(r"C:\Users\mario\AndroidStudioProjects\KerNethalasCompanion")
JAVA = ROOT / "app" / "src" / "main" / "java" / "com" / "sirmamay" / "kernethalas"

GRADLE_FILE = ROOT / "app" / "build.gradle.kts"
CHAR_MODELS = JAVA / "model" / "CharacterModels.kt"
BESTIARY_MODELS = JAVA / "model" / "BestiaryModels.kt"
VM_FILE = JAVA / "ui" / "theme" / "KerNethalasViewModel.kt"
COMBAT_VM = JAVA / "ui" / "theme" / "CombatViewModel.kt"
COMBAT_PANE = JAVA / "ui" / "theme" / "CombatPane.kt"
COOP_SYNC = JAVA / "ui" / "theme" / "CoopSyncManager.kt"
MAIN_SCREEN = JAVA / "ui" / "theme" / "MainScreen.kt"
STORY_TOOLS = JAVA / "ui" / "theme" / "StoryGuidedTools.kt"
STORY_GUIDE = JAVA / "ui" / "theme" / "StoryGuideScreen.kt"


def replace_once(path: Path, old: str, new: str, label: str, skip_if: str | None = None) -> None:
    text = path.read_text(encoding="utf-8")
    if skip_if and skip_if in text:
        print(f"SKIP: {label}")
        return
    assert old in text, f"No encontré el bloque esperado en {path.name} ({label})."
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    print(f"OK: {label}")


def patch_version() -> None:
    text = GRADLE_FILE.read_text(encoding="utf-8")
    text = re.sub(r"versionCode\s*=\s*\d+", "versionCode = 32", text, count=1)
    text = re.sub(r'versionName\s*=\s*"[^"]+"', 'versionName = "1.18.12"', text, count=1)
    GRADLE_FILE.write_text(text, encoding="utf-8")
    print("OK: app/build.gradle.kts -> v1.18.12 (versionCode = 32).")


def patch_character_models() -> None:
    # 1. Agregar D12 a UsageDie
    old_die = """@Serializable
enum class UsageDie(val label: String) {
    D10("D10"),
    D8("D8"),
    D6("D6"),
    D4("D4");

    fun stepDown(): UsageDie? = when (this) {
        D10 -> D8
        D8 -> D6
        D6 -> D4
        D4 -> null
    }
}"""
    new_die = """@Serializable
enum class UsageDie(val label: String) {
    D12("D12"),
    D10("D10"),
    D8("D8"),
    D6("D6"),
    D4("D4");

    fun stepDown(): UsageDie? = when (this) {
        D12 -> D10
        D10 -> D8
        D8 -> D6
        D6 -> D4
        D4 -> null
    }
}"""
    replace_once(CHAR_MODELS, old_die, new_die, "CharacterModels.kt (D12 en UsageDie)", skip_if='D12("D12")')

    # 2. domainDie inicia en D12 + lairFound + domainEventAlert
    old_domain = """    val domainDie: UsageDie = UsageDie.D10,
    val growingDarknessAlert: Boolean = false,"""
    new_domain = """    val domainDie: UsageDie = UsageDie.D12,
    val lairFound: Boolean = false,
    val domainEventAlert: String? = null,
    val growingDarknessAlert: Boolean = false,"""
    replace_once(CHAR_MODELS, old_domain, new_domain, "CharacterModels.kt (domainDie D12, lairFound, domainEventAlert)", skip_if="val lairFound: Boolean")

    # 3. Condiciones faltantes en standardConditions
    old_cond = """        val standardConditions = listOf(
            "Bleeding", "Poisoned", "Burning", "Blinded", "Stunned", "Prone", "Diseased"
        )"""
    new_cond = """        val standardConditions = listOf(
            "Bleeding", "Poisoned", "Burning", "Blinded", "Dazed",
            "Entangled", "Frightened", "Paralyzed", "Prone", "Stunned", "Diseased"
        )"""
    replace_once(CHAR_MODELS, old_cond, new_cond, "CharacterModels.kt (condiciones completas)", skip_if='"Entangled"')


def patch_bestiary_models() -> None:
    # 1. coopScaling en CombatUiState
    old_ui = """    val combatLog: List<CombatLogEntry> = emptyList(),
    val loadError: String? = null"""
    new_ui = """    val combatLog: List<CombatLogEntry> = emptyList(),
    val coopScaling: Boolean = false,
    val loadError: String? = null"""
    replace_once(BESTIARY_MODELS, old_ui, new_ui, "BestiaryModels.kt (coopScaling en CombatUiState)", skip_if="val coopScaling: Boolean")

    # 2. Tabla de Daño Infligido (p. 70) y Movimientos Defensivos D10 (p. 67) en CombatDice
    old_dice_end = """        return 1 to "1"
    }
}"""
    new_dice_end = """        return 1 to "1"
    }

    fun damageTableValue(dieRoll: Int): Int = when {
        dieRoll <= 1 -> 0
        dieRoll <= 4 -> 1
        dieRoll <= 7 -> 2
        dieRoll <= 9 -> 3
        else -> 4
    }

    fun rollDamageTable(expr: String, isCritical: Boolean = false): Pair<Int, String> {
        val clean = expr.trim().ifBlank { "1D6" }
        val m = diceRegex.matchEntire(clean)
        val baseCount = m?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val sides = m?.groupValues?.get(2)?.toIntOrNull()?.coerceAtLeast(2) ?: 6
        val sign = m?.groupValues?.get(3).orEmpty()
        val baseMod = m?.groupValues?.get(4)?.toIntOrNull() ?: 0
        val signedBaseMod = if (sign == "-") -baseMod else baseMod

        val count = if (isCritical) baseCount * 2 else baseCount
        val totalMod = if (isCritical) signedBaseMod * 2 else signedBaseMod

        val rolls = MutableList(count) { Random.nextInt(1, sides + 1) }
        val rawStr = rolls.joinToString(", ")
        if (totalMod != 0 && rolls.isNotEmpty()) {
            val minIdx = rolls.indices.minByOrNull { rolls[it] } ?: 0
            rolls[minIdx] = (rolls[minIdx] + totalMod).coerceAtLeast(1)
        }
        val woundsPerDie = rolls.map { damageTableValue(it) }
        val totalWounds = woundsPerDie.sum()
        val critLabel = if (isCritical) " CRÍT" else ""
        val modLabel = when {
            totalMod > 0 -> " (+$totalMod al menor)"
            totalMod < 0 -> " ($totalMod al menor)"
            else -> ""
        }
        return totalWounds to "${count}D$sides$critLabel → [$rawStr]$modLabel ⇒ $totalWounds daño"
    }

    val defensiveMoves: List<Pair<Int, String>> = listOf(
        1 to "Tu próximo ataque recibe +10 adicional.",
        2 to "Reduces la Armadura del rival en 1 en una zona al azar hasta el fin del combate.",
        3 to "Tu oponente sufre Sangrado (1) (Bleeding 1).",
        4 to "Te recuperas de Derribado, Paralizado, Aturdido o similar; si no, +10 a tu próximo ataque.",
        5 to "Tu oponente sufre inmediatamente 1D4 de daño que ignora armadura.",
        6 to "Tu próximo ataque inflige +1D10 de daño.",
        7 to "Ganas Ventaja en tu próximo ataque.",
        8 to "El próximo chequeo defensivo de tu oponente recibe -20.",
        9 to "Recuperas 2 de Aguante (o 2 de Salud si es un enemigo).",
        10 to "Tu próximo ataque ignora el -30 al apuntar a una zona (los enemigos apuntan a Punto Débil)."
    )

    fun rollDefensiveMove(): Pair<Int, String> {
        val roll = Random.nextInt(1, 11)
        val effect = defensiveMoves.firstOrNull { it.first == roll }?.second.orEmpty()
        return roll to effect
    }
}"""
    replace_once(
        BESTIARY_MODELS,
        old_dice_end,
        new_dice_end,
        "BestiaryModels.kt (Tabla de Daño Infligido y Movimientos Defensivos D10)",
        skip_if="fun rollDamageTable(",
    )


def patch_viewmodel() -> None:
    old_step = """    fun stepDownDomainDie() = updateAndSave {
        val next = it.domainDie.stepDown() ?: UsageDie.D10
        it.copy(domainDie = next)
    }"""
    new_step = """    fun stepDownDomainDie() = updateAndSave {
        val next = it.domainDie.stepDown()
        if (next != null) {
            it.copy(domainDie = next, domainEventAlert = null)
        } else if (!it.lairFound) {
            it.copy(
                domainDie = UsageDie.D8,
                lairFound = true,
                domainEventAlert = "¡Guarida del Overseer encontrada! El dado cambia ahora a Dado de Salida (D8) en cada sala o pasillo nuevo."
            )
        } else {
            it.copy(
                domainDie = UsageDie.D8,
                domainEventAlert = "¡Salida del Dominio encontrada! Puedes pasar al siguiente Dominio (+50 XP) o seguir explorando."
            )
        }
    }

    fun dismissDomainEventAlert() = updateAndSave {
        it.copy(domainEventAlert = null)
    }

    fun startNewDomain() = updateAndSave {
        it.copy(
            domainDie = UsageDie.D12,
            lairFound = false,
            domainEventAlert = null,
            tensionDie = it.defaultTensionDie,
            growingDarknessAlert = false
        )
    }"""
    replace_once(VM_FILE, old_step, new_step, "KerNethalasViewModel.kt (stepDownDomainDie D12->D8 + alertas)", skip_if="fun dismissDomainEventAlert()")

    old_clear = """    fun clearDungeonMap() = updateAndSave { current ->
        current.copy(
            dungeonMap = DungeonMapState(),
            domainDie = UsageDie.D10
        )
    }"""
    new_clear = """    fun clearDungeonMap() = updateAndSave { current ->
        current.copy(
            dungeonMap = DungeonMapState(),
            domainDie = UsageDie.D12,
            lairFound = false,
            domainEventAlert = null
        )
    }"""
    replace_once(VM_FILE, old_clear, new_clear, "KerNethalasViewModel.kt (clearDungeonMap reinicia a D12)", skip_if="domainDie = UsageDie.D12,\n            lairFound = false")

    old_coop = """    fun applyCoopSharedDomain(
        dungeonMap: DungeonMapState,
        tensionDie: UsageDie,
        defaultTensionDie: UsageDie,
        domainDie: UsageDie,
        thickDarknessActive: Boolean,
        growingDarknessAlert: Boolean
    ) = updateAndSave { current ->
        current.copy(
            dungeonMap = dungeonMap,
            tensionDie = tensionDie,
            defaultTensionDie = defaultTensionDie,
            domainDie = domainDie,
            thickDarknessActive = thickDarknessActive,
            growingDarknessAlert = growingDarknessAlert
        )
    }"""
    new_coop = """    fun applyCoopSharedDomain(
        dungeonMap: DungeonMapState,
        tensionDie: UsageDie,
        defaultTensionDie: UsageDie,
        domainDie: UsageDie,
        thickDarknessActive: Boolean,
        growingDarknessAlert: Boolean,
        lairFound: Boolean = false
    ) = updateAndSave { current ->
        current.copy(
            dungeonMap = dungeonMap,
            tensionDie = tensionDie,
            defaultTensionDie = defaultTensionDie,
            domainDie = domainDie,
            lairFound = lairFound,
            thickDarknessActive = thickDarknessActive,
            growingDarknessAlert = growingDarknessAlert
        )
    }"""
    replace_once(VM_FILE, old_coop, new_coop, "KerNethalasViewModel.kt (lairFound en applyCoopSharedDomain)", skip_if="lairFound: Boolean = false")


def patch_coop_sync() -> None:
    old = """    val domainDie: UsageDie = UsageDie.D10,
    val thickDarknessActive: Boolean = false,"""
    new = """    val domainDie: UsageDie = UsageDie.D12,
    val lairFound: Boolean = false,
    val thickDarknessActive: Boolean = false,"""
    replace_once(COOP_SYNC, old, new, "CoopSyncManager.kt (domainDie D12 y lairFound)", skip_if="val lairFound: Boolean")


def patch_main_screen() -> None:
    text = MAIN_SCREEN.read_text(encoding="utf-8")
    if "lairFound = remote.lairFound" in text:
        print("SKIP: MainScreen.kt ya sincroniza lairFound.")
        return

    text = text.replace(
        "            domainDie = remote.domainDie,\n            thickDarknessActive = remote.thickDarknessActive,",
        "            domainDie = remote.domainDie,\n            lairFound = remote.lairFound,\n            thickDarknessActive = remote.thickDarknessActive,",
        1,
    )
    text = text.replace(
        "                domainDie = state.domainDie,\n                thickDarknessActive = state.thickDarknessActive,",
        "                domainDie = state.domainDie,\n                lairFound = state.lairFound,\n                thickDarknessActive = state.thickDarknessActive,",
    )
    text = text.replace(
        "                                            domainDie = state.domainDie,\n                                            thickDarknessActive = state.thickDarknessActive,",
        "                                            domainDie = state.domainDie,\n                                            lairFound = state.lairFound,\n                                            thickDarknessActive = state.thickDarknessActive,",
    )
    text = text.replace(
        "                    domainDie = state.domainDie,\n                    thickDarknessActive = state.thickDarknessActive,",
        "                    domainDie = state.domainDie,\n                    lairFound = state.lairFound,\n                    thickDarknessActive = state.thickDarknessActive,",
    )
    MAIN_SCREEN.write_text(text, encoding="utf-8")
    print("OK: MainScreen.kt (lairFound sincronizado en Co-op).")


def patch_combat_vm_and_pane() -> None:
    # CombatViewModel.kt: setCoopScaling + escalado x2 en setHeroLevel y addCreature
    old_level = """    fun setHeroLevel(level: Int) {
        val clamped = level.coerceIn(1, 20)
        updateAndPersist { state ->
            if (state.heroLevel == clamped) return@updateAndPersist state
            val updatedEnemies = state.activeEnemies.map { enemy ->
                val newMax = enemy.creature.scaledBaseHp(clamped)"""
    new_level = """    fun setCoopScaling(enabled: Boolean) {
        _uiState.update { it.copy(coopScaling = enabled) }
    }

    fun setHeroLevel(level: Int) {
        val clamped = level.coerceIn(1, 20)
        updateAndPersist { state ->
            if (state.heroLevel == clamped) return@updateAndPersist state
            val hpMult = if (state.coopScaling) 2 else 1
            val updatedEnemies = state.activeEnemies.map { enemy ->
                val newMax = enemy.creature.scaledBaseHp(clamped) * hpMult"""
    replace_once(COMBAT_VM, old_level, new_level, "CombatViewModel.kt (setCoopScaling y HP x2 en setHeroLevel)", skip_if="fun setCoopScaling(")

    old_add = """    fun addCreature(creature: CreatureData, count: Int = 1, rollNote: String? = null) {
        val safeCount = count.coerceIn(1, 12)
        updateAndPersist { state ->
            val existingSame = state.activeEnemies.count { it.creature.id == creature.id }
            val hp = creature.scaledBaseHp(state.heroLevel)
            val newOnes = (1..safeCount).map { idx ->
                val num = existingSame + idx
                val label = if (safeCount == 1 && existingSame == 0) {
                    creature.name
                } else {
                    "${creature.name} #$num"
                }
                ActiveEnemy(
                    creature = creature,
                    label = label,
                    maxHp = hp,
                    currentHp = hp
                )
            }
            val msg = if (rollNote != null) {
                "Entran ${creature.name} ($rollNote) con $hp HP c/u."
            } else {
                "Entra ${if (safeCount > 1) "${safeCount}x " else ""}${creature.name} ($hp HP)."
            }
            state.copy(
                activeEnemies = state.activeEnemies + newOnes,
                combatLog = prependLog(state, msg)
            )
        }
    }"""
    new_add = """    fun addCreature(creature: CreatureData, count: Int = 1, rollNote: String? = null) {
        updateAndPersist { state ->
            val coop = state.coopScaling
            val finalCount = if (coop && !creature.isOverseer) count * 2 else count
            val safeCount = finalCount.coerceIn(1, 20)
            val existingSame = state.activeEnemies.count { it.creature.id == creature.id }
            val hp = creature.scaledBaseHp(state.heroLevel) * (if (coop) 2 else 1)
            val newOnes = (1..safeCount).map { idx ->
                val num = existingSame + idx
                val label = if (safeCount == 1 && existingSame == 0) {
                    creature.name
                } else {
                    "${creature.name} #$num"
                }
                ActiveEnemy(
                    creature = creature,
                    label = label,
                    maxHp = hp,
                    currentHp = hp
                )
            }
            val coopTag = if (coop) " [Co-op x2]" else ""
            val msg = if (rollNote != null) {
                "Entran ${safeCount}x ${creature.name} ($rollNote)$coopTag con $hp HP c/u."
            } else {
                "Entra ${if (safeCount > 1) "${safeCount}x " else ""}${creature.name}$coopTag ($hp HP)."
            }
            state.copy(
                activeEnemies = state.activeEnemies + newOnes,
                combatLog = prependLog(state, msg)
            )
        }
    }"""
    replace_once(COMBAT_VM, old_add, new_add, "CombatViewModel.kt (escalado Co-op x2 en addCreature)", skip_if="[Co-op x2]")

    # CombatPane.kt: pasar coopScaling al BestiaryPickerSheet
    old_call = """            BestiaryPickerSheet(
                creatures = state.filteredCatalog,
                searchQuery = state.searchQuery,
                selectedFilter = state.selectedFilter,
                heroLevel = state.heroLevel,
                onQueryChange = combatViewModel::updateSearchQuery,
                onFilterChange = combatViewModel::updateTypeFilter,"""
    new_call = """            BestiaryPickerSheet(
                creatures = state.filteredCatalog,
                searchQuery = state.searchQuery,
                selectedFilter = state.selectedFilter,
                heroLevel = state.heroLevel,
                coopScaling = state.coopScaling,
                onToggleCoopScaling = combatViewModel::setCoopScaling,
                onQueryChange = combatViewModel::updateSearchQuery,
                onFilterChange = combatViewModel::updateTypeFilter,"""
    replace_once(COMBAT_PANE, old_call, new_call, "CombatPane.kt (llamar BestiaryPickerSheet con coopScaling)", skip_if="coopScaling = state.coopScaling,")

    old_sig = """private fun BestiaryPickerSheet(
    creatures: List<CreatureData>,
    searchQuery: String,
    selectedFilter: String,
    heroLevel: Int,
    onQueryChange: (String) -> Unit,"""
    new_sig = """private fun BestiaryPickerSheet(
    creatures: List<CreatureData>,
    searchQuery: String,
    selectedFilter: String,
    heroLevel: Int,
    coopScaling: Boolean,
    onToggleCoopScaling: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,"""
    replace_once(COMBAT_PANE, old_sig, new_sig, "CombatPane.kt (firma BestiaryPickerSheet)", skip_if="coopScaling: Boolean,")

    old_title = """        Text(
            text = "Bestiario (${creatures.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )"""
    new_title = """        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bestiario (${creatures.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            FilterChip(
                selected = coopScaling,
                onClick = { onToggleCoopScaling(!coopScaling) },
                label = { Text(if (coopScaling) "Co-op x2 ✓" else "Co-op x2", style = MaterialTheme.typography.labelSmall) }
            )
        }
        if (coopScaling) {
            Text(
                text = "Regla Co-op (p. 81): duplica HP y cantidad de enemigos normales (los Overseers solo duplican HP) y ganan +1 activación por jugador.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }"""
    replace_once(COMBAT_PANE, old_title, new_title, "CombatPane.kt (chip Co-op x2 en Bestiario)", skip_if="Regla Co-op (p. 81)")


def patch_story_tools_and_guide() -> None:
    # 1. HUD etiqueta Guarida vs Salida
    replace_once(
        STORY_TOOLS,
        'text = "Guarida: ${state.domainDie.label}",',
        'text = "${if (state.lairFound) "Salida" else "Guarida"}: ${state.domainDie.label}",',
        "StoryGuidedTools.kt (HUD dinámico Guarida/Salida)",
        skip_if='if (state.lairFound) "Salida" else "Guarida"',
    )

    # 2. GuidedCombatAttackHelper con +10 atacante, Velocidad, Crítico y Tabla de Daño Infligido (p. 70)
    old_atk = """@Composable
fun GuidedCombatAttackHelper(
    state: CharacterState,
    round: Int
) {
    val weapon = state.gear.mainHand
    val weaponSkill = weapon?.let { w ->
        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
    } ?: 35
    val damageExpr = weapon?.damageDie?.takeIf { it.isNotBlank() } ?: "1D6"
    var lastDamageText by remember(round) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GuidedSkillCheckBox(
            title = "Tirada de Ataque (${weapon?.name ?: "Arma base"})",
            targetPercent = weaponSkill,
            resetKey = round
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val (_, detail) = CombatDice.rollNumberExpression(damageExpr)
                    lastDamageText = "Daño ($damageExpr ${weapon?.damageType.orEmpty()}): $detail"
                }
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tirar daño ($damageExpr)")
            }
            if (lastDamageText.isNotBlank()) {
                Text(
                    text = lastDamageText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}"""

    new_atk = """@Composable
fun GuidedCombatAttackHelper(
    state: CharacterState,
    round: Int
) {
    val weapon = state.gear.mainHand
    val baseSkill = weapon?.let { w ->
        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
    } ?: 35
    val speed = weapon?.speed ?: 0
    val attackTarget = (baseSkill + 10 + speed).coerceIn(1, 95)
    val speedNote = when {
        speed > 0 -> "+10 ataque, +$speed Vel"
        speed < 0 -> "+10 ataque, $speed Vel"
        else -> "+10 ataque"
    }
    val damageExpr = weapon?.damageDie?.takeIf { it.isNotBlank() } ?: "1D6"
    val dmgType = weapon?.damageType.orEmpty()
    val typeBonusHint = when {
        dmgType.equals("Bludgeoning", ignoreCase = true) -> "Contundente: ignora 1 Armadura."
        dmgType.equals("Piercing", ignoreCase = true) -> "Perforante: +1 daño si actúas antes que tu objetivo."
        dmgType.equals("Slashing", ignoreCase = true) -> "Cortante: +1 daño en zonas sin armadura."
        else -> ""
    }
    var isCritical by remember(round) { mutableStateOf(false) }
    var lastDamageText by remember(round) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GuidedSkillCheckBox(
            title = "Tirada de Ataque (${weapon?.name ?: "Arma base"})",
            targetPercent = attackTarget,
            modifierNote = speedNote,
            resetKey = round
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = isCritical,
                onClick = { isCritical = !isCritical },
                label = { Text(if (isCritical) "Crítico x2 ✓" else "Crítico x2", style = MaterialTheme.typography.labelSmall) }
            )
            FilledTonalButton(
                onClick = {
                    val (_, detail) = CombatDice.rollDamageTable(damageExpr, isCritical = isCritical)
                    lastDamageText = detail
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Daño ($damageExpr)", maxLines = 1)
            }
        }
        if (lastDamageText.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CryptVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$lastDamageText ${if (dmgType.isNotBlank()) "($dmgType)" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberToughness
                    )
                    Text(
                        text = "Tabla p. 70 (1=0 · 2–4=1 · 5–7=2 · 8–9=3 · 10+=4). ${typeBonusHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}"""
    replace_once(STORY_TOOLS, old_atk, new_atk, "StoryGuidedTools.kt (Ataque +10/Vel + Tabla de Daño Infligido)", skip_if="CombatDice.rollDamageTable(")

    # 3. GuidedCombatDefenseHelper con Movimientos Defensivos D10 (p. 67)
    old_def = """        if (mode == "DODGE") {
            GuidedSkillCheckBox(
                title = "Reacción: Esquivar (Dodge)",
                targetPercent = dodgeVal,
                resetKey = round
            )
        } else {
            val shieldNote = state.gear.offHandShieldName?.let { "+$parryBonus% por $it" }.orEmpty()
            GuidedSkillCheckBox(
                title = "Reacción: Parar (Parry)",
                targetPercent = parryTarget,
                modifierNote = shieldNote,
                resetKey = round
            )
        }
    }
}"""
    new_def = """        if (mode == "DODGE") {
            GuidedSkillCheckBox(
                title = "Reacción: Esquivar (Dodge)",
                targetPercent = dodgeVal,
                resetKey = round
            )
        } else {
            val shieldNote = state.gear.offHandShieldName?.let { "+$parryBonus% por $it" }.orEmpty()
            GuidedSkillCheckBox(
                title = "Reacción: Parar (Parry)",
                targetPercent = parryTarget,
                modifierNote = shieldNote,
                resetKey = round
            )
        }
        var defMoveText by remember(round) { mutableStateOf("") }
        OutlinedButton(
            onClick = {
                val (r, txt) = CombatDice.rollDefensiveMove()
                defMoveText = "D10 = $r → $txt"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("¡Gané defensa! → Movimiento Defensivo (D10)")
        }
        if (defMoveText.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CryptVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = defMoveText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanSanity,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}"""
    replace_once(STORY_TOOLS, old_def, new_def, "StoryGuidedTools.kt (Movimientos Defensivos D10)", skip_if="CombatDice.rollDefensiveMove()")

    # 4. StoryGuideScreen.kt: Dado de Guarida (D12, solo salas) -> cambia a Dado de Salida (D8, salas y pasillos) + alerta
    old_domain_block = """                            if (!isCorridor) {
                                HorizontalDivider()
                                GuidedUsageDieCard(
                                    title = "Dado de Guarida / Salida",
                                    die = state.domainDie,
                                    description = "Se tira cada vez que descubres una nueva sala (empieza en D10). Con 1–2 baja de nivel hasta revelar la Guarida del Jefe / Salida.",
                                    onStepDown = { vm.stepDownDomainDie() }
                                )
                            }"""
    new_domain_block = """                            if (!isCorridor || state.lairFound) {
                                HorizontalDivider()
                                state.domainEventAlert?.let { alertMsg ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = AmberToughness.copy(alpha = 0.22f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = alertMsg,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberToughness
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (state.lairFound) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            vm.addXp(50)
                                                            vm.startNewDomain()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("Nuevo Dominio (+50 XP)", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                TextButton(onClick = { vm.dismissDomainEventAlert() }) {
                                                    Text("Entendido", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                                GuidedUsageDieCard(
                                    title = if (state.lairFound) "Dado de Salida del Dominio" else "Dado de Guarida (Overseer)",
                                    die = state.domainDie,
                                    description = if (state.lairFound) {
                                        "Ya hallaste la Guarida. Tira este dado (empieza en D8) en cada sala o pasillo nuevo; al agotarse encuentras la Salida del Dominio."
                                    } else {
                                        "Se tira en cada sala nueva (empieza en D12). Al agotarse en D4 hallas la Guarida del Overseer y cambia al Dado de Salida (D8)."
                                    },
                                    onStepDown = { vm.stepDownDomainDie() }
                                )
                            }"""
    replace_once(
        STORY_GUIDE,
        old_domain_block,
        new_domain_block,
        "StoryGuideScreen.kt (Dado de Guarida D12 -> Salida D8 + alerta)",
        skip_if="state.domainEventAlert?.let",
    )


if __name__ == "__main__":
    patch_version()
    patch_character_models()
    patch_bestiary_models()
    patch_viewmodel()
    patch_coop_sync()
    patch_main_screen()
    patch_combat_vm_and_pane()
    patch_story_tools_and_guide()
    print("Bloque B (v1.18.12) aplicado correctamente.")