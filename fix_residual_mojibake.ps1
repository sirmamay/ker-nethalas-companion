$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$lines = [System.IO.File]::ReadAllLines($screen, $utf8NoBom)

$hits = @()
for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -match '(\uFFFD|Ã|Â|â€|ðŸ)') {
        $hits += "L$($i+1): $($lines[$i])"
    }
}

# Reemplazos literales puntuales de restos comunes en UI
$raw = [System.IO.File]::ReadAllText($screen, $utf8NoBom)
$raw = $raw -replace 'GuÃ­a', 'Guía'
$raw = $raw -replace 'ExploraciÃ³n', 'Exploración'
$raw = $raw -replace 'Â·', '·'
$raw = $raw -replace 'â€”', '—'

[System.IO.File]::WriteAllText($screen, $raw, $utf8NoBom)

$afterLines = [System.IO.File]::ReadAllLines($screen, $utf8NoBom)
$afterHits = @()
for ($i = 0; $i -lt $afterLines.Count; $i++) {
    if ($afterLines[$i] -match '(\uFFFD|Ã|Â|â€|ðŸ)') {
        $afterHits += "L$($i+1): $($afterLines[$i])"
    }
}

@(
    "=== RESIDUAL CHECK ===",
    "Before hits: $($hits.Count)",
    ($hits -join "`n"),
    "After hits: $($afterHits.Count)",
    ($afterHits -join "`n")
) -join "`n" | Set-Clipboard

Write-Host "Listo. Restantes: $($afterHits.Count)"
