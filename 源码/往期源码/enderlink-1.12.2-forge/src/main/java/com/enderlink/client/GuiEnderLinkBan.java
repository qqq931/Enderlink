package com.enderlink.client;

import java.util.ArrayList;
import java.util.List;

import com.enderlink.net.Net;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/** 禁取设置：直接点箱子里的物品或自己背包里的物品就能禁/解禁。 */
public class GuiEnderLinkBan extends GuiEnderLinkBase {

    private final GuiScreen parent;
    private final String target;
    private final List<ItemStack> chestStacks;
    private final List<ItemStack> invStacks = new ArrayList<>();

    private int tab = 0;
    private int page = 0;
    private static final int COLS = 9;
    private static final int CELL = 18;

    public GuiEnderLinkBan(GuiScreen parent, String target, List<ItemStack> chestStacks) {
        this.parent = parent;
        this.target = target;
        this.chestStacks = chestStacks == null ? new ArrayList<ItemStack>() : chestStacks;
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getMinecraft();
        if (minecraft != null && minecraft.player != null) {
            for (int i = 0; i < minecraft.player.inventory.getSizeInventory(); i++) {
                invStacks.add(minecraft.player.inventory.getStackInSlot(i));
            }
        }
    }

    private ClientState.Share share() {
        for (ClientState.Share s : ClientState.MINE) {
            if (s.name != null && s.name.equalsIgnoreCase(target)) {
                return s;
            }
        }
        return null;
    }

    private List<ItemStack> current() {
        return tab == 0 ? chestStacks : invStacks;
    }

    @Override
    protected void rebuild() {
        clearAll();
        title = Tr.s("el.ui.ban.title", target);
        subtitle = Tr.s("el.ui.ban.sub");

        int headerY = py + 36;
        add(new ElBtn(px + 12, headerY, 62, 15, Tr.s("el.ui.ban.tab.chest")).asToggle(tab == 0), new Runnable() {
            @Override
            public void run() {
                tab = 0;
                page = 0;
                initGui();
            }
        });
        add(new ElBtn(px + 78, headerY, 62, 15, Tr.s("el.ui.ban.tab.inv")).asToggle(tab == 1), new Runnable() {
            @Override
            public void run() {
                tab = 1;
                page = 0;
                initGui();
            }
        });

        List<ItemStack> items = current();
        int perPage = COLS * 3;
        int pages = Math.max(1, (items.size() + perPage - 1) / perPage);
        if (page >= pages) {
            page = pages - 1;
        }
        if (page < 0) {
            page = 0;
        }
        final int start = page * perPage;
        int gridX = px + 12;
        int gridY = headerY + 22;

        for (int i = 0; i < perPage && start + i < items.size(); i++) {
            final ItemStack stack = items.get(start + i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            final String key = stack.getItem().getRegistryName().toString();
            final int col = i % COLS;
            final int row = i / COLS;
            hot(gridX + col * CELL, gridY + row * CELL, CELL - 1, CELL - 1, new Runnable() {
                @Override
                public void run() {
                    ClientState.Share s = share();
                    boolean banned = s != null && s.bannedKeys.contains(key);
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("name", target);
                    d.setString("item", key);
                    Net.action(banned ? "unban" : "ban", d);
                    if (s != null) {
                        if (banned) {
                            s.bannedKeys.remove(key);
                        } else {
                            s.bannedKeys.add(key);
                        }
                        s.banned = s.bannedKeys.size();
                    }
                }
            });
        }

        int barY = py + ph - 24;
        add(new ElBtn(px + 12, barY, 66, 18, Tr.s("el.btn.back")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(parent);
            }
        });
        if (pages > 1) {
            add(new ElBtn(px + pw - 60, barY, 16, 18, "<"), new Runnable() {
                @Override
                public void run() {
                    page = Math.max(0, page - 1);
                    initGui();
                }
            });
            add(new ElBtn(px + pw - 40, barY, 16, 18, ">"), new Runnable() {
                @Override
                public void run() {
                    page = Math.min(pages - 1, page + 1);
                    initGui();
                }
            });
        }
    }

    @Override
    protected void drawContent(int mouseX, int mouseY) {
        ClientState.Share s = share();
        int headerY = py + 36;
        int gridX = px + 12;
        int gridY = headerY + 22;

        RenderHelper.enableGUIStandardItemLighting();
        List<ItemStack> items = current();
        int perPage = COLS * 3;
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < items.size(); i++) {
            ItemStack stack = items.get(start + i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            int col = i % COLS;
            int row = i / COLS;
            int x = gridX + col * CELL;
            int y = gridY + row * CELL;
            boolean banned = s != null && s.bannedKeys.contains(stack.getItem().getRegistryName().toString());

            ElUi.rect(x, y, CELL - 1, CELL - 1, banned ? 0x66FF5555 : 0x44101318);
            ElUi.outline(x, y, CELL - 1, CELL - 1, banned ? ElUi.DANGER : ElUi.PANEL_EDGE);
            itemRender.renderItemAndEffectIntoGUI(stack, x, y);
            itemRender.renderItemOverlayIntoGUI(fontRenderer, stack, x, y, null);
            if (banned) {
                ElUi.rect(x, y, CELL - 1, CELL - 1, 0x55FF0000);
                ElUi.text("x", x + 11, y + 9, ElUi.DANGER);
            }
        }
        RenderHelper.disableStandardItemLighting();

        if (items.isEmpty()) {
            ElUi.textCenter(Tr.s("el.ui.ban.empty"), px + pw / 2, gridY + 20, ElUi.TEXT_DIM);
        }

        int total = s == null ? 0 : s.bannedKeys.size();
        ElUi.text(Tr.s("el.ui.ban.count", total), px + 12, py + ph - 12, ElUi.TEXT_DIM);
        ElUi.text(Tr.s("el.ui.ban.hint"), px + 84, py + ph - 12, 0xFF6B7280);
    }
}
