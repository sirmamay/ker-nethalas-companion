$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$screen = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\ui\theme\GuidedCombatScreen.kt"
$utf8 = New-Object System.Text.UTF8Encoding($false)

$raw = [IO.File]::ReadAllText($screen, $utf8)

$neededImports = @(
    "import android.graphics.BitmapFactory",
    "import androidx.compose.foundation.BorderStroke",
    "import androidx.compose.foundation.Image",
    "import androidx.compose.foundation.lazy.items",
    "import androidx.compose.ui.graphics.ImageBitmap",
    "import androidx.compose.ui.graphics.asImageBitmap",
    "import androidx.compose.ui.layout.ContentScale",
    "import androidx.compose.ui.platform.LocalContext"
)

$missing = $neededImports | Where-Object { $raw -notmatch [regex]::Escape($_) }
if ($missing.Count -gt 0) {
    $anchor = "import androidx.compose.foundation.layout.ExperimentalLayoutApi"
    if ($raw.Contains($anchor)) {
        $raw = $raw.Replace($anchor, $anchor + "`r`n" + ($missing -join "`r`n"))
    } else {
        $raw = $raw -replace '(package [^\r\n]+(\r?\n))', "`$1`r`n" + ($missing -join "`r`n") + "`r`n"
    }
    [IO.File]::WriteAllText($screen, $raw, $utf8)
}

Push-Location $root
$build = & .\gradlew :app:compileDebugKotlin --console=plain 2>&1
Pop-Location
$errs = $build | Where-Object { $_ -match 'e:\s+file:|FAILURE:' } | Select-Object -First 20

@(
    "=== TILE PICKER IMPORTS ===",
    "Added: $($missing.Count)",
    "Errors: $($errs.Count)",
    ($errs -join "`n")
) -join "`n" | Set-Clipboard

Write-Host "Listo. Agregados: $($missing.Count) | Errores: $($errs.Count)"
