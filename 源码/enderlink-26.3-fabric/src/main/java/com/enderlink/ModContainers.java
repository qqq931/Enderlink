package com.enderlink;

import java.util.UUID;

import com.enderlink.data.EnderLinkData;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** 容器类型注册（Fabric 用原版注册表 + 带数据的 MenuType）。 */
public final class ModContainers {

    public static MenuType<ContainerEnderLink> CHEST;

    private ModContainers() {
    }

    /** 打开界面时随包带给客户端的数据：这是谁的箱子。 */
    public record OpenData(UUID owner, String name, boolean own) {

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, OpenData::owner,
                ByteBufCodecs.STRING_UTF8, OpenData::name,
                ByteBufCodecs.BOOL, OpenData::own,
                OpenData::new);
    }

    public static void register() {
        final MenuType<ContainerEnderLink> type = new ExtendedMenuType<ContainerEnderLink, OpenData>(
                (id, inv, data) -> data == null
                        ? ContainerEnderLink.clientSide(id, inv, new UUID(0L, 0L), "", false)
                        : ContainerEnderLink.clientSide(id, inv, data.owner(), data.name(), data.own()),
                OpenData.STREAM_CODEC);
        Registry.register(BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(EnderLink.MODID, "chest"), type);
        CHEST = type;
    }

    /** 直接操作存档数据的箱子库存，任何修改立即写回。 */
    public static class ServerInv extends net.minecraft.world.SimpleContainer {

        private final EnderLinkData.Chest data;
        /** 构造期间正在灌数据，此时不能回写，否则会把还没复制的格子写成空。 */
        private boolean loading;

        public ServerInv(EnderLinkData.Chest data) {
            super(27);
            this.data = data;
            this.loading = true;
            for (int i = 0; i < 27; i++) {
                this.setItem(i, data.slots[i].copy());
            }
            this.loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading) {
                return;
            }
            for (int i = 0; i < 27; i++) {
                ItemStack stack = this.getItem(i);
                data.slots[i] = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            }
            data.markChanged();
        }
    }
}
