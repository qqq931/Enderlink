package com.enderlink.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.DrawContext;

import com.enderlink.net.Net;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.text.Text;

/** 所有面板的基础：自适应尺寸、开屏动画、轻量按钮与行点击。 */
public abstract class ScreenBase extends Screen {

    protected final Screen parent;
    protected final long openedAt = System.currentTimeMillis();
    protected int px;
    protected int py;
    protected int pw;
    protected int ph;
    protected final List<Btn> buttons = new ArrayList<Btn>();

    protected ScreenBase(Screen parent, String titleKey) {
        super(Text.literal("EnderLink"));
        this.parent = parent;
        this.titleKey = titleKey;
    }

    protected final String titleKey;

    /** 一行的可点击区域。 */
    protected static final class Row {
        final int x;
        final int y;
        final int w;
        final int h;
        final Runnable action;

        Row(int x, int y, int w, int h, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.action = action;
        }

        boolean hit(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    protected final List<Row> rows = new ArrayList<Row>();

    protected static final class Btn {
        final int x;
        final int y;
        final int w;
        final int h;
        final String label;
        final Runnable action;
        int color = ElUi.PANEL_ALT;

        Btn(int x, int y, int w, int h, String label, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.action = action;
        }

        boolean hit(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    protected Btn button(int x, int y, int w, int h, String label, Runnable action) {
        Btn b = new Btn(x, y, w, h, label, action);
        buttons.add(b);
        return b;
    }

    protected void row(int x, int y, int w, int h, Runnable action) {
        rows.add(new Row(x, y, w, h, action));
    }

    /** 标题文字：带参数的标题可以在子类里换成带值的版本。 */
    protected String titleText() {
        return Tr.s(titleKey);
    }

    @Override
    public void init() {
        buttons.clear();
        rows.clear();
        pw = Math.min(this.width - 24, 336);
        ph = Math.min(this.height - 24, 216);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        layout();
    }

    /** 底部按钮行的 y，所有界面统一。 */
    protected int footerY() {
        return py + ph - 36;
    }

    /** 子类按面板大小排布内容。 */
    protected abstract void layout();

    protected float openProgress() {
        return ElUi.progress(openedAt, 220);
    }

    @Override
    public void render(DrawContext ms, int mouseX, int mouseY, float partialTicks) {
        // 1.21.11 起背景（含模糊）由 Screen.renderWithTooltip 统一画，子类再调一次会触发 "Can only blur once per frame"
        float t = openProgress();
        int x = px;
        int y = py + (int) ((1f - t) * 10f);
        ElUi.shadow(ms, x, y, pw, ph);
        ElUi.panel(ms, x, y, pw, ph, 0xFF141A22);
        ElUi.accentLine(ms, x, y, pw, t);
        ElUi.text(ms, titleText(), x + 12, y + 10, ElUi.TEXT);
        drawContent(ms, x, y, mouseX, mouseY);
        for (Btn b : buttons) {
            boolean hot = b.hit(mouseX, mouseY);
            int fill = hot ? ElUi.mix(b.color, ElUi.ACCENT, 0.18f) : b.color;
            ElUi.panel(ms, b.x, b.y, b.w, b.h, fill);
            if (hot) {
                ElUi.frame(ms, b.x, b.y, b.x + b.w, b.y + b.h, ElUi.ACCENT);
            }
            ElUi.centered(ms, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, hot ? ElUi.TEXT : ElUi.TEXT_DIM);
        }
        ElUi.text(ms, Tr.s("el.ui.hint"), px + 12, py + ph - 12, ElUi.TEXT_DIM);
    }

    protected abstract void drawContent(DrawContext ms, int x, int y, int mouseX, int mouseY);

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        for (Btn b : buttons) {
            if (b.hit(mx, my)) {
                ElUi.click();
                b.action.run();
                return true;
            }
        }
        for (Row r : rows) {
            if (r.hit(mx, my)) {
                ElUi.click();
                r.action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }

    protected void action(String act, NbtCompound data) {
        Net.action(act, data == null ? new NbtCompound() : data);
    }

    protected static NbtCompound tag(String key, String value) {
        NbtCompound t = new NbtCompound();
        t.putString(key, value);
        return t;
    }

    /** 让子类也能用编译期常量。 */
    protected static Text text(String s) {
        return Text.literal(s);
    }


}
