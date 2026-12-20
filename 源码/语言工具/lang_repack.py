# -*- coding: utf-8 -*-
"""把新语言写回各 jar（只替换 lang 条目，其余原样保留）。"""
import os, io, zipfile, shutil

base = r'C:\Users\36948\Doubao\chats\2026-12-19\new-chat'
SRC = os.path.join(base, '源码')
OLD = os.path.join(SRC, '往期源码')


def proj_path(proj):
    for parent in (SRC, OLD):
        p = os.path.join(parent, proj)
        if os.path.isdir(p):
            return p
    return os.path.join(SRC, proj)
DIST = os.path.join(base, '产物')

PAIRS = [
    ('enderlink-1.12.2-forge', 'enderlink-1.12.2-forge-1.0.0.jar'),
    ('enderlink-1.16.5-forge', 'enderlink-1.16.5-forge-1.0.0.jar'),
    ('enderlink-1.16.5-fabric', 'enderlink-1.16.5-fabric-1.0.0.jar'),
    ('enderlink-1.18.2-forge', 'enderlink-1.18.2-forge-1.0.0.jar'),
    ('enderlink-1.18.2-fabric', 'enderlink-1.18.2-fabric-1.0.0.jar'),
    ('enderlink-1.20.1-forge', 'enderlink-1.20.1-forge-1.0.0.jar'),
    ('enderlink-1.20.1-fabric', 'enderlink-1.20.1-fabric-1.0.0.jar'),
    ('enderlink-1.21.1-forge', 'enderlink-1.21.1-forge-1.0.0.jar'),
    ('enderlink-1.21.1-fabric', 'enderlink-1.21.1-fabric-1.0.0.jar'),
    ('enderlink-1.21.11-fabric', 'enderlink-1.21.11-fabric-1.0.0.jar'),
    ('enderlink-26.1-forge', 'enderlink-26.1-forge-1.0.0.jar'),
    ('enderlink-26.1.2-forge', 'enderlink-26.1.2-forge-1.0.0.jar'),
    ('enderlink-26.1-fabric', 'enderlink-26.1-fabric-1.0.0.jar'),
]

PREFIX = 'assets/enderlink/lang/'

for proj, jarname in PAIRS:
    langdir = os.path.join(proj_path(proj), 'src', 'main', 'resources', 'assets', 'enderlink', 'lang')
    jar = os.path.join(DIST, jarname)
    if not os.path.exists(jar):
        print('!! 缺 jar %s' % jarname)
        continue
    newlang = {}
    for f in sorted(os.listdir(langdir)):
        if f.endswith('.json') or f.endswith('.lang'):
            newlang[PREFIX + f] = io.open(os.path.join(langdir, f), 'rb').read()

    tmp = jar + '.tmp'
    old_names = []
    with zipfile.ZipFile(jar, 'r') as zin:
        items = zin.infolist()
        for it in items:
            if it.filename.startswith(PREFIX):
                old_names.append(it.filename)
        with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as zout:
            for it in items:
                if it.filename.startswith(PREFIX):
                    continue
                data = zin.read(it.filename)
                zout.writestr(it, data)
            for name, data in newlang.items():
                zout.writestr(name, data)
    shutil.move(tmp, jar)
    print('%-26s jar内旧lang=%d 新=%d  大小=%d B' % (proj, len(old_names), len(newlang), os.path.getsize(jar)))
