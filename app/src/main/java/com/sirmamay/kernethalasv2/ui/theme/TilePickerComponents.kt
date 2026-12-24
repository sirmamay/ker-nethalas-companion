package com.sirmamay.kernethalasv2.ui
import com.sirmamay.kernethalasv2.engine.normalizeTileAssetPath
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalasv2.model.TileEntry
import com.sirmamay.kernethalasv2.model.TileIndexFile
import kotlinx.serialization.json.Json

private object TileBitmapCache {
    fun normalizePath(assetPath: String): String = normalizeTileAssetPath(assetPath)

    private const val MAX_CACHE_KB = 16 * 1024
    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val kb = (value.width.toLong() * value.height.toLong() * 4L) / 1024L
            return kb.toInt().coerceAtLeast(1)
        }
    }

    fun peek(assetPath: String, sampleSize: Int): ImageBitmap? =
        cache.get("$sampleSize:${normalizePath(assetPath)}")

    fun getOrLoad(context: Context, assetPath: String, sampleSize: Int): ImageBitmap? {
        val normalized = normalizePath(assetPath)
        val key = "$sampleSize:$normalized"
        cache.get(key)?.let { return it }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.assets.open(normalized).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        }.getOrNull()?.also { bitmap ->
            cache.put(key, bitmap)
        }
    }
}

fun loadTilesFromAssets(context: Context): List<TileEntry> {
    val parser = Json { ignoreUnknownKeys = true }
    val fromIndex = runCatching {
        val raw = context.assets.open("map_tiles/tiles_index.json").bufferedReader().use { it.readText() }
        parser.decodeFromString<TileIndexFile>(raw).tiles
    }.getOrElse { emptyList() }

    if (fromIndex.isNotEmpty()) return fromIndex

    return context.assets.list("map_tiles")
        .orEmpty()
        .filter { it.endsWith(".png", ignoreCase = true) }
        .sorted()
        .mapIndexed { idx, name ->
            TileEntry(roll = idx + 1, file = "map_tiles/$name", category = "tile")
        }
}

@Composable
fun rememberCachedTileBitmap(assetPath: String, sampleSize: Int = 2): ImageBitmap? {
    val context = LocalContext.current
    val normalized = remember(assetPath) { TileBitmapCache.normalizePath(assetPath) }
    val key = "$sampleSize:$normalized"
    val cached = remember(key) { TileBitmapCache.peek(normalized, sampleSize) }
    val state = produceState(initialValue = cached, key1 = key) {
        value = TileBitmapCache.peek(normalized, sampleSize) ?: withContext(Dispatchers.IO) {
            TileBitmapCache.getOrLoad(context, normalized, sampleSize)
        }
    }
    return state.value
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TilePickerDialog(
    tiles: List<TileEntry>,
    currentName: String,
    onSelect: (TileEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("all") }
    var previewTile by remember { mutableStateOf<TileEntry?>(null) }

    val categories = remember(tiles) {
        listOf("all") + tiles.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val filtered = remember(tiles, query, categoryFilter) {
        tiles.filter { t ->
            val catOk = categoryFilter == "all" || t.category.equals(categoryFilter, ignoreCase = true)
            val q = query.trim()
            val qOk = q.isEmpty() ||
                t.roll.toString().contains(q) ||
                t.id.contains(q, ignoreCase = true) ||
                t.category.contains(q, ignoreCase = true) ||
                t.file.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir loseta (${filtered.size}/${tiles.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar roll, categor\u00EDa o archivo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(6).forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(if (cat == "all") "Todas" else cat) }
                        )
                    }
                }
                previewTile?.let { p ->
                    val big = rememberCachedTileBitmap(p.file, sampleSize = 1)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(p.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            big?.let {
                                Image(
                                    bitmap = it,
                                    contentDescription = p.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(160.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSelect(p) }) { Text("Usar esta") }
                                TextButton(onClick = { previewTile = null }) { Text("Cerrar vista") }
                            }
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered.chunked(3)) { rowTiles ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowTiles.forEach { tile ->
                                val thumb = rememberCachedTileBitmap(tile.file, sampleSize = 4)
                                val selected = currentName.contains("#${tile.roll}") || currentName.equals(tile.label, true)
                                Card(
                                    onClick = { previewTile = tile },
                                    modifier = Modifier.weight(1f),
                                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                                ) {
                                    Column(modifier = Modifier.padding(4.dp)) {
                                        thumb?.let {
                                            Image(
                                                bitmap = it,
                                                contentDescription = tile.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(64.dp)
                                            )
                                        }
                                        Text(
                                            "#${tile.roll} ${tile.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowTiles.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}