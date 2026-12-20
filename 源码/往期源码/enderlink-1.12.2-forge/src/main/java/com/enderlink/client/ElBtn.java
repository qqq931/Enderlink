package com.enderlink.client;

/** 自绘按钮：悬停渐亮，禁用变灰，尺寸随布局自适应。 */
public class ElBtn {

    public int x;
    public int y;
    public int w;
    public int h;
    public String label;
    public boolean enabled = true;
    public boolean on = false;
    public boolean toggle = false;
    public int accent = ElUi.ACCENT;

    private float hover = 0f;
    private long lastUpdate = System.currentTimeMillis();

    public ElBtn(int x, int y, int w, int h, String label) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.label = label;
    }

    public ElBtn accent(int color) {
        this.accent = color;
        return this;
    }

    public ElBtn asToggle(boolean state) {
        this.toggle = true;
        this.on = state;
        return this;
    }

    public boolean contains(int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void update(int mx, int my) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.2f, (now - lastUpdate) / 1000f);
        lastUpdate = now;
        boolean over = enabled && contains(mx, my);
        float target = over ? 1f : 0f;
        hover += (target - hover) * Math.min(1f, dt * 12f);
    }

    public boolean clicked(int mx, int my) {
        return enabled && contains(mx, my);
    }

    public void draw() {
        int base = ElUi.CARD;
        int over = ElUi.CARD_HOVER;
        int bg = blend(base, over, hover);
        ElUi.rect(x, y, w, h, bg);
        if (toggle && on) {
            ElUi.rect(x, y, 3, h, accent);
        } else if (hover > 0.05f) {
            ElUi.rect(x, y, 3, h, blend(ElUi.PANEL_EDGE, accent, hover));
        }
        ElUi.outline(x, y, w, h, enabled ? blend(ElUi.PANEL_EDGE, accent, hover * 0.7f) : 0xFF22252C);
        String text = label;
        int max = w - 10;
        if (ElUi.textWidth(text) > max) {
            text = ElUi.ellipsis(text, max);
        }
        int color = enabled ? ElUi.TEXT : 0xFF5C6270;
        ElUi.text(text, x + (w - ElUi.textWidth(text)) / 2, y + (h - 8) / 2, color);
        if (toggle) {
            String state = on ? "ON" : "OFF";
            ElUi.text(state, x + w - 6 - ElUi.textWidth(state), y + 2, on ? accent : 0xFF5C6270);
        }
    }

    private static int blend(int a, int b, float t) {
        int aa = (a >> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int ca = (int) (aa + (ba - aa) * t);
        int cr = (int) (ar + (br - ar) * t);
        int cg = (int) (ag + (bg - ag) * t);
        int cb = (int) (ab + (bb - ab) * t);
        return (ca << 24) | (cr << 16) | (cg << 8) | cb;
    }
}
