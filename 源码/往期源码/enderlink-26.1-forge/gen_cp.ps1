<#
  Generates a machine-local cp.txt from cp.template.txt.
  On another machine you only change -McRoot; the project path is filled in automatically.
#>
param(
    [string]$McRoot = "$env:APPDATA\.minecraft",
    [string]$OutFile = "cp.txt"
)

$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$tplPath = Join-Path $here "cp.template.txt"
if (-not (Test-Path -LiteralPath $tplPath)) { throw "cp.template.txt not found" }
if (-not (Test-Path -LiteralPath $McRoot)) { throw "Minecraft folder not found: $McRoot (use -McRoot to override)" }

$cp = (Get-Content -LiteralPath $tplPath -Raw).Trim()
$cp = $cp.Replace('${MCRoot}', $McRoot).Replace('${ProjDir}', $here)

$out = Join-Path $here $OutFile
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText($out, $cp, $utf8NoBom)

$items = @($cp -split ';' | Where-Object { $_ })
$missing = @($items | Where-Object { -not (Test-Path -LiteralPath $_) })
Write-Output ("wrote " + $out + " (" + $items.Count + " entries)")
if ($missing.Count -gt 0) {
    Write-Output ("WARN: " + $missing.Count + " entries not found on this machine, first few:")
    $missing | Select-Object -First 5 | ForEach-Object { Write-Output ("  " + $_) }
}
