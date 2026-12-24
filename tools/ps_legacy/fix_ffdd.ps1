$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

Copy-Item $screen "$screen.ffdd.bak" -Force
$raw = [System.IO.File]::ReadAllText($screen, $utf8NoBom)

$raw = $raw.Replace('Ajuste r' + [char]0xFFFD + 'pido de ${player.name}', 'Ajuste rápido de ${player.name}')
$raw = $raw.Replace('Percepci' + [char]0xFFFD + 'n base', 'Percepción base')
$raw = $raw.Replace('Slots de da' + [char]0xFFFD + 'o', 'Slots de daño')
$raw = $raw.Replace('Estados r' + [char]0xFFFD + 'pidos', 'Estados rápidos')

[System.IO.File]::WriteAllText($screen, $raw, $utf8NoBom)

$lines = [System.IO.File]::ReadAllLines($screen, $utf8NoBom)
$remaining = @()
for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -match '(\uFFFD|Ã|Â|â€|ðŸ)') {
        $remaining += "L$($i+1): $($lines[$i].Trim())"
    }
}

@(
    "=== FFFD REPAIR ===",
    "Remaining: $($remaining.Count)",
    ($remaining -join "`n")
) -join "`n" | Set-Clipboard

Write-Host "Listo. Restantes: $($remaining.Count)"
