package com.sirmamay.kernethalas.model

import kotlinx.serialization.Serializable

@Serializable
data class TableEntry(
    val min: Int,
    val max: Int,
    val title: String = "",
    val effect: String,
    val quickAction: String? = null
) {
    fun matches(roll: Int): Boolean = roll in min..max

    val rangeLabel: String
        get() = if (min == max) "$min" else "$min–$max"
}

@Serializable
data class LookupTable(
    val id: String,
    val name: String,
    val dieType: String,
    val maxRoll: Int,
    val pageRef: String = "",
    val entries: List<TableEntry>
)

@Serializable
data class TraitReference(
    val name: String,
    val description: String
)

@Serializable
data class ReferenceDatabase(
    val tables: List<LookupTable> = emptyList(),
    val creatureTraits: List<TraitReference> = emptyList()
)