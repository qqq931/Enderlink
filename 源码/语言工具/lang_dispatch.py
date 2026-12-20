# -*- coding: utf-8 -*-
"""把 8 种语言分发到各工程 lang 目录，并做占位符校验。"""
import os, io, json, re, sys, importlib.util

base = r'C:\Users\36948\Doubao\chats\2026-12-19\new-chat'
LANGDIR = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(base, '源码')
OLD = os.path.join(SRC, '往期源码')


def proj_path(proj):
    for parent in (SRC, OLD):
        p = os.path.join(parent, proj)
        if os.path.isdir(p):
            return p
    return os.path.join(SRC, proj)
CODES = ['de_de', 'es_es', 'fr_fr', 'ja_jp', 'ko_kr', 'pt_br', 'ru_ru', 'zh_tw']

PROJS = [
    'enderlink-1.16.5-forge', 'enderlink-1.16.5-fabric',
    'enderlink-1.18.2-forge', 'enderlink-1.18.2-fabric',
    'enderlink-1.20.1-forge', 'enderlink-1.20.1-fabric',
    'enderlink-1.21.1-forge', 'enderlink-1.21.1-fabric',
    'enderlink-1.21.11-fabric',
    'enderlink-26.1-forge', 'enderlink-26.1.2-forge', 'enderlink-26.1-fabric',
    'enderlink-26.3-fabric',
]

PH = re.compile(r'%(?:\d+\$)?[sd]')


def load_pack(code):
    path = os.path.join(LANGDIR, 'lang_%s.py' % code)
    spec = importlib.util.spec_from_file_location('lp_' + code, path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod.T


packs = {c: load_pack(c) for c in CODES}
print('语言包键数: %s' % {c: len(packs[c]) for c in CODES})
print()

problems = []
written = 0

for proj in PROJS:
    d = os.path.join(proj_path(proj), 'src', 'main', 'resources', 'assets', 'enderlink', 'lang')
    en_path = os.path.join(d, 'en_us.json')
    if not os.path.exists(en_path):
        print('跳过 %s（无 en_us.json）' % proj)
        continue
    en = json.load(io.open(en_path, encoding='utf-8'))
    out = {}
    for code in CODES:
        pack = packs[code]
        table = {}
        for k, ev in en.items():
            tv = pack.get(k)
            if k == 'el.msg.importFail' and '%s' in ev and (k + '.ph') in pack:
                tv = pack[k + '.ph']
            if tv is None:
                problems.append((proj, code, k, 'missing'))
                tv = ev
            elif PH.findall(tv) != PH.findall(ev):
                problems.append((proj, code, k, 'placeholder %s vs %s' % (PH.findall(ev), PH.findall(tv))))
                tv = ev
            table[k] = tv
        out[code] = table
        p = os.path.join(d, code + '.json')
        io.open(p, 'w', encoding='utf-8', newline='\n').write(
            json.dumps(table, ensure_ascii=False, indent=2) + '\n')
        written += 1
    print('%-26s en键=%-4d 写入 %d 个语言' % (proj, len(en), len(out)))

# 1.12.2 用 .lang
proj = 'enderlink-1.12.2-forge'
d = os.path.join(proj_path(proj), 'src', 'main', 'resources', 'assets', 'enderlink', 'lang')
en_lang = os.path.join(d, 'en_us.lang')
if os.path.exists(en_lang):
    en = {}
    for line in io.open(en_lang, encoding='utf-8'):
        line = line.strip()
        if not line or line.startswith('#') or '=' not in line:
            continue
        k, v = line.split('=', 1)
        en[k.strip()] = v.strip()
    for code in CODES:
        pack = packs[code]
        lines = []
        for k, ev in en.items():
            tv = pack.get(k)
            if k == 'el.msg.importFail' and '%s' in ev and (k + '.ph') in pack:
                tv = pack[k + '.ph']
            if tv is None:
                problems.append((proj, code, k, 'missing'))
                tv = ev
            elif PH.findall(tv) != PH.findall(ev):
                problems.append((proj, code, k, 'placeholder %s vs %s' % (PH.findall(ev), PH.findall(tv))))
                tv = ev
            lines.append('%s=%s' % (k, tv))
        io.open(os.path.join(d, code + '.lang'), 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')
        written += 1
    print('%-26s (lang格式) en键=%d 写入 %d 个语言' % (proj, len(en), len(CODES)))

print('\n共写出 %d 个语言文件' % written)
print('问题 %d 条' % len(problems))
for p in problems[:40]:
    print('  %s / %s / %s : %s' % p)
