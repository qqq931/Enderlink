package com.enderlink.client;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import com.enderlink.ContainerEnderLink;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

/**
 * 26.x 把 MenuScreens.register 收成私有、ScreenConstructor 收成私有嵌套接口，
 * 编译期看不见。这里用反射拿字段/接口，再用动态代理造一个界面工厂塞进去。
 */
public final class EnderLinkScreenHook {

    private EnderLinkScreenHook() {
    }

    public static void register(MenuType<ContainerEnderLink> type) {
        try {
            Class<?> ctorType = Class.forName("net.minecraft.client.gui.screens.MenuScreens$ScreenConstructor");
            Object factory = Proxy.newProxyInstance(
                    MenuScreens.class.getClassLoader(),
                    new Class<?>[]{ctorType},
                    new Handler());
            Method register = MenuScreens.class.getDeclaredMethod("register", MenuType.class, ctorType);
            register.setAccessible(true);
            register.invoke(null, type, factory);
        } catch (Throwable t) {
            System.err.println("[enderlink] 界面注册失败: " + t);
        }
    }

    /** 只接 create；其它（默认方法 fromPacket）交给接口自带的默认实现。 */
    private static final class Handler implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("create".equals(method.getName()) && args != null && args.length == 3) {
                return new ScreenChest((ContainerEnderLink) args[0], (Inventory) args[1], (Component) args[2]);
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            return null;
        }
    }
}
