package com.enderlink.data;

import com.mojang.serialization.DynamicOps;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;

/**
 * 1.21.11 起物品只能用 Codec 走注册表序列化，这里把查询器收在一处，
 * 免得每个读写点都自己拼 RegistryOps。
 */
public final class ElNbt {

    private static RegistryWrapper.WrapperLookup lookup;

    private ElNbt() {
    }

    public static void bind(MinecraftServer server) {
        if (server != null) {
            lookup = server.getRegistryManager();
        }
    }

    public static void bind(RegistryWrapper.WrapperLookup l) {
        if (l != null) {
            lookup = l;
        }
    }

    public static RegistryWrapper.WrapperLookup lookup() {
        return lookup;
    }

    private static DynamicOps<NbtElement> ops() {
        return RegistryOps.of(NbtOps.INSTANCE, lookup);
    }

    /** 物品 → NBT，编码不出来就返回空 compound（调用方当作没东西）。 */
    public static NbtCompound encode(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new NbtCompound();
        }
        NbtElement e = ItemStack.CODEC.encodeStart(ops(), stack).result().orElse(null);
        return e instanceof NbtCompound c ? c : new NbtCompound();
    }

    /** NBT → 物品，读不出来就是空栈，不会抛异常。 */
    public static ItemStack decode(NbtCompound tag) {
        if (tag == null || tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return ItemStack.CODEC.parse(ops(), tag).result().orElse(ItemStack.EMPTY);
    }
}
