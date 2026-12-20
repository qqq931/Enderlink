package com.enderlink.client;

import org.lwjgl.input.Keyboard;

import com.enderlink.CommonProxy;
import com.enderlink.ContainerEnderLink;
import com.enderlink.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    public static KeyBinding keyList;

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        ClientIdentity.load();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForge.EVENT_BUS.register(new HudNotice());
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new ChatLang());
        MinecraftForge.EVENT_BUS.register(this);
        keyList = new KeyBinding("key.enderlink.list", Keyboard.KEY_R, "key.categories.enderlink");
        ClientRegistry.registerKeyBinding(keyList);
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
    }

    /** R 键：直接开共享列表，不必先敲指令。 */
    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (keyList != null && keyList.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player != null && mc.currentScreen == null) {
                mc.displayGuiScreen(new GuiEnderLinkList());
            }
        }
    }

    @Override
    public void handleS2C(final int type, final NBTTagCompound data) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                switch (type) {
                    case 0:
                        ClientState.applySync(data);
                        break;
                    case 1:
                        ClientState.applyOpen(data);
                        NBTTagCompound d = new NBTTagCompound();
                        d.setString("owner", data.getString("owner"));
                        Net.action("openConfirm", d);
                        break;
                    case 2:
                        HudNotice.show(data.getString("item"));
                        break;
                    case 5:
                        openUi(data.getString("screen"));
                        break;
                    default:
                        break;
                }
            }
        });
    }

    private void openUi(String screen) {
        Minecraft mc = Minecraft.getMinecraft();
        if ("manage".equals(screen)) {
            mc.displayGuiScreen(new GuiEnderLinkManage(null));
        } else if ("config".equals(screen)) {
            mc.displayGuiScreen(new GuiEnderLinkConfig(null));
        } else if ("help".equals(screen)) {
            mc.displayGuiScreen(new GuiEnderLinkHelp());
        } else {
            mc.displayGuiScreen(new GuiEnderLinkList());
        }
    }

    @Override
    public Object createClientContainer(EntityPlayer player, IInventory dummy) {
        return ContainerEnderLink.clientSide(player, ClientState.openOwner, ClientState.openName,
                ClientState.openOwn, ClientState.openCanPut, ClientState.openBanned);
    }

    /**
     * 客户端开箱：必须自己造容器并挂到 openContainer 上。
     * 之前依赖 openContainer 已经是 ContainerEnderLink，结果这里返回 null，
     * 界面打不开、服务端格子同步打到 46 格的原版背包容器上直接抛异常，
     * 表现就是“箱子闪一下就消失”。
     */
    @Override
    public Object createChestGui(EntityPlayer player) {
        Container c = ContainerEnderLink.clientSide(player, ClientState.openOwner, ClientState.openName,
                ClientState.openOwn, ClientState.openCanPut, ClientState.openBanned);
        player.openContainer = c;
        return new GuiEnderLinkChest((ContainerEnderLink) c);
    }
}
