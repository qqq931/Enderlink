$ErrorActionPreference = 'Stop'
$base = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink'
$langDir = Join-Path $base 'src\main\resources\assets\enderlink\lang'
$keys = Get-Content -LiteralPath (Join-Path $base 'lang-keys.txt') -Encoding UTF8 | Where-Object { $_.Trim().Length -gt 0 }

Get-ChildItem (Join-Path $base 'langs') -Filter '*.txt' | ForEach-Object {
    $code = $_.BaseName
    $values = Get-Content -LiteralPath $_.FullName -Encoding UTF8
    while ($values.Count -gt 0 -and $values[-1].Trim().Length -eq 0) {
        $values = $values[0..($values.Count - 2)]
    }
    if ($values.Count -ne $keys.Count) {
        "!! $code 行数 $($values.Count) ≠ 键数 $($keys.Count)"
        return
    }
    $out = [ordered]@{}
    for ($i = 0; $i -lt $keys.Count; $i++) {
        $out[$keys[$i]] = $values[$i]
    }
    $target = Join-Path $langDir "$code.json"
    ($out | ConvertTo-Json -Depth 4) | Set-Content -LiteralPath $target -Encoding UTF8
    "$code 写入 $($keys.Count) 条"
}
