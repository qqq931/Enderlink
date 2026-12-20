$ErrorActionPreference = 'Stop'
$langDir = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink\src\main\resources\assets\enderlink\lang'

# 参数顺序统一为：取放者、主人、物品名、数量
$fix = @{
    de_de = @{
        'el.msg.take' = '§7[EnderLink] §f%s §7hat aus der Endertruhe von §f%s§7: §f%s §7x%s §7genommen'
        'el.msg.put'  = '§7[EnderLink] §f%s §7hat in die Endertruhe von §f%s§7: §f%s §7x%s §7gelegt'
    }
    ru_ru = @{
        'el.msg.take' = '§7[EnderLink] §f%s §7взял из эндер-сундука §f%s§7: §f%s §7x%s'
        'el.msg.put'  = '§7[EnderLink] §f%s §7положил в эндер-сундук §f%s§7: §f%s §7x%s'
    }
    fr_fr = @{
        'el.msg.take' = '§7[EnderLink] §f%s §7a pris dans le coffre de §f%s §7: §f%s §7x%s'
        'el.msg.put'  = '§7[EnderLink] §f%s §7a déposé dans le coffre de §f%s §7: §f%s §7x%s'
    }
    es_es = @{
        'el.msg.take' = '§7[EnderLink] §f%s §7sacó del cofre de §f%s §7: §f%s §7x%s'
        'el.msg.put'  = '§7[EnderLink] §f%s §7metió en el cofre de §f%s §7: §f%s §7x%s'
    }
    pt_br = @{
        'el.msg.take' = '§7[EnderLink] §f%s §7retirou do baú de §f%s §7: §f%s §7x%s'
        'el.msg.put'  = '§7[EnderLink] §f%s §7colocou no baú de §f%s §7: §f%s §7x%s'
    }
}

foreach ($code in $fix.Keys) {
    $path = Join-Path $langDir "$code.json"
    $json = Get-Content -LiteralPath $path -Raw -Encoding UTF8 | ConvertFrom-Json
    $out = [ordered]@{}
    foreach ($prop in $json.PSObject.Properties) {
        if ($fix[$code].ContainsKey($prop.Name)) { $out[$prop.Name] = $fix[$code][$prop.Name] }
        else { $out[$prop.Name] = $prop.Value }
    }
    ($out | ConvertTo-Json -Depth 4) | Set-Content -LiteralPath $path -Encoding UTF8
    "$code 已修正取放提示参数顺序"
}
