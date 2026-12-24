$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$win1252 = [System.Text.Encoding]::GetEncoding(1252)

$targets = @(
    Get-ChildItem "$root\app\src\main\java" -Recurse -Filter "*.kt"
    Get-ChildItem "$root\app\src\main\assets" -Recurse -Filter "*.json"
)

$report = @("=== DEEP MOJIBAKE SCAN & REPAIR ===")

foreach ($f in $targets) {
    $bytes = [System.IO.File]::ReadAllBytes($f.FullName)
    $text = $utf8NoBom.GetString($bytes)

    # Buscar secuencias tipicas de mojibake o reemplazo U+FFFD
    $badMatches = [regex]::Matches($text, '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])')
    if ($badMatches.Count -gt 0) {
        $rel = $f.FullName.Substring($root.Length + 1)
        $lines = $text -split "`r?`n"
        $sampleLines = @()
        for ($i = 0; $i -lt $lines.Count -and $sampleLines.Count -lt 5; $i++) {
            if ($lines[$i] -match '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])') {
                $sampleLines += "  L$($i+1): $($lines[$i].Trim())"
            }
        }
        $report += "$rel  |  hits=$($badMatches.Count)"
        $report += $sampleLines

        # Intentar reparacion en 1-2 pasadas solo si no hay U+FFFD irrecuperable
        if ($text -notmatch '\uFFFD') {
            Copy-Item $f.FullName "$($f.FullName).mojibake.bak" -Force
            $cur = $text
            for ($p = 0; $p -lt 2; $p++) {
                $cand = $utf8NoBom.GetString($win1252.GetBytes($cur))
                $curHits = ([regex]::Matches($cur, '(Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])')).Count
                $candHits = ([regex]::Matches($cand, '(Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])')).Count
                if ($candHits -lt $curHits) { $cur = $cand }
            }
            [System.IO.File]::WriteAllText($f.FullName, $cur, $utf8NoBom)
            $after = ([regex]::Matches($cur, '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])')).Count
            $report += "  -> repaired to $after hits (backup .mojibake.bak)"
        }
    }
}

$report -join "`n" | Set-Clipboard
Write-Host "Escaneo terminado. Revisa el portapapeles y pégalo aquí."
