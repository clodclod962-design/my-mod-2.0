package my.mod.gui;

import my.mod.MyMod;
import my.mod.config.Config;
import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.EnumSetting;
import my.mod.module.setting.NumberSetting;
import my.mod.module.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClickGui extends Screen {
    private static final int COLOR_BG = 0xF0101016;
    private static final int COLOR_PANEL = 0xFF17171F;
    private static final int COLOR_PANEL_2 = 0xFF1D1D27;
    private static final int COLOR_ACCENT = 0xFF9B5CFF;
    private static final int COLOR_ACCENT_SOFT = 0xCC7B45D8;
    private static final int COLOR_MUTED = 0xFF9A9AA6;

    private static Category selectedCategory = Category.MOVEMENT;
    private static String search = "";
    private static int scroll;
    private static Module selectedModule;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<Module, Float> toggleAnim = new HashMap<>();
    private Module binding;
    private NumberSetting dragging;
    private int dragX;
    private int dragWidth;
    private final long openedAt = System.currentTimeMillis();
    private final Screen parent;

    public ClickGui(Screen parent) {
        super(Text.literal("MyMod 2.0"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x70000000);
        hits.clear();

        int margin = MathHelper.clamp(width / 12, 12, 32);
        int windowWidth = MathHelper.clamp(width - margin * 2, 320, 920);
        int windowHeight = MathHelper.clamp(height - margin * 2, 220, 620);
        int x = (width - windowWidth) / 2;
        int y = (height - windowHeight) / 2;

        float progress = MathHelper.clamp((System.currentTimeMillis() - openedAt) / 180f, 0f, 1f);
        float ease = 1f - (float) Math.pow(1f - progress, 3f);
        int dy = (int) ((1f - ease) * 16f);

        context.fill(x, y + dy, x + windowWidth, y + dy + windowHeight, COLOR_BG);
        context.fill(x, y + dy, x + windowWidth, y + dy + 46, 0xFF121219);
        context.fill(x, y + dy + 45, x + windowWidth, y + dy + 46, 0xFF2A2338);
        context.drawText(textRenderer, "MYMOD", x + 18, y + dy + 15, COLOR_ACCENT, false);
        context.drawText(textRenderer, "2.0", x + 18 + textRenderer.getWidth("MYMOD") + 5, y + dy + 15, 0xFFFFFFFF, false);
        context.drawText(textRenderer, "Search...", x + windowWidth - 176, y + dy + 16, COLOR_MUTED, false);
        context.fill(x + windowWidth - 220, y + dy + 10, x + windowWidth - 12, y + dy + 34, 0xFF20202B);
        String searchText = search.isEmpty() ? "" : search;
        context.drawText(textRenderer, searchText, x + windowWidth - 212, y + dy + 16, 0xFFEAEAF2, false);
        hits.add(new Hit(x + windowWidth - 220, y + dy + 10, x + windowWidth - 12, y + dy + 34, "search"));

        int navWidth = MathHelper.clamp(windowWidth / 5, 92, 128);
        int listWidth = MathHelper.clamp(windowWidth / 3, 170, 230);
        int contentX = x + navWidth;
        context.fill(x, y + dy + 46, x + navWidth, y + dy + windowHeight, 0xFF131319);
        context.fill(contentX, y + dy + 46, contentX + 1, y + dy + windowHeight, 0xFF292934);

        int catY = y + dy + 58;
        for (Category category : Category.values()) {
            boolean active = category == selectedCategory;
            boolean hover = mouseX >= x + 8 && mouseX < x + navWidth - 8 && mouseY >= catY && mouseY < catY + 28;
            if (active) context.fill(x + 8, catY, x + navWidth - 8, catY + 28, 0xFF282039);
            if (hover) context.fill(x + 8, catY, x + navWidth - 8, catY + 28, active ? 0xFF33284A : 0xFF1D1D25);
            if (active) context.fill(x + 8, catY + 4, x + 11, catY + 24, COLOR_ACCENT);
            context.drawText(textRenderer, category.getLabel().toUpperCase(Locale.ROOT), x + 18, catY + 9, active ? 0xFFF0E9FF : 0xFFB4B4BE, false);
            hits.add(new Hit(x + 8, catY, x + navWidth - 8, catY + 28, category));
            catY += 34;
        }

        int listX = contentX;
        int listY = y + dy + 46;
        int listH = windowHeight - 46;
        context.fill(listX, listY, listX + listWidth, listY + listH, COLOR_PANEL);

        List<Module> modules = new ArrayList<>();
        if (MyMod.MODULES != null) {
            for (Module module : MyMod.MODULES.getAll()) {
                if (!search.isEmpty() && !module.getName().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) continue;
                if (search.isEmpty() && module.getCategory() != selectedCategory) continue;
                modules.add(module);
            }
        }
        if (selectedModule == null || !modules.contains(selectedModule)) selectedModule = modules.isEmpty() ? null : modules.get(0);

        int rowY = listY + 10 + scroll;
        for (Module module : modules) {
            int rowBottom = rowY + 34;
            if (rowBottom >= listY && rowY < listY + listH) {
                boolean active = module == selectedModule;
                boolean hover = mouseX >= listX + 8 && mouseX < listX + listWidth - 8 && mouseY >= rowY && mouseY < rowBottom;
                if (active) context.fill(listX + 8, rowY, listX + listWidth - 8, rowBottom, 0xFF252230);
                else if (hover) context.fill(listX + 8, rowY, listX + listWidth - 8, rowBottom, 0xFF20202A);
                float target = module.isEnabled() ? 1f : 0f;
                float anim = toggleAnim.getOrDefault(module, target);
                anim += (target - anim) * 0.24f;
                toggleAnim.put(module, anim);
                int trackX = listX + listWidth - 44;
                context.fill(trackX, rowY + 12, trackX + 28, rowY + 24, 0xFF34343F);
                int knobX = (int) (trackX + 3 + anim * 14f);
                context.fill(trackX, rowY + 12, knobX + 11, rowY + 24, blend(0xFF34343F, COLOR_ACCENT, anim));
                context.fill(knobX, rowY + 12, knobX + 11, rowY + 24, module.isEnabled() ? 0xFFF0E9FF : 0xFFB5B5C0);
                context.drawText(textRenderer, module.getName(), listX + 18, rowY + 12, active ? 0xFFFFFFFF : 0xFFD3D3DC, false);
                hits.add(new Hit(listX + 8, rowY, listX + listWidth - 8, rowBottom, module));
            }
            rowY += 38;
        }

        int settingsX = listX + listWidth;
        int settingsW = windowWidth - navWidth - listWidth;
        context.fill(settingsX, listY, x + windowWidth, listY + listH, 0xFF17171F);
        if (selectedModule != null) {
            context.drawText(textRenderer, selectedModule.getName(), settingsX + 14, listY + 12, 0xFFF2F2F7, false);
            context.drawText(textRenderer, keyName(selectedModule.getKey()), settingsX + settingsW - 54, listY + 12,
                    binding == selectedModule ? COLOR_ACCENT : COLOR_MUTED, false);
            hits.add(new Hit(settingsX + settingsW - 62, listY + 6, settingsX + settingsW - 10, listY + 32, "bind:" + selectedModule.getName()));

            int settingY = listY + 42 - settingScroll(selectedModule);
            for (Setting<?> setting : selectedModule.getSettings()) {
                int height = 38;
                if (settingY + height >= listY + 34 && settingY < listY + listH - 8) drawSetting(context, setting, settingsX + 12, settingY,
                        settingsW - 24, height, mouseX, mouseY);
                settingY += height;
            }
        } else {
            String message = MyMod.MODULES_ERROR == null
                    ? "Modules are still loading"
                    : "Module initialization failed. Check latest.log";
            context.drawText(textRenderer, message, settingsX + 14, listY + 14, COLOR_MUTED, false);
        }
    }

    private void drawSetting(DrawContext context, Setting<?> setting, int x, int y, int width, int height, int mouseX, int mouseY) {
        context.fill(x, y, x + width, y + height - 4, 0xFF1D1D27);
        context.drawText(textRenderer, setting.getName(), x + 8, y + 6, 0xFFE0E0E8, false);

        if (setting instanceof BoolSetting bool) {
            int tx = x + width - 40;
            context.fill(tx, y + 8, tx + 30, y + 20, bool.get() ? COLOR_ACCENT_SOFT : 0xFF383842);
            context.fill(bool.get() ? tx + 20 : tx + 2, y + 9, bool.get() ? tx + 29 : tx + 11, y + 19, 0xFFF4F4FA);
            hits.add(new Hit(x, y, x + width, y + height - 4, setting));
        } else if (setting instanceof EnumSetting<?> mode) {
            String value = mode.display();
            context.fill(x + width - 86, y + 5, x + width - 8, y + 25, 0xFF292936);
            context.drawText(textRenderer, value, x + width - textRenderer.getWidth(value) - 13, y + 10, 0xFFCAB8FF, false);
            hits.add(new Hit(x, y, x + width, y + height - 4, setting));
        } else if (setting instanceof NumberSetting number) {
            int trackX = x + 8;
            int trackY = y + 28;
            int trackW = width - 16;
            double t = (number.get() - number.getMin()) / (number.getMax() - number.getMin());
            context.fill(trackX, trackY, trackX + trackW, trackY + 3, 0xFF3A3A45);
            context.fill(trackX, trackY, trackX + (int) (trackW * t), trackY + 3, COLOR_ACCENT);
            context.drawText(textRenderer, number.display(), x + width - textRenderer.getWidth(number.display()) - 8, y + 6, COLOR_MUTED, false);
            hits.add(new Hit(trackX, trackY - 6, trackX + trackW, trackY + 8, setting));
        }
    }

    private int settingScroll(Module module) {
        return 0;
    }

    private static int blend(int first, int second, float amount) {
        amount = MathHelper.clamp(amount, 0f, 1f);
        int ar = (first >> 16) & 255, ag = (first >> 8) & 255, ab = first & 255;
        int br = (second >> 16) & 255, bg = (second >> 8) & 255, bb = second & 255;
        int r = (int) (ar + (br - ar) * amount);
        int g = (int) (ag + (bg - ag) * amount);
        int b = (int) (ab + (bb - ab) * amount);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Hit hit : hits) {
            if (!hit.in(mouseX, mouseY)) continue;
            Object target = hit.target();
            if (target instanceof Category category) selectedCategory = category;
            else if (target instanceof Module module) {
                if (button == 0) module.toggle();
                else if (button == 2) binding = module;
                selectedModule = module;
            } else if (target instanceof BoolSetting bool) {
                if (button == 0) bool.toggle();
            } else if (target instanceof EnumSetting<?> mode) {
                if (button == 0) mode.next();
            } else if (target instanceof NumberSetting number) {
                if (button == 0) {
                    dragging = number;
                    dragX = hit.x1;
                    dragWidth = hit.x2 - hit.x1;
                    updateDrag(mouseX);
                }
            } else if (target instanceof String value) {
                if (value.startsWith("bind:") && selectedModule != null) binding = selectedModule;
            }
            Config.save();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateDrag(double mouseX) {
        if (dragging == null) return;
        double t = MathHelper.clamp((mouseX - dragX) / Math.max(1, dragWidth), 0d, 1d);
        dragging.set(dragging.getMin() + t * (dragging.getMax() - dragging.getMin()));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging != null) {
            updateDrag(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) {
            dragging = null;
            Config.save();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scroll = MathHelper.clamp(scroll + (int) (amount * 24), -2400, 0);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding != null) return true;
        if (Character.isLetterOrDigit(chr) || chr == ' ') {
            if (search.length() < 32) search += chr;
            scroll = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding != null) {
            binding.setKey(keyCode == GLFW.GLFW_KEY_ESCAPE ? 0 : keyCode);
            binding = null;
            Config.save();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        if (keyCode == MyMod.GUI_KEY || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
        super.removed();
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    private static String keyName(int key) {
        if (key <= 0) return "NONE";
        return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
    }

    private record Hit(int x1, int y1, int x2, int y2, Object target) {
        boolean in(double x, double y) {
            return x >= x1 && x < x2 && y >= y1 && y < y2;
        }
    }
}
