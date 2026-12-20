package com.enderlink;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** config/enderlink.cfg，六项可见性/权限开关，与新版一致。 */
public final class Config {

    public static boolean notifyOwnerOnTake = true;
    public static boolean notifyOwnerOnPut = true;
    public static boolean notifyViewerOnTake = false;
    public static boolean notifyViewerOnPut = false;
    public static boolean showBlockedBanner = true;
    public static boolean allowViewerPut = true;

    private static Configuration cfg;

    private Config() {
    }

    public static void load(File file) {
        cfg = new Configuration(file);
        try {
            cfg.load();
            notifyOwnerOnTake = cfg.getBoolean("notifyOwnerOnTake", "notify", true, "有人从我的箱子里取走物品时通知我");
            notifyOwnerOnPut = cfg.getBoolean("notifyOwnerOnPut", "notify", true, "有人往我的箱子里放入物品时通知我");
            notifyViewerOnTake = cfg.getBoolean("notifyViewerOnTake", "notify", false, "我从别人的箱子里取物品时也提示我");
            notifyViewerOnPut = cfg.getBoolean("notifyViewerOnPut", "notify", false, "我往别人的箱子里放物品时也提示我");
            showBlockedBanner = cfg.getBoolean("showBlockedBanner", "ui", true, "被禁止拿取的物品在屏幕上显示红框提示");
            allowViewerPut = cfg.getBoolean("allowViewerPut", "perm", true, "允许被共享者往箱子里放东西");
        } catch (Exception e) {
            System.err.println("[EnderLink] 读取配置失败: " + e);
        } finally {
            if (cfg != null && cfg.hasChanged()) {
                cfg.save();
            }
        }
    }

    public static void save() {
        if (cfg == null) {
            return;
        }
        cfg.get("notify", "notifyOwnerOnTake", true, "").set(notifyOwnerOnTake);
        cfg.get("notify", "notifyOwnerOnPut", true, "").set(notifyOwnerOnPut);
        cfg.get("notify", "notifyViewerOnTake", false, "").set(notifyViewerOnTake);
        cfg.get("notify", "notifyViewerOnPut", false, "").set(notifyViewerOnPut);
        cfg.get("ui", "showBlockedBanner", true, "").set(showBlockedBanner);
        cfg.get("perm", "allowViewerPut", true, "").set(allowViewerPut);
        cfg.save();
    }

    public static void toggle(String key) {
        switch (key) {
            case "notifyOwnerOnTake": notifyOwnerOnTake = !notifyOwnerOnTake; break;
            case "notifyOwnerOnPut": notifyOwnerOnPut = !notifyOwnerOnPut; break;
            case "notifyViewerOnTake": notifyViewerOnTake = !notifyViewerOnTake; break;
            case "notifyViewerOnPut": notifyViewerOnPut = !notifyViewerOnPut; break;
            case "showBlockedBanner": showBlockedBanner = !showBlockedBanner; break;
            case "allowViewerPut": allowViewerPut = !allowViewerPut; break;
            default: return;
        }
        save();
    }

    public static boolean get(String key) {
        switch (key) {
            case "notifyOwnerOnTake": return notifyOwnerOnTake;
            case "notifyOwnerOnPut": return notifyOwnerOnPut;
            case "notifyViewerOnTake": return notifyViewerOnTake;
            case "notifyViewerOnPut": return notifyViewerOnPut;
            case "showBlockedBanner": return showBlockedBanner;
            case "allowViewerPut": return allowViewerPut;
            default: return false;
        }
    }
}
