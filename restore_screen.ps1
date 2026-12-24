$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

$baks = Get-ChildItem (Split-Path $screen) -Filter "GuidedCombatScreen.kt*" |
    Where-Object { $_.Name -ne "GuidedCombatScreen.kt" } |
    Sort-Object LastWriteTime -Descending

$picked = $null
foreach ($b in $baks) {
    $firstLine = (Get-Content $b.FullName -TotalCount 1)
    if ($firstLine -match '^\s*package\s+com\.sirmamay\.kernethalasv2\.ui') {
        $picked = $b
        break
    }
}

if ($picked) {
    Copy-Item $screen "$screen.broken.bak" -Force
    Copy-Item $picked.FullName $screen -Force
    # Asegurar UTF-8 sin BOM
    $txt = [System.IO.File]::ReadAllText($screen, $utf8NoBom)
    [System.IO.File]::WriteAllText($screen, $txt, $utf8NoBom)
    $msg = "Restaurado desde: $($picked.Name)"
} else {
    $msg = "NO se encontro backup con package valido. Primeras 3 lineas actuales:"
    $msg += "`n" + ((Get-Content $screen -TotalCount 3) -join "`n")
}

Push-Location $root
$build = & .\gradlew :app:compileDebugKotlin --console=plain 2>&1
Pop-Location
$errs = $build | Where-Object { $_ -match 'e:\s+file:|FAILURE:' } | Select-Object -First 20

@(
    "=== SCREEN RESTORE ===",
    $msg,
    "Errors: $($errs.Count)",
    ($errs -join "`n")
) -join "`n" | Set-Clipboard

Write-Host $msg
Write-Host "Errores: $($errs.Count)"
