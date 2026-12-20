# -*- coding: utf-8 -*-
"""补 1.12.2 特有的 10 个键。"""
import io, os

base = os.path.dirname(os.path.abspath(__file__))

EXTRA = {
    'de_de': [
        ('el.cfg.notifyOwnerOnTake.name', 'Beim Nehmen benachrichtigen'),
        ('el.cfg.notifyOwnerOnTake.desc', 'Chatmeldung, wenn jemand aus meiner Truhe nimmt'),
        ('el.cfg.notifyOwnerOnPut.name', 'Beim Hineinlegen benachrichtigen'),
        ('el.cfg.notifyOwnerOnPut.desc', 'Chatmeldung, wenn jemand in meine Truhe legt'),
        ('el.cfg.notifyViewerOnTake.name', 'Benachrichtigen, wenn ich nehme'),
        ('el.cfg.notifyViewerOnTake.desc', 'Eigenes Handeln im Chat festhalten'),
        ('el.cfg.notifyViewerOnPut.name', 'Benachrichtigen, wenn ich lege'),
        ('el.cfg.notifyViewerOnPut.desc', 'Eigenes Handeln im Chat festhalten'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', 'Geteilte Liste öffnen'),
    ],
    'es_es': [
        ('el.cfg.notifyOwnerOnTake.name', 'Avisarme al tomar'),
        ('el.cfg.notifyOwnerOnTake.desc', 'Mensaje en el chat cuando alguien toma de mi cofre'),
        ('el.cfg.notifyOwnerOnPut.name', 'Avisarme al depositar'),
        ('el.cfg.notifyOwnerOnPut.desc', 'Mensaje en el chat cuando alguien deposita en mi cofre'),
        ('el.cfg.notifyViewerOnTake.name', 'Avisarme cuando tomo'),
        ('el.cfg.notifyViewerOnTake.desc', 'Dejar registro de mis propias acciones'),
        ('el.cfg.notifyViewerOnPut.name', 'Avisarme cuando deposito'),
        ('el.cfg.notifyViewerOnPut.desc', 'Dejar registro de mis propias acciones'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', 'Abrir lista compartida'),
    ],
    'fr_fr': [
        ('el.cfg.notifyOwnerOnTake.name', 'Me prévenir quand on prend'),
        ('el.cfg.notifyOwnerOnTake.desc', 'Message dans le chat quand quelqu’un prend dans mon coffre'),
        ('el.cfg.notifyOwnerOnPut.name', 'Me prévenir quand on dépose'),
        ('el.cfg.notifyOwnerOnPut.desc', 'Message dans le chat quand quelqu’un dépose dans mon coffre'),
        ('el.cfg.notifyViewerOnTake.name', 'Me prévenir quand je prends'),
        ('el.cfg.notifyViewerOnTake.desc', 'Garder une trace de mes propres actions'),
        ('el.cfg.notifyViewerOnPut.name', 'Me prévenir quand je dépose'),
        ('el.cfg.notifyViewerOnPut.desc', 'Garder une trace de mes propres actions'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', 'Ouvrir la liste partagée'),
    ],
    'ja_jp': [
        ('el.cfg.notifyOwnerOnTake.name', '取り出し時に通知'),
        ('el.cfg.notifyOwnerOnTake.desc', '自分のチェストから誰かが取り出したらチャットで通知'),
        ('el.cfg.notifyOwnerOnPut.name', '収納時に通知'),
        ('el.cfg.notifyOwnerOnPut.desc', '自分のチェストに誰かが収納したらチャットで通知'),
        ('el.cfg.notifyViewerOnTake.name', '自分が取り出したときも通知'),
        ('el.cfg.notifyViewerOnTake.desc', '自分の操作も記録として残す'),
        ('el.cfg.notifyViewerOnPut.name', '自分が収納したときも通知'),
        ('el.cfg.notifyViewerOnPut.desc', '自分の操作も記録として残す'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', '共有リストを開く'),
    ],
    'ko_kr': [
        ('el.cfg.notifyOwnerOnTake.name', '꺼낼 때 알림'),
        ('el.cfg.notifyOwnerOnTake.desc', '누군가 내 상자에서 꺼내면 채팅으로 알림'),
        ('el.cfg.notifyOwnerOnPut.name', '넣을 때 알림'),
        ('el.cfg.notifyOwnerOnPut.desc', '누군가 내 상자에 넣으면 채팅으로 알림'),
        ('el.cfg.notifyViewerOnTake.name', '내가 꺼낼 때도 알림'),
        ('el.cfg.notifyViewerOnTake.desc', '내 행동도 기록으로 남기기'),
        ('el.cfg.notifyViewerOnPut.name', '내가 넣을 때도 알림'),
        ('el.cfg.notifyViewerOnPut.desc', '내 행동도 기록으로 남기기'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', '공유 목록 열기'),
    ],
    'pt_br': [
        ('el.cfg.notifyOwnerOnTake.name', 'Avisar quando pegarem'),
        ('el.cfg.notifyOwnerOnTake.desc', 'Mensagem no chat quando alguém pegar do meu baú'),
        ('el.cfg.notifyOwnerOnPut.name', 'Avisar quando depositarem'),
        ('el.cfg.notifyOwnerOnPut.desc', 'Mensagem no chat quando alguém depositar no meu baú'),
        ('el.cfg.notifyViewerOnTake.name', 'Avisar quando eu pegar'),
        ('el.cfg.notifyViewerOnTake.desc', 'Registrar minhas próprias ações'),
        ('el.cfg.notifyViewerOnPut.name', 'Avisar quando eu depositar'),
        ('el.cfg.notifyViewerOnPut.desc', 'Registrar minhas próprias ações'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', 'Abrir lista compartilhada'),
    ],
    'ru_ru': [
        ('el.cfg.notifyOwnerOnTake.name', 'Сообщать о взятии'),
        ('el.cfg.notifyOwnerOnTake.desc', 'Сообщение в чат, когда берут из моего сундука'),
        ('el.cfg.notifyOwnerOnPut.name', 'Сообщать о вкладывании'),
        ('el.cfg.notifyOwnerOnPut.desc', 'Сообщение в чат, когда кладут в мой сундук'),
        ('el.cfg.notifyViewerOnTake.name', 'Сообщать, когда беру я'),
        ('el.cfg.notifyViewerOnTake.desc', 'Оставлять запись о моих действиях'),
        ('el.cfg.notifyViewerOnPut.name', 'Сообщать, когда кладу я'),
        ('el.cfg.notifyViewerOnPut.desc', 'Оставлять запись о моих действиях'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', 'Открыть общий список'),
    ],
    'zh_tw': [
        ('el.cfg.notifyOwnerOnTake.name', '有人拿取時通知我'),
        ('el.cfg.notifyOwnerOnTake.desc', '有人從我的箱子拿東西時在聊天欄提示'),
        ('el.cfg.notifyOwnerOnPut.name', '有人放入時通知我'),
        ('el.cfg.notifyOwnerOnPut.desc', '有人往我的箱子放東西時在聊天欄提示'),
        ('el.cfg.notifyViewerOnTake.name', '我自己拿取時也通知'),
        ('el.cfg.notifyViewerOnTake.desc', '自己的操作也留一條記錄'),
        ('el.cfg.notifyViewerOnPut.name', '我自己放入時也通知'),
        ('el.cfg.notifyViewerOnPut.desc', '自己的操作也留一條記錄'),
        ('key.categories.enderlink', 'EnderLink'),
        ('key.enderlink.list', '開啟共享清單'),
    ],
}

for code, items in EXTRA.items():
    p = os.path.join(base, 'lang_%s.py' % code)
    s = io.open(p, encoding='utf-8').read().rstrip()
    assert s.endswith('}')
    add = ''.join('    "%s": "%s",\n' % (k, v.replace('"', '\\"')) for k, v in items)
    s = s[:-1].rstrip('\n') + '\n' + add + '}\n'
    io.open(p, 'w', encoding='utf-8', newline='\n').write(s)
    print('%s 补 %d 键' % (code, len(items)))
