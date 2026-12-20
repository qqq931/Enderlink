package net.minecraft.screen;

import java.lang.reflect.Constructor;

import com.enderlink.HandlerFactory;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

/**
 * 1.16 的 ScreenHandlerType 构造器是 private，工厂接口是包内可见，
 * 这里借同包位置 + 反射构造，避免为此引入 mixin。
 */
public final class EnderLinkContainers {

    private EnderLinkContainers() {
    }

    public static <T extends ScreenHandler> ScreenHandlerType<T> register(String id, final HandlerFactory<T> ours) {
        ScreenHandlerType.Factory<T> factory = new ScreenHandlerType.Factory<T>() {
            @Override
            public T create(int syncId, PlayerInventory inventory) {
                return ours.create(syncId, inventory);
            }
        };
        try {
            Constructor<ScreenHandlerType> ctor = ScreenHandlerType.class
                    .getDeclaredConstructor(ScreenHandlerType.Factory.class);
            ctor.setAccessible(true);
            @SuppressWarnings("unchecked")
            ScreenHandlerType<T> type = (ScreenHandlerType<T>) ctor.newInstance(factory);
            return Registry.register(Registry.SCREEN_HANDLER, new Identifier(id), type);
        } catch (Exception e) {
            throw new RuntimeException("EnderLink: 无法注册界面容器类型 " + id, e);
        }
    }
}
