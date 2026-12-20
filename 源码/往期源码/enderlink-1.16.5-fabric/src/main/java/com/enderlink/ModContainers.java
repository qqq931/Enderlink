package com.enderlink;

import com.enderlink.data.EnderLinkData;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandlerType;

/** 容器类型注册（Fabric 用原版注册表）。 */
public final class ModContainers {

    public static ScreenHandlerType<ContainerEnderLink> CHEST;

    private ModContainers() {
    }

    public static void register() {
        CHEST = net.minecraft.screen.EnderLinkContainers.register(EnderLink.MODID + ":chest", ContainerEnderLink::client);
    }

    /** 直接操作存档数据的箱子库存，任何修改立即写回。 */
    public static class ServerInv extends net.minecraft.inventory.SimpleInventory {

        private final EnderLinkData.Chest data;
        /** 构造期间正在灌数据，此时不能回写，否则会把还没复制的格子写成空。 */
        private boolean loading;

        public ServerInv(EnderLinkData.Chest data) {
            super(27);
            this.data = data;
            this.loading = true;
            for (int i = 0; i < 27; i++) {
                this.setStack(i, data.slots[i].copy());
            }
            this.loading = false;
        }

        @Override
        public void markDirty() {
            super.markDirty();
            if (loading) {
                return;
            }
            for (int i = 0; i < 27; i++) {
                ItemStack stack = this.getStack(i);
                data.slots[i] = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            }
            data.markChanged();
        }
    }
}
