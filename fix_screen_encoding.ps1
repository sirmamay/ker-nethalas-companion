$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$cp1252 = [System.Text.Encoding]::GetEncoding(1252)

Copy-Item $screen "$screen.pre_clean.bak" -Force
$text = [System.IO.File]::ReadAllText($screen, $utf8NoBom)

# Intentar decodificar secuencias UTF-8 interpretadas como CP1252 (hasta 2 pasadas)
for ($pass = 0; $pass -lt 2; $pass++) {
    $pattern = '[\u00C0-\u00FF][\u0080-\u00BF]'
    $updated = [regex]::Replace($text, $pattern, {
        param($m)
        try {
            $bytes = $cp1252.GetBytes($m.Value)
            $decoded = [System.Text.Encoding]::UTF8.GetString($bytes)
            if ($decoded -notmatch '\uFFFD') { $decoded } else { $m.Value }
        } catch {
            $m.Value
        }
    })
    if ($updated -eq $text) { break }
    $text = $updated
}

# Reemplazos explícitos de restos típicos si quedaron en el archivo
$replacements = @{
    "GuÃ­a" = "Guía"
    "ExploraciÃ³n" = "Exploración"
    "Â·" = "·"
    "â€”" = "—"
    "â€“" = "–"
}
foreach ($k in $replacements.Keys) {
    $text = $text.Replace($k, $replacements[$k])
}

[System.IO.File]::WriteAllText($screen, $text, $utf8NoBom)

# Auditar remanentes
$lines = $text -split "`r?`n"
$hits = @()
for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -match '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])') {
        $hits += "L$($i+1): $($lines[$i].Trim())"
    }
}

@(
    "=== FIX SCREEN ENCODING ===",
    "Remaining hits: $($hits.Count)",
    ($hits | Select-Object -First 25) -join "`n"
) -join "`n" | Set-Clipboard

Write-Host "Listo. Remanentes: $($hits.Count)"
