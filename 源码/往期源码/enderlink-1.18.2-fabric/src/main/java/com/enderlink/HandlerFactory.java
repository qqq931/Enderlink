package com.enderlink;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;

/** 容器工厂的最小接口，绕开原版包内可见的 Factory。 */
public interface HandlerFactory<T extends ScreenHandler> {

    T create(int syncId, PlayerInventory inventory);
}
