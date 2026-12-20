# -*- coding: utf-8 -*-
"""修正占位符顺序，并补 importFail 带原因的变体。"""
import io, os

base = os.path.dirname(os.path.abspath(__file__))

FIX = {
    'ja_jp': [
        ('"%s が %s のチェストから %s x%d を取り出しました"',
         '"%s が %s x%d を %s のチェストから取り出しました"'),
        ('"%s のチェストから %s x%d を取り出しました"',
         '"%s x%d を %s のチェストから取り出しました"'),
    ],
    'ko_kr': [
        ('"%s이(가) %s의 상자에서 %s x%d을(를) 꺼냈습니다"',
         '"%s이(가) %s x%d을(를) %s의 상자에서 꺼냈습니다"'),
        ('"%s의 상자에서 %s x%d을(를) 꺼냈습니다"',
         '"%s x%d을(를) %s의 상자에서 꺼냈습니다"'),
    ],
    'zh_tw': [
        ('"%s 從 %s 的箱子裡取走了 %s x%d"',
         '"%s 取走了 %s x%d（來自 %s 的箱子）"'),
        ('"你從 %s 的箱子裡取走了 %s x%d"',
         '"%s x%d（來自 %s 的箱子）已取走"'),
    ],
}

VAR = {
    'de_de': 'Import fehlgeschlagen: %s (Original unverändert)',
    'es_es': 'Importación fallida: %s (los objetos originales siguen intactos)',
    'fr_fr': "Import échoué : %s (coffre vanilla intact)",
    'ja_jp': '取り込み失敗：%s（元のアイテムは無変更）',
    'ko_kr': '가져오기 실패: %s (원본 아이템은 그대로)',
    'pt_br': 'Importação falhou: %s (itens originais intactos)',
    'ru_ru': 'Импорт не удался: %s (исходные предметы не тронуты)',
    'zh_tw': '匯入失敗：%s（原版物品未改動）',
}

for code, text in VAR.items():
    p = os.path.join(base, 'lang_%s.py' % code)
    s = io.open(p, encoding='utf-8').read()
    for a, b in FIX.get(code, []):
        if a not in s:
            print('!! %s 未找到待替换原文: %s' % (code, a[:24]))
        s = s.replace(a, b)
    if 'el.msg.importFail.ph' not in s:
        s = s.rstrip()
        assert s.endswith('}')
        s = s[:-1].rstrip('\n') + '\n    "el.msg.importFail.ph": "%s",\n}\n' % text
    io.open(p, 'w', encoding='utf-8', newline='\n').write(s)
    print('%s 修正完成' % code)
