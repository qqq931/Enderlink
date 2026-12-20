import java.io.File;

import com.enderlink.data.ChestBackup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * 离线自检（纯 NBT 层，不需要启动 Forge）。
 * <p>只验证这次事故里真正出问题的那一段：快照到底有没有落盘、回读能不能认出结构、坏的快照会不会被拦下。</p>
 * <p>涉及 ItemStack 编解码的部分要在游戏里验，这里不碰。</p>
 */
public final class Smoke {

    private static int checks = 0;

    public static void main(String[] args) throws Exception {
        Item[] src = {
                item("minecraft:gold_ingot", 64, 0),
                item("minecraft:dragon_egg", 1, 13),
                item("minecraft:netherite_pickaxe", 1, 26),
        };
        ListTag list = new ListTag();
        for (Item i : src) {
            list.add(i.tag);
        }

        CompoundTag tag = new CompoundTag();
        tag.putInt("version", ChestBackup.VERSION);
        tag.putString("reason", "import");
        tag.putString("uuid", "00000000-0000-0000-0000-000000000000");
        tag.putLong("time", System.currentTimeMillis());
        tag.putInt("expected", 66);
        tag.put("before", list);
        tag.put("keep", new ListTag());

        File dir = new File("smoketest/out");
        deltree(dir);
        File f = ChestBackup.writeTo(dir, "00000000", tag);
        check(f != null && f.isFile() && f.length() > 0, "写盘失败或文件为空");
        System.out.println("    备份 " + f.getName() + "  " + f.length() + " B");

        CompoundTag back = ChestBackup.read(f);
        check(back != null, "回读为 null");
        check("import".equals(back.getString("reason")), "reason 丢了");
        check(back.getLong("time") == tag.getLong("time"), "time 丢了");
        ListTag got = back.getList("before", 10);
        check(got.size() == 3, "回读条数应为 3，实际 " + got.size());
        check("minecraft:gold_ingot".equals(got.getCompound(0).getString("id")), "第 1 条 id 不对");
        check(got.getCompound(0).getInt("count") == 64, "第 1 条数量不对");
        check((got.getCompound(1).getByte("slot") & 255) == 13, "第 2 条 slot 不对");
        check("minecraft:netherite_pickaxe".equals(got.getCompound(2).getString("id")), "第 3 条 id 不对");

        // 坏快照必须被拦下：条目丢了 id
        CompoundTag bad = tag.copy();
        ListTag broken = new ListTag();
        broken.add(new CompoundTag());
        bad.put("before", broken);
        check(ChestBackup.writeTo(dir, "00000000", bad) == null, "缺 id 的快照竟然通过了校验");

        // 磁盘内容和手里的快照对不上时，verify 必须报错
        CompoundTag fewer = tag.copy();
        ListTag l2 = new ListTag();
        l2.add(src[0].tag.copy());
        l2.add(src[1].tag.copy());
        fewer.put("before", l2);
        check(!ChestBackup.verify(f, fewer), "verify 没发现条目数不一致");

        System.out.println("ALL PASS (" + checks + " checks)");
    }

    private static final class Item {
        final CompoundTag tag;

        Item(CompoundTag tag) {
            this.tag = tag;
        }
    }

    private static Item item(String id, int count, int slot) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putInt("count", count);
        t.putByte("slot", (byte) slot);
        return new Item(t);
    }

    private static void deltree(File f) {
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) {
                k.delete();
            }
        }
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) {
            System.out.println("FAIL: " + message);
            System.exit(1);
        }
    }
}
