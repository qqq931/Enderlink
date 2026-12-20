$ErrorActionPreference = 'Stop'
$root = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink\src\main\resources\assets\enderlink\lang'

$pairs = @(
 @('el.btn.approve','§a[批准]','§a[Approve]'),
 @('el.hover.approve','确认是本人，就绑到这台新设备','If this is really them, bind access to this new device'),
 @('el.btn.deny','§c[不批准]','§c[Don''t approve]'),
 @('el.hover.deny','不确认是他，直接收回访问权','If not sure it is them, revoke access'),
 @('el.btn.accept','§a[接受]','§a[Accept]'),
 @('el.hover.accept','点击接受这份共享','Click to accept this share'),
 @('el.btn.reject','§c[拒绝]','§c[Decline]'),
 @('el.hover.reject','点击拒绝这份共享','Click to decline this share'),
 @('el.btn.importOk','§a[确认导入]','§a[Confirm import]'),
 @('el.hover.importOk','搬进共享箱并清空原版末影箱（会先做一份备份）','Move into the shared chest and clear the vanilla ender chest (a backup is made first)'),
 @('el.btn.cancel','§7[取消]','§7[Cancel]'),
 @('el.hover.cancel','什么都不做','Do nothing'),

 @('el.msg.rebindRequest','§e[末影共享] §f%s §e申请把访问权绑到新设备 §f%s§e（他换电脑了，或者有别人顶着这个名字）','§e[EnderLink] §f%s §ewants to bind access to a new device §f%s§e (changed PC, or someone else using that name)'),
 @('el.msg.importResult','§e[末影共享] §f%s','§e[EnderLink] §f%s'),
 @('el.msg.importUsage','§7原版占用 §f%s §7格 · 共享箱占用 §f%s §7格','§7Vanilla uses §f%s §7slot(s) · Shared chest uses §f%s'),
 @('el.msg.importDone','§a[末影共享] §f%s','§a[EnderLink] §f%s'),
 @('el.msg.importFail','§c[末影共享] §f%s','§c[EnderLink] §f%s'),
 @('el.msg.inviteNotice','§e[末影共享] §f%s §e想共享末影箱给你','§e[EnderLink] §f%s §ewants to share an ender chest with you'),
 @('el.msg.inviteCmdHint','    §8也可输入 /enderlink accept %s','    §8You can also run /enderlink accept %s'),
 @('el.msg.noChest','§c[末影共享] 找不到对方的末影箱','§c[EnderLink] Cannot find that ender chest'),
 @('el.msg.noAccess','§c[末影共享] 你还没有获得该末影箱的访问权限','§c[EnderLink] You do not have access to that ender chest'),
 @('el.msg.openDenied','§c[末影共享] 打不开：§f%s §7（已自动发出一条换机申请，等主人批准后就能用）','§c[EnderLink] Cannot open: §f%s §7 (a device-change request was sent; it works once the owner approves)'),
 @('el.msg.openDeniedOwner','§c[末影共享] §f%s §c想打开你的箱子，但设备凭证对不上，已拦住。他的新设备是 §f%s§c，确认是他本人就点管理界面的「批准」或输入 §f/enderlink trust %s','§c[EnderLink] §f%s §ctried to open your chest but the device credential does not match, so it was blocked. New device is §f%s§c. If it is really them, click Approve in Sharing or run §f/enderlink trust %s'),
 @('el.gui.ownChest','末影箱 · 共享','Ender Chest · Shared'),
 @('el.gui.chestOf','%s 的末影箱','%s''s Ender Chest'),
 @('el.msg.notOnline','§c[末影共享] 该玩家当前不在线，请等对方上线后再邀请','§c[EnderLink] That player is offline; invite them after they log in'),
 @('el.msg.self','§c[末影共享] 不能邀请自己','§c[EnderLink] You cannot invite yourself'),
 @('el.msg.alreadyShared','§e[末影共享] 你已与 %s 共享','§e[EnderLink] You already share with %s'),
 @('el.msg.inviteSent','§a[末影共享] 已向 %s 发送共享邀请','§a[EnderLink] Invite sent to %s'),
 @('el.msg.revoked','§a[末影共享] 已收回 %s 的访问权限','§a[EnderLink] Revoked access for %s'),
 @('el.msg.revokedTarget','§c[末影共享] %s 收回了对你共享的末影箱','§c[EnderLink] %s revoked the ender chest they shared with you'),
 @('el.msg.notSharedTo','§c[末影共享] 你没有共享给这个玩家','§c[EnderLink] You are not sharing with that player'),
 @('el.msg.offlineNoPending','§c[末影共享] §f%s §c当前不在线，也没有他的换机申请。等他上线后在管理界面点「批准」即可','§c[EnderLink] §f%s §cis offline and has no pending device-change request. Approve it in Sharing once they log in'),
 @('el.msg.premiumNoBind','§7[末影共享] 正版服务器用 Mojang 账号 UUID 认人，不需要设备绑定','§7[EnderLink] On an online-mode server, Mojang account UUIDs are used, so no device binding is needed'),
 @('el.msg.noCredential','§c[末影共享] 对方客户端没有上报设备凭证（可能没装模组），无法绑定','§c[EnderLink] Their client did not report a device credential (mod may be missing), so binding failed'),
 @('el.msg.bound','§a[末影共享] 已把 §f%s §a的这份共享绑到设备 %s，他可以正常打开了','§a[EnderLink] Bound the share for §f%s §ato device %s; they can open it now'),
 @('el.msg.approved','§a[末影共享] %s 已批准你这台设备，现在可以正常打开他的末影箱','§a[EnderLink] %s approved this device; you can open their ender chest now'),
 @('el.msg.left','§a[末影共享] 你已退回 %s 的末影箱访问权限','§a[EnderLink] You gave up access to %s''s ender chest'),
 @('el.msg.leftTarget','§e[末影共享] %s 退回了你共享的末影箱','§e[EnderLink] %s gave up the ender chest you shared'),
 @('el.msg.acceptDenied','§c[末影共享] 这份共享已经绑定了另一台设备，为防顶号不能直接接受。请让主人在管理界面点「换绑设备」，或输入 §f/enderlink trust %s','§c[EnderLink] This share is bound to another device and cannot be accepted directly. Ask the owner to click Rebind in Sharing, or run §f/enderlink trust %s'),
 @('el.msg.acceptDeniedOwner','§c[末影共享] §f%s §c的设备凭证和你记录的这份共享不一致，接受被拦下（可能是顶号）。确认是他本人的话用 §f/enderlink trust %s','§c[EnderLink] §f%s §c''s device credential does not match, so the accept was blocked (possible account theft). If it is them, run §f/enderlink trust %s'),
 @('el.msg.accepted','§a[末影共享] 已接受 %s 的共享','§a[EnderLink] Accepted the share from %s'),
 @('el.msg.acceptedTarget','§a[末影共享] %s 接受了你的共享','§a[EnderLink] %s accepted your share'),
 @('el.msg.rejected','§7[末影共享] 已拒绝 %s 的共享','§7[EnderLink] Declined the share from %s'),
 @('el.msg.rejectedTarget','§7[末影共享] %s 拒绝了你的共享','§7[EnderLink] %s declined your share'),
 @('el.msg.take','§7[末影共享] §f%s §7从 §f%s §7的末影箱取走了 §f%s §7x%s','§7[EnderLink] §f%s §7took items from §f%s§7''s ender chest: §f%s §7x%s'),
 @('el.msg.put','§7[末影共享] §f%s §7往 §f%s §7的末影箱放入了 §f%s §7x%s','§7[EnderLink] §f%s §7put items into §f%s§7''s ender chest: §f%s §7x%s'),
 @('el.msg.notSharedToName','§7[末影共享] §c没有共享给玩家 §f%s','§7[EnderLink] §cYou are not sharing with §f%s'),
 @('el.msg.noData','§7[末影共享] §c你还没有末影箱数据','§7[EnderLink] §cYou have no ender chest data yet'),
 @('el.msg.banList','§7[末影共享] §f%s §7被禁: §f%s','§7[EnderLink] §f%s §7blocked: §f%s'),
 @('el.msg.none','无','None'),
 @('el.msg.list','§e[末影共享] §7可用：§f%s §7待处理：§f%s','§e[EnderLink] §7Available: §f%s §7Pending: §f%s'),
 @('el.msg.reloaded','§a[末影共享] 配置已重新读取','§a[EnderLink] Config reloaded'),
 @('el.msg.identifyMode','§e[末影共享] §7认人方式：§f%s','§e[EnderLink] §7Identity mode: §f%s'),
 @('el.msg.identifyPremium','正版账号 UUID（不需要设备绑定）','Mojang account UUID (no device binding)'),
 @('el.msg.identifyOffline','离线 UUID + 设备凭证','Offline UUID + device credential'),
 @('el.msg.deviceId','§7本机设备编号 §f%s §7（存在 config/enderlink-identity.json，换机器/删文件会变）','§7This device ID §f%s §7 (stored in config/enderlink-identity.json; changes if you switch PC or delete it)'),
 @('el.msg.yourUuid','§7你的 UUID §f%s','§7Your UUID §f%s'),
 @('el.msg.suspectOwner','§c[末影共享] 注意：§f%s §c这次登录的设备凭证和你记录的不一致（可能是换了电脑，也可能是别人用了同一个名字）。已拦住他开箱，并记下他的新设备 §f%s§c。确认是他本人：管理界面点「批准」，或 §f/enderlink trust %s','§c[EnderLink] Warning: §f%s§c logged in with a different device credential (changed PC, or someone else using that name). Opening was blocked and the new device §f%s§c was recorded. If it is them: click Approve in Sharing, or §f/enderlink trust %s'),

 @('el.err.playerOnly','只有玩家可以使用该指令','This command can only be used by a player'),
 @('el.err.noPerm','你并没有 %s 的共享权限','You do not have access to %s''s chest'),
 @('el.err.itemId','物品 id 要写成 命名空间:路径，例如 minecraft:diamond','Item id must be namespace:path, e.g. minecraft:diamond'),
 @('el.err.noInvite','没有来自 %s 的待处理邀请','No pending invite from %s'),

 @('el.help.open','§e/enderlink open <主人名> §7— 打开别人的末影箱','§e/enderlink open <owner> §7— open another player''s ender chest'),
 @('el.help.accept','§e/enderlink accept|reject <主人名> §7— 接受或拒绝邀请','§e/enderlink accept|reject <owner> §7— accept or decline an invite'),
 @('el.help.leave','§e/enderlink leave <主人名> §7— 退回权限','§e/enderlink leave <owner> §7— give up access'),
 @('el.help.list','§e/enderlink list §7— 查看可用的箱子与待处理邀请','§e/enderlink list §7— list available chests and pending invites'),
 @('el.help.invite','§e/enderlink invite <玩家> §7— 邀请共享','§e/enderlink invite <player> §7— invite someone to share'),
 @('el.help.revoke','§e/enderlink revoke <玩家> §7— 收回权限','§e/enderlink revoke <player> §7— revoke access'),
 @('el.help.ban','§e/enderlink ban <玩家> [物品id] §7— 查看/切换禁用物品','§e/enderlink ban <player> [item] §7— list or toggle blocked items'),
 @('el.help.unban','§e/enderlink unban <玩家> <物品id> §7— 解除禁用','§e/enderlink unban <player> <item> §7— unblock an item'),
 @('el.help.manage','§e/enderlink manage §7— 打开图形管理界面','§e/enderlink manage §7— open the sharing screen'),
 @('el.help.config','§e/enderlink config §7— 打开控制台（提示开关）','§e/enderlink config §7— open the control panel'),
 @('el.help.import','§e/enderlink import §7— 把原版末影箱搬进共享箱（先预览）','§e/enderlink import §7— move the vanilla ender chest into the shared chest (preview)'),
 @('el.help.importConfirm','§e/enderlink import confirm §7— 确认导入并清空原版','§e/enderlink import confirm §7— confirm import and clear the vanilla chest'),
 @('el.help.trust','§e/enderlink trust <玩家> §7— 批准换机申请（他换电脑后不用同时在线）','§e/enderlink trust <player> §7— approve a device change (no need to be online together)'),
 @('el.help.id','§e/enderlink id §7— 查看本机设备编号（方便口头核对）','§e/enderlink id §7— show this device ID (for verbal checks)'),
 @('el.help.reload','§e/enderlink reload §7— 重新读取配置文件','§e/enderlink reload §7— reload the config file'),

 @('el.mig.empty','原版末影箱是空的，没有需要搬的东西','The vanilla ender chest is empty, nothing to move'),
 @('el.mig.noSpace','共享箱放不下这 %s 件物品（还差 %s 件），先腾空共享箱再导入。为安全起见这次没有搬任何东西。','The shared chest cannot hold these %s item(s) (%s left over). Free some space first. Nothing was moved this time.'),
 @('el.mig.preview','原版末影箱里有 %s 件物品，可以全部移入共享箱','The vanilla ender chest holds %s item(s); all of them can be moved in'),
 @('el.mig.backupFail','备份原版数据失败，已中止导入（原版物品没有动）','Backup failed; import aborted (vanilla items untouched)'),
 @('el.mig.saveFail','写入共享箱存档失败，已回滚（原版物品没有动），请检查服务端日志','Saving the shared chest failed and was rolled back (vanilla items untouched); check the server log'),
 @('el.mig.done','已导入 %s 件物品；原版末影箱已清空（备份：%s）','Imported %s item(s); the vanilla ender chest is now empty (backup: %s)'),

 @('el.reason.mismatch','你这次登录的设备凭证和共享时的记录不一致','The device credential from this login does not match the record'),
 @('el.reason.noToken','没有收到你的设备凭证，请确认双方都装了 EnderLink','No device credential received; make sure both sides have EnderLink installed'),
 @('el.reason.localMismatch','本机设备凭证和记录不一致','This device credential does not match the record')
)

$map = [ordered]@{}
foreach ($p in $pairs) { $map[$p[0]] = @{ zh = $p[1]; en = $p[2] } }

foreach ($lang in @('zh_cn', 'en_us')) {
    $path = Join-Path $root "$lang.json"
    $json = Get-Content -LiteralPath $path -Raw -Encoding UTF8 | ConvertFrom-Json
    $out = [ordered]@{}
    foreach ($prop in $json.PSObject.Properties) { $out[$prop.Name] = $prop.Value }
    $added = 0
    $slot = if ($lang -eq 'zh_cn') { 'zh' } else { 'en' }
    foreach ($key in $map.Keys) {
        if ($out.Contains($key) -and $null -ne $out[$key]) { continue }
        $out[$key] = $map[$key][$slot]
        $added++
    }
    ($out | ConvertTo-Json -Depth 4) | Set-Content -LiteralPath $path -Encoding UTF8
    "$lang 新增 $added 条，合计 $($out.Count) 条"
}
