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
    HEAD("Head"),
    TORSO("Torso"),
    ARMS("Arms"),
    LEGS("Legs")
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
        get() = notes.contains("Two-Handed", ignoreCase = true)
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
        WeaponTemplate("Bardiche", 15, "Slashing", "Shafted Weapons", 0, "Two-Handed"),
        WeaponTemplate("Bastard Sword", 30, "Slashing", "Bladed Weapons", 5, "Versatile, Parrying"),
        WeaponTemplate("Billhook", 10, "Slashing", "Shafted Weapons", 0, "Two-Handed"),
        WeaponTemplate("Claw", 20, "Slashing", "Unarmed & Fist Weapons", 10, "Parrying, Quick"),
        WeaponTemplate("Club", 5, "Bludgeoning", "Bludgeoning Weapons", 5, "Simple"),
        WeaponTemplate("Dagger", 5, "Piercing", "Bladed Weapons", 10, "Quick"),
        WeaponTemplate("Flail", 30, "Bludgeoning", "Bludgeoning Weapons", 5, "–"),
        WeaponTemplate("Glaive", 15, "Slashing", "Shafted Weapons", 0, "Two-Handed"),
        WeaponTemplate("Great Axe", 50, "Slashing", "Bladed Weapons", -10, "Two-Handed"),
        WeaponTemplate("Greatclub", 20, "Bludgeoning", "Bludgeoning Weapons", -10, "Two-Handed, Powerful"),
        WeaponTemplate("Great Sword", 80, "Slashing", "Bladed Weapons", -5, "Two-Handed, Powerful"),
        WeaponTemplate("Halberd", 15, "Slashing", "Shafted Weapons", 0, "Two-Handed"),
        WeaponTemplate("Hatchet", 5, "Slashing", "Bladed Weapons", 5, "Simple"),
        WeaponTemplate("Harpoon", 10, "Piercing", "Shafted Weapons", 5, "–"),
        WeaponTemplate("Improvised Weapon", 1, "Bludgeoning", "Shafted Weapons", -10, "Two-Handed"),
        WeaponTemplate("Knuckles", 5, "Bludgeoning", "Unarmed & Fist Weapons", 10, "Simple, Quick"),
        WeaponTemplate("Light Hammer", 5, "Bludgeoning", "Bludgeoning Weapons", 5, "Quick"),
        WeaponTemplate("Longsword", 20, "Slashing", "Bladed Weapons", 0, "Parrying, Versatile"),
        WeaponTemplate("Maul", 20, "Bludgeoning", "Bludgeoning Weapons", 0, "–"),
        WeaponTemplate("Mace", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "–"),
        WeaponTemplate("Morningstar", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "Powerful"),
        WeaponTemplate("Pike", 10, "Piercing", "Shafted Weapons", 0, "Two-Handed"),
        WeaponTemplate("Pilum", 10, "Piercing", "Shafted Weapons", 0, "Defensive"),
        WeaponTemplate("Quarterstaff", 5, "Bludgeoning", "Shafted Weapons", 5, "Two-Handed"),
        WeaponTemplate("Rapier", 30, "Piercing", "Bladed Weapons", 10, "Quick"),
        WeaponTemplate("Saber", 20, "Slashing", "Bladed Weapons", 5, "Parrying"),
        WeaponTemplate("Scimitar", 15, "Slashing", "Bladed Weapons", 5, "Parrying"),
        WeaponTemplate("Shiv", 5, "Piercing", "Bladed Weapons", 10, "Simple, Quick"),
        WeaponTemplate("Shortsword", 15, "Slashing", "Bladed Weapons", 5, "Defensive"),
        WeaponTemplate("Spear", 10, "Piercing", "Shafted Weapons", 5, "Defensive, Versatile"),
        WeaponTemplate("Warhammer", 25, "Bludgeoning", "Bludgeoning Weapons", -10, "Two-Handed, Powerful"),
        WeaponTemplate("War Pick", 15, "Bludgeoning", "Bludgeoning Weapons", 0, "Powerful")
    )

    val shields: List<ShieldTemplate> = listOf(
        ShieldTemplate("Target Shield", 20, 5, "D6", 6),
        ShieldTemplate("Normal Shield", 40, 10, "D8", 8),
        ShieldTemplate("Full Shield", 60, 15, "D8", 8),
        ShieldTemplate("Wall Shield", 100, 20, "D8", 8)
    )

    val helmets: List<ArmorTemplate> = listOf(
        ArmorTemplate("Light Helmet", 20, 1, "D6", 6, perceptionPenalty = 5, zones = listOf(ArmorZone.HEAD)),
        ArmorTemplate("Medium Helmet", 40, 2, "D8", 8, perceptionPenalty = 10, zones = listOf(ArmorZone.HEAD)),
        ArmorTemplate("Heavy Helmet", 60, 3, "D10", 10, perceptionPenalty = 15, zones = listOf(ArmorZone.HEAD))
    )

    val fullSuits: List<ArmorTemplate> = listOf(
        ArmorTemplate("Heavy Cloth Suit", 80, 1, "D6", 6, maneuverabilityPenalty = 10, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Soft Leather Suit", 120, 1, "D8", 8, maneuverabilityPenalty = 15, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Hide Scale Suit", 150, 2, "D8", 8, maneuverabilityPenalty = 15, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Laminar Suit", 200, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Rigid Leather Suit", 250, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Metal Scale Suit", 300, 2, "D10", 10, maneuverabilityPenalty = 25, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Mail Suit", 300, 2, "D8", 8, maneuverabilityPenalty = 20, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Brigandine Suit", 350, 3, "D10", 10, maneuverabilityPenalty = 25, zones = ArmorZone.entries, isFullSuit = true),
        ArmorTemplate("Plate Suit", 400, 3, "D12", 12, maneuverabilityPenalty = 30, zones = ArmorZone.entries, isFullSuit = true)
    )

    val torsoArmors: List<ArmorTemplate> = listOf(
        ArmorTemplate("Heavy Cloth Torso", 40, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Soft Leather Torso", 60, 1, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Hide Scale Torso", 75, 2, "D8", 8, maneuverabilityPenalty = 10, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Laminar Torso", 100, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Rigid Leather Torso", 125, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Metal Scale Torso", 150, 2, "D10", 10, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Mail Torso", 150, 2, "D8", 8, maneuverabilityPenalty = 15, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Brigandine Torso", 175, 3, "D10", 10, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO)),
        ArmorTemplate("Plate Torso", 200, 3, "D12", 12, maneuverabilityPenalty = 20, zones = listOf(ArmorZone.TORSO))
    )

    val vambraces: List<ArmorTemplate> = listOf(
        ArmorTemplate("Light Vambraces", 20, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS)),
        ArmorTemplate("Medium Vambraces", 40, 2, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS)),
        ArmorTemplate("Heavy Vambraces", 60, 3, "D10", 10, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.ARMS))
    )

    val greaves: List<ArmorTemplate> = listOf(
        ArmorTemplate("Light Greaves", 20, 1, "D6", 6, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS)),
        ArmorTemplate("Medium Greaves", 40, 2, "D8", 8, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS)),
        ArmorTemplate("Heavy Greaves", 60, 3, "D10", 10, maneuverabilityPenalty = 5, zones = listOf(ArmorZone.LEGS))
    )
}