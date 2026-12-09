package com.sirmamay.kernethalas.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ItemWeight {
    NONE,
    LIGHT,
    NORMAL,
    HEAVY
}

@Serializable
enum class ArmorZone(val label: String) {
    HEAD("Cabeza"),
    TORSO("Torso"),
    ARMS("Brazos"),
    LEGS("Piernas")
}

@Serializable
data class EquippedArmorPiece(
    val zone: ArmorZone,
    val name: String,
    val protection: Int,
    val integrityDie: String,
    val currentIntegrity: Int,
    val maxIntegrity: Int,
    val maneuverabilityPenalty: Int = 0,
    val perceptionPenalty: Int = 0,
    val isFullSuit: Boolean = false
)

@Serializable
data class EquippedWeapon(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val damageDie: String = "D6",
    val damageType: String = "Slashing",
    val skillName: String = "Bladed Weapons",
    val speed: Int = 0,
    val traits: List<String> = emptyList(),
    val twoHanded: Boolean = false,
    val slot: String = "Main-hand"
)

@Serializable
data class InventoryItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: Int = 1,
    val weight: ItemWeight = ItemWeight.NORMAL,
    val isPotion: Boolean = false,
    val notes: String = ""
)

@Serializable
data class GearState(
    val gold: Int = 0,
    val hasBackpack: Boolean = false,
    val pouchesCount: Int = 0,
    val hasBelt: Boolean = false,
    val beltQuickslots: List<String> = emptyList(),
    val mainHand: EquippedWeapon? = null,
    val offHandShieldName: String? = null,
    val offHandShieldParry: Int = 0,
    val offHandShieldIntegrity: Int = 0,
    val armorPieces: List<EquippedArmorPiece> = emptyList(),
    val bagItems: List<InventoryItem> = emptyList()
) {
    val maxBagSlots: Int
        get() = 10 + (if (hasBackpack) 20 else 0) + (pouchesCount.coerceIn(0, 3) * 5)

    val usedBagSlots: Int
        get() {
            var slots = 0
            for (item in bagItems) {
                val qty = item.quantity.coerceAtLeast(1)
                slots += when (item.weight) {
                    ItemWeight.NONE -> 0
                    ItemWeight.LIGHT -> (qty + 9) / 10
                    ItemWeight.NORMAL -> qty
                    ItemWeight.HEAVY -> qty * 2
                }
            }
            if (gold > 0) {
                slots += (gold + 99) / 100
            }
            return slots
        }

    val totalManeuverabilityPenalty: Int
        get() = armorPieces.sumOf { it.maneuverabilityPenalty }

    val totalPerceptionPenalty: Int
        get() = armorPieces.sumOf { it.perceptionPenalty }

    val totalSpeedBonus: Int
        get() = mainHand?.speed ?: 0
}

data class WeaponTemplate(
    val name: String,
    val cost: Int,
    val damageType: String,
    val skillName: String,
    val speed: Int,
    val notes: String
) {
    val twoHanded: Boolean
        get() = notes.contains("Dos manos", ignoreCase = true) ||
                notes.contains("Two-Handed", ignoreCase = true)
}

data class ArmorTemplate(
    val name: String,
    val cost: Int,
    val protection: Int,
    val integrityDie: String,
    val maxIntegrity: Int,
    val maneuverabilityPenalty: Int = 0,
    val perceptionPenalty: Int = 0,
    val zones: List<ArmorZone>,
    val isFullSuit: Boolean = false
)

data class ShieldTemplate(
    val name: String,
    val cost: Int,
    val parryBonus: Int,
    val integrityDie: String,
    val maxIntegrity: Int
)

object GearCatalog {
    val weapons: List<WeaponTemplate> = listOf(
        WeaponTemplate("Bardiche", 15, "Slashing", "Shafted Weapons", 0, "Dos manos"),
        WeaponTemplate("Espada Bastarda", 30, "Slashing", "Bladed Weapons", 5, "Versátil, Parada"),
        WeaponTemplate("Guja de Gancho", 10, "Slashing", "Shafted Weapons", 0, "Dos manos"),
        WeaponTemplate("Garra", 20, "Slashing", "Unarmed & Fist Weapons", 10, "Parada, Rápida"),
        WeaponTemplate("Garrote", 5, "Bludgeoning", "Bludgeoning Weapons", 5, "Simple"),
        WeaponTemplate("Daga", 5, "Piercing", "Bladed Weapons", 10, "Rápida"),
        WeaponTemplate("Mangual", 30, "Bludgeoning", "Bludgeoning Weapons", 5, "–"),
        WeaponTemplate("Guja", 15, "Slashing", "Shafted Weapons", 0, "Dos manos"),
        WeaponTemplate("Gran Hacha", 50, "Slashing", "Bladed Weapons", -10, "Dos manos"),
        WeaponTemplate("Gran Garrote", 20, "Bludgeoning", "Bludgeoning Weapons", -10, "Dos manos, Poderosa"),
        WeaponTemplate("Mandoble", 80, "Slashing", "Bladed Weapons", -5, "Dos manos, Poderosa"),
        WeaponTemplate("Alabarda", 15, "Slashing", "Shafted Weapons", 0, "Dos manos"),
        WeaponTemplate("Hacha de Mano", 5, "Slashing", "Bladed Weapons", 5, "Simple"),
        WeaponTemplate("Arpón", 10, "Piercing", "Shafted Weapons", 5, "–"),
        WeaponTemplate("Arma Improvisada", 1, "Bludgeoning", "Shafted Weapons", -10, "Dos manos"),
        WeaponTemplate("Puño Americano", 5, "Bludgeoning", "Unarmed & Fist Weapons", 10, "Simple, Rápida"),
        WeaponTemplate("Martillo Ligero", 5, "Bludgeoning", "Bludgeoning Weapons", 5, "Rápida"),
        WeaponTemplate("Espada Larga", 20, "Slashing", "Bladed Weapons", 0, "Parada, Versátil"),
        WeaponTemplate("Mazo Pesado", 20, "Bludgeoning", "Bludgeoning Weapons", 0, "–"),
        WeaponTemplate("Maza", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "–"),
        WeaponTemplate("Lucero del Alba", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "Poderosa"),
        WeaponTemplate("Pica", 10, "Piercing", "Shafted Weapons", 0, "Dos manos"),
        WeaponTemplate("Pilum", 10, "Piercing", "Shafted Weapons", 0, "Defensiva"),
        WeaponTemplate("Bastón", 5, "Bludgeoning", "Shafted Weapons", 5, "Dos manos"),
        WeaponTemplate("Estoque", 30, "Piercing", "Bladed Weapons", 10, "Rápida"),
        WeaponTemplate("Sable", 20, "Slashing", "Bladed Weapons", 5, "Parada"),
        WeaponTemplate("Cimitarra", 15, "Slashing", "Bladed Weapons", 5, "Parada"),
        WeaponTemplate("Puñal Improvisado", 5, "Piercing", "Bladed Weapons", 10, "Simple, Rápida"),
        WeaponTemplate("Espada Corta", 15, "Slashing", "Bladed Weapons", 5, "Defensiva"),
        WeaponTemplate("Lanza", 10, "Piercing", "Shafted Weapons", 5, "Defensiva, Versátil"),
        WeaponTemplate("Martillo de Guerra", 25, "Bludgeoning", "Bludgeoning Weapons", -10, "Dos manos, Poderosa"),
        WeaponTemplate("Pico de Guerra", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "Poderosa")
    )

    val shields: List<ShieldTemplate> = listOf(
        ShieldTemplate("Rodela (Escudo Pequeño)", 20, 5, "D6", 6),
        ShieldTemplate("Escudo Normal", 40, 10, "D8", 8),
        ShieldTemplate("Escudo Completo", 60, 15, "D8", 8),
        ShieldTemplate("Escudo Torre", 100, 20, "D8", 8)
    )

    val helmets: List<ArmorTemplate> = listOf(
        ArmorTemplate("Yelmo Ligero", 20, 1, "D6", 6, perceptionPenalty = 5, zones = listOf(ArmorZone.HEAD)),
        ArmorTemplate("Yelmo Mediano", 40, 2, "D8", 8, perceptionPenalty = 10, zones = listOf(ArmorZone.HEAD)),
        ArmorTemplate("Yelmo Pesado", 60, 3, "D10", 10, perceptionPenalty = 15, zones = listOf(ArmorZone.HEAD))
    )

    val fullSuits: List<ArmorTemplate> = listOf(
        ArmorTemplate("Armadura Completa de Tela Gruesa", 80, 1, "D6", 6, maneuverabilityPenalty = 10, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Cuero Blando", 120, 1, "D8", 8, maneuverabilityPenalty = 15, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Escamas de Piel", 150, 2, "D8", 8, maneuverabilityPenalty = 15, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa Laminar", 200, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Cuero Rígido", 250, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Escamas de Metal", 300, 2, "D10", 10, maneuverabilityPenalty = 25, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Cota de Malla", 300, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Brigantina", 350, 3, "D10", 10, maneuverabilityPenalty = 25, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Armadura Completa de Placas", 400, 3, "D12", 12, maneuverabilityPenalty = 30, zones = ArmorZone.entries, isFullSuit = true)
    )

    val torsoArmors: List<ArmorTemplate> = listOf(
        ArmorTemplate("Peto de Tela Gruesa", 40, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Peto de Cuero Blando", 60, 1, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Peto de Escamas de Piel", 75, 2, "D8", 8, maneuverabilityPenalty = 10, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Peto Laminar", 100, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Peto de Cuero Rígido", 125, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Peto de Escamas de Metal", 150, 2, "D10", 10, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Cota de Malla (Torso)", 150, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Brigantina (Torso)", 175, 3, "D10", 10, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Coraza de Placas (Torso)", 200, 3, "D12", 12, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO))
    )

    val vambraces: List<ArmorTemplate> = listOf(
        ArmorTemplate("Brazales Ligeros", 20, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS)),
        ArmorTemplate("Brazales Medianos", 40, 2, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS)),
        ArmorTemplate("Brazales Pesados", 60, 3, "D10", 10, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS))
    )

    val greaves: List<ArmorTemplate> = listOf(
        ArmorTemplate("Grebas Ligeras", 20, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS)),
        ArmorTemplate("Grebas Medianas", 40, 2, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS)),
        ArmorTemplate("Grebas Pesadas", 60, 3, "D10", 10, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS))
    )
}