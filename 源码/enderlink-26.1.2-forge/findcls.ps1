param([string]$frag,[int]$max=30)
$cp = (Get-Content 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink-26.1.2-forge\cp.txt' -Raw).Trim() -split ';'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$hit=@()
foreach($j in $cp){ if(-not (Test-Path -LiteralPath $j)){continue}
  try{ $z=[System.IO.Compression.ZipFile]::OpenRead($j)
    foreach($e in $z.Entries){ if($e.FullName -like "*$frag*" -and $e.FullName -like '*.class'){ $hit += "$($e.FullName)" } }
    $z.Dispose() } catch {}
}
$hit | Sort-Object -Unique | Select-Object -First $max
