package com.enderlink;

import java.util.UUID;

import com.enderlink.data.EnderLinkData;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** 容器类型注册。 */
public final class ModContainers {

    public static final DeferredRegister<ContainerType<?>> CONTAINERS =
            DeferredRegister.create(ForgeRegistries.CONTAINERS, EnderLink.MODID);

    public static final RegistryObject<ContainerType<ContainerEnderLink>> CHEST = CONTAINERS.register("chest",
            () -> IForgeContainerType.create((windowId, inv, data) -> {
                UUID owner = data.readUUID();
                String name = data.readUtf(64);
                boolean own = data.readBoolean();
                return ContainerEnderLink.clientSide(windowId, inv, owner, name, own);
            }));

    private ModContainers() {
    }

    /** 直接操作存档数据的箱子库存，任何修改立即写回。 */
    public static class ServerInv extends net.minecraft.inventory.Inventory {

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
