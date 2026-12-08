package com.sirmamay.kernethalas.model

import kotlinx.serialization.Serializable

@Serializable
data class MasteryAbility(
    val rank: Int = 1,
    val name: String = "",
    val aetherCost: Int = 0,
    val sustained: Boolean = false,
    val description: String = ""
)

@Serializable
data class MasteryEntry(
    val id: String = "",
    val name: String = "",
    val summary: String = "",
    val pageRef: String = "",
    val abilities: List<MasteryAbility> = emptyList()
)

@Serializable
data class MasteriesCatalog(
    val masteries: List<MasteryEntry> = emptyList()
)

@Serializable
data class CharacterMasteryState(
    val masteryId: String = "",
    val masteryName: String = "",
    val unlockedRanks: List<Int> = listOf(1),
    val activeSustainedRanks: List<Int> = emptyList()
)