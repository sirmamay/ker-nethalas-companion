$root = "C:\Users\mario\AndroidStudioProjects\KerNethalasV2"
$utf8 = New-Object System.Text.UTF8Encoding($false)
$out = @("=== RUNTIME MOJIBAKE TRACE ===")

$dirs = @(
    "$root\app\src\main\java",
    "$root\app\src\main\res",
    "$root\app\src\main\assets"
)

foreach ($d in $dirs) {
    if (-not (Test-Path $d)) { continue }
    $files = Get-ChildItem $d -Recurse -File | Where-Object {
        $_.Extension -in @('.kt', '.xml', '.json')
    }
    foreach ($f in $files) {
        $bytes = [System.IO.File]::ReadAllBytes($f.FullName)
        $text = $utf8.GetString($bytes)
        $hits = [regex]::Matches($text, '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF]|\\u00[c-f][0-9a-f]{2})')
        if ($hits.Count -gt 0) {
            $rel = $f.FullName.Substring($root.Length + 1)
            $out += "$rel  |  hits=$($hits.Count)"
            $lines = $text -split "`r?`n"
            $shown = 0
            for ($i = 0; $i -lt $lines.Count -and $shown -lt 4; $i++) {
                if ($lines[$i] -match '(\uFFFD|Ã[\x80-\xBF]|Â[\x80-\xBF]|â[\x80-\xBF]|ð[\x80-\xBF])') {
                    $s = $lines[$i].Trim()
                    if ($s.Length -gt 140) { $s = $s.Substring(0, 140) + "..." }
                    $out += "  L$($i+1): $s"
                    $shown++
                }
            }
        }
    }
}

$out -join "`n" | Set-Clipboard
Write-Host "Listo. Revisa el portapapeles y pégalo aquí."
