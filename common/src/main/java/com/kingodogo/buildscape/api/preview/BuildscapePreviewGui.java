package com.kingodogo.buildscape.api.preview;

import com.kingodogo.buildscape.client.screen.BuildersPouchScreen;
import com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Locale;

/**
 * Live composite GUI preview hook for Buildscape screens so documentation/UI mods
 * render the full assembled screen (background + tabs + title banner + filter/modifier buttons)
 * instead of a bare background PNG.
 */
public final class BuildscapePreviewGui {

    public interface Handle {
        int width();
        int height();
        void render(GuiGraphicsExtractor g, int x, int y);
    }

    private static final int WORKBENCH_TAB_OVERHANG = 11;

    private BuildscapePreviewGui() {}

    public static Handle create(String id) {
        if (id == null || id.isBlank()) return null;
        String lower = id.toLowerCase(Locale.ROOT);
        if (lower.contains("builders_workbench") || lower.contains("color_builder") || lower.contains("gradient_builder")) {
            int tab = lower.contains("gradient") ? 1 : 0;
            int w = tab == 0 ? BuildersWorkbenchScreen.COLOR_WIDTH : BuildersWorkbenchScreen.GRADIENT_WIDTH;
            int h = BuildersWorkbenchScreen.GUI_HEIGHT + WORKBENCH_TAB_OVERHANG;
            return new Handle() {
                @Override public int width() { return w; }
                @Override public int height() { return h; }
                @Override public void render(GuiGraphicsExtractor g, int x, int y) {
                    BuildersWorkbenchScreen.renderStaticPreview(g, tab, x, y + WORKBENCH_TAB_OVERHANG);
                }
            };
        }
        if (lower.contains("builders_pouch")) {
            return new Handle() {
                @Override public int width() { return BuildersPouchScreen.GUI_WIDTH; }
                @Override public int height() { return BuildersPouchScreen.GUI_HEIGHT; }
                @Override public void render(GuiGraphicsExtractor g, int x, int y) {
                    BuildersPouchScreen.renderStaticPreview(g, x, y);
                }
            };
        }
        return null;
    }
}
