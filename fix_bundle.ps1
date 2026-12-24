$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$repo = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\data\AssetRepositories.kt"
$models = Join-Path $root "app\src\main\java\com\sirmamay\kernethalasv2\model\GameModels.kt"

Copy-Item $repo "$repo.bundle.bak" -Force

$modelText = Get-Content $models -Raw
$bundleParams = @()
if ($modelText -match '(?s)data class GameDataBundle\s*\((.*?)\)') {
    $bundleParams = ($matches[1] -split ',') | ForEach-Object {
        if ($_ -match 'val\s+(\w+)\s*:') { $matches[1] }
    }
}

$repoText = Get-Content $repo -Raw
$repoText = $repoText -replace '(\bgear\s*=\s*gear\b)', 'gearSi = gear'
[System.IO.File]::WriteAllText($repo, $repoText, (New-Object System.Text.UTF8Encoding($false)))

Push-Location $root
$build = & .\gradlew :app:compileDebugKotlin --console=plain 2>&1
Pop-Location
$errs = $build | Where-Object { $_ -match 'e:\s+file:|FAILURE:|No parameter|No value passed|error:' } | Select-Object -First 25

@(
    "=== BUNDLE FIX ===",
    "Model params: $($bundleParams -join ', ')",
    "Errors: $($errs.Count)",
    ($errs -join "`n")
) -join "`n" | Set-Clipboard
Write-Host "Listo. Errores: $($errs.Count)"
