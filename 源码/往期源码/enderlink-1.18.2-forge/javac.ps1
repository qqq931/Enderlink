$env:JAVA_TOOL_OPTIONS='-Duser.language=en -Duser.country=US'
$root = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink-1.18.2-forge'
$mapped = 'C:\Users\36948\.gradle\caches\forge_gradle\minecraft_user_repo\net\minecraftforge\forge\1.18.2-40.3.0_mapped_official_1.18.2\forge-1.18.2-40.3.0_mapped_official_1.18.2.jar'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$cands = New-Object System.Collections.Generic.List[string]
$cands.Add($mapped)
Get-ChildItem 'C:\Users\36948\.gradle\caches\modules-2\files-2.1' -Recurse -Filter '*.jar' -ErrorAction SilentlyContinue |
  ForEach-Object { $cands.Add($_.FullName) }

$good = New-Object System.Collections.Generic.List[string]
foreach ($j in $cands) {
  try {
    $z = [System.IO.Compression.ZipFile]::OpenRead($j)
    $z.Dispose()
    $good.Add($j)
  } catch { }
}
$cp = (($good | Select-Object -Unique) -join ';') -replace '\\','/'
"jars used: $($good.Count)"

$out = "$root\out"
Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $out | Out-Null

$argv = New-Object System.Collections.Generic.List[string]
$argv.Add('-encoding'); $argv.Add('UTF-8')
$argv.Add('-nowarn')
$argv.Add('-d'); $argv.Add(($out -replace '\\','/'))
$argv.Add('-cp'); $argv.Add('"' + $cp + '"')
Get-ChildItem "$root\src\main\java" -Recurse -Filter '*.java' | ForEach-Object {
  $argv.Add('"' + ($_.FullName -replace '\\','/') + '"')
}
[System.IO.File]::WriteAllLines("$root\javacargs.txt", $argv)

& 'C:\Users\36948\jdk17\jdk-17.0.21.1+2\bin\javac.exe' "@$root\javacargs.txt" 2>&1 | Out-File "$root\javac.log" -Encoding utf8
"EXIT=$LASTEXITCODE"
$errs = (Get-Content "$root\javac.log" | Select-String -Pattern 'error:' | Measure-Object).Count
"errors=$errs"
