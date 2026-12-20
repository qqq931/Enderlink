package com.enderlink;

import com.enderlink.data.EnderLinkData;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

/** 容器类型注册（Fabric 用原版注册表）。 */
public final class ModContainers {

    public static ScreenHandlerType<ContainerEnderLink> CHEST;

    private ModContainers() {
    }

    public static void register() {
        // 1.21 把构造器收成了私有，靠 accesswidener 打开，写法与旧版一致
        CHEST = Registry.register(Registries.SCREEN_HANDLER,
                Identifier.of(EnderLink.MODID, "chest"),
                new ScreenHandlerType<>(ContainerEnderLink::client, FeatureSet.empty()));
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
