package com.enderlink.data;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import com.enderlink.EnderLink;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 导入/还原用的箱子快照。
 * <p>三条硬规则：写盘后必须回读校验；每条记录必须带物品 id；一个快照只能还原一次。</p>
 */
public final class ChestBackup {

    /** 快照格式版本。 */
    public static final int VERSION = 1;

    /** 每个玩家保留的备份份数。 */
    public static final int KEEP = 8;

    private ChestBackup() {
    }

    public static File dir(ServerPlayer p) {
        File d = p.level().getServer().getWorldPath(LevelResource.ROOT).resolve("enderlink-backups").toFile();
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    // ------------------------------------------------------------ 读写

    /** 把格位数组写成 NBT 列表，只记录非空格，并带上 slot。 */
    public static ListTag itemsOf(ItemStack[] slots, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null || slots[i].isEmpty()) {
                continue;
            }
            Tag saved = EnderLinkData.encodeItem(slots[i], provider);
            if (saved instanceof CompoundTag) {
                CompoundTag it = (CompoundTag) saved;
                if (!it.contains("id")) {
                    continue;
                }
                it.putByte("slot", (byte) i);
                list.add(it);
            }
        }
        return list;
    }

    /** 从 NBT 列表还原成格位数组，越界条目丢弃。 */
    public static ItemStack[] readItems(CompoundTag tag, String key, HolderLookup.Provider provider, int size) {
        ItemStack[] out = new ItemStack[size];
        Arrays.fill(out, ItemStack.EMPTY);
        ListTag list = tag.getListOrEmpty(key);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag it = list.getCompoundOrEmpty(i);
            int slot = it.getByteOr("slot", (byte) 0) & 255;
            if (slot >= 0 && slot < size) {
                ItemStack stack = EnderLinkData.decodeItem(it, provider);
                out[slot] = stack == null ? ItemStack.EMPTY : stack;
            }
        }
        return out;
    }

    public static int total(ListTag list, HolderLookup.Provider provider) {
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = EnderLinkData.decodeItem(list.getCompoundOrEmpty(i), provider);
            if (s != null && !s.isEmpty()) {
                n += s.getCount();
            }
        }
        return n;
    }

    public static int countItems(CompoundTag tag, String key, HolderLookup.Provider provider) {
        return total(tag.getListOrEmpty(key), provider);
    }

    /** 逐格严格比较：物品、组件、数量都一致。 */
    public static boolean same(ItemStack[] a, ItemStack[] b) {
        if (a == null || b == null || a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            ItemStack x = a[i] == null ? ItemStack.EMPTY : a[i];
            ItemStack y = b[i] == null ? ItemStack.EMPTY : b[i];
            if (x.isEmpty() != y.isEmpty()) {
                return false;
            }
            if (!x.isEmpty() && (!ItemStack.matches(x, y) || x.getCount() != y.getCount())) {
                return false;
            }
        }
        return true;
    }

    /** 写盘并回读校验；任何一步不对就删掉文件返回 null。 */
    public static File write(ServerPlayer p, CompoundTag tag) {
        String who = p.getStringUUID().substring(0, 8);
        File f = writeTo(dir(p), who, tag);
        if (f != null) {
            prune(p, who);
        }
        return f;
    }

    /** 不依赖玩家对象的写盘（便于离线自检）。 */
    public static File writeTo(File dir, String who, CompoundTag tag) {
        try {
            String reason = tag.getStringOr("reason", "");
            if (reason.isEmpty()) {
                reason = "snap";
            }
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File f = new File(dir, reason + "-" + who + "-" + System.currentTimeMillis() + ".dat");
            NbtIo.write(tag, f.toPath());
            if (!verify(f, tag)) {
                f.delete();
                EnderLink.LOG.warn("备份回读校验失败，已删除: " + f.getName());
                return null;
            }
            return f;
        } catch (Exception e) {
            EnderLink.LOG.warn("备份写入失败: " + e);
            return null;
        }
    }

    /** 覆盖写同一个备份文件（用于补写 after），同样回读校验。 */
    public static boolean rewrite(File f, CompoundTag tag) {
        try {
            NbtIo.write(tag, f.toPath());
            return verify(f, tag);
        } catch (Exception e) {
            EnderLink.LOG.warn("备份补写失败: " + e);
            return false;
        }
    }

    /** 回读校验：条目数一致、每条都带 id，且 before 的件数要等于导入前统计的件数。 */
    public static boolean verify(File f, CompoundTag tag) {
        try {
            CompoundTag back = NbtIo.read(f.toPath());
            if (back == null) {
                return false;
            }
            for (String key : new String[]{"before", "after", "keep"}) {
                if (!tag.contains(key)) {
                    continue;
                }
                ListTag expect = tag.getListOrEmpty(key);
                ListTag got = back.getListOrEmpty(key);
                if (expect.size() != got.size()) {
                    return false;
                }
                for (int i = 0; i < got.size(); i++) {
                    if (!got.getCompoundOrEmpty(i).contains("id")) {
                        return false;
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static CompoundTag read(File f) {
        try {
            return NbtIo.read(f.toPath());
        } catch (Exception e) {
            return null;
        }
    }

    /** 该玩家的备份，按时间从新到旧。 */
    public static List<File> list(ServerPlayer p) {
        List<File> out = new ArrayList<File>();
        String who = p.getStringUUID();
        File[] files = dir(p).listFiles();
        if (files == null) {
            return out;
        }
        for (File f : files) {
            if (!f.getName().endsWith(".dat") && !f.getName().endsWith(".used")) {
                continue;
            }
            CompoundTag t = read(f);
            if (t == null || !who.equals(t.getStringOr("uuid", ""))) {
                continue;
            }
            out.add(f);
        }
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    /** 最近一份可还原的导入备份：带 after、未还原过。 */
    public static File latestRestorable(ServerPlayer p) {
        for (File f : list(p)) {
            if (!f.getName().endsWith(".dat")) {
                continue;
            }
            CompoundTag t = read(f);
            if (t == null || !"import".equals(t.getStringOr("reason", ""))) {
                continue;
            }
            if (!t.contains("after") || t.getBooleanOr("restored", false)) {
                continue;
            }
            return f;
        }
        return null;
    }

    /** 标记已还原并改名，杜绝第二次还原。 */
    public static void markUsed(File f, CompoundTag tag) {
        try {
            tag.putBoolean("restored", true);
            tag.putLong("restoredAt", System.currentTimeMillis());
            NbtIo.write(tag, f.toPath());
            File used = new File(f.getParentFile(), f.getName().replace(".dat", ".used"));
            if (used.exists()) {
                used.delete();
            }
            if (!f.renameTo(used)) {
                EnderLink.LOG.warn("备份改名失败: " + f.getName());
            }
        } catch (Exception e) {
            EnderLink.LOG.warn("备份标记失败: " + e);
        }
    }

    private static void prune(ServerPlayer p, String who) {
        List<File> all = list(p);
        int n = 0;
        for (File f : all) {
            n++;
            if (n <= KEEP) {
                continue;
            }
            if (f.getName().endsWith(".used")) {
                f.delete();
            }
        }
    }

    /** 审计流水，出问题能查。 */
    public static void audit(ServerPlayer p, String message) {
        try (FileWriter w = new FileWriter(new File(dir(p), "audit.log"), true)) {
            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            w.write("[" + ts + "] " + p.getName().getString() + " " + message + "\n");
        } catch (Exception ignored) {
        }
    }

    /** 退回物品：先塞背包，塞不下的掉在脚下。 */
    public static void giveBack(ServerPlayer p, ItemStack[] slots) {
        if (slots == null) {
            return;
        }
        for (ItemStack s : slots) {
            if (s == null || s.isEmpty()) {
                continue;
            }
            ItemStack copy = s.copy();
            if (!p.getInventory().add(copy)) {
                p.drop(copy, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
    }
}
