package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.menu.ModMenuTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
public final class GuiProvider {
    private GuiProvider() {}

    /**
     * Resolves the graphics context to PoseStack in 26.x.
     */
    public static PoseStack toPoseStack(Object poseStackOrGraphics) {
        if (poseStackOrGraphics instanceof PoseStack ps) {
            return ps;
        }
        return null;
    }

    public interface Registrar {
        void registerWorkbench();
        void registerPouch();
    }
    private static Registrar registrar;
    private static boolean registered;
    private static net.minecraft.client.input.KeyEvent activeKeyEvent;

    public static net.minecraft.client.input.KeyEvent activeKeyEvent() {
        return activeKeyEvent;
    }

    private static int toLegacyMouseButton(int sdlButton) {
        if (sdlButton == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return 0;
        if (sdlButton == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) return 1;
        if (sdlButton == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE) return 2;
        return sdlButton;
    }

    public static void registerMenuScreens(Registrar target) {
        registrar = java.util.Objects.requireNonNull(target);
        registerMenuScreens();
    }

    public static void registerMenuScreens() {
        if (registered) return;
        java.util.Objects.requireNonNull(registrar, "Menu screens must be registered through the loader hook");
        registrar.registerWorkbench();
        registrar.registerPouch();
        registered = true;
    }

    public static net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<com.kingodogo.buildscape.menu.BuildersWorkbenchMenu> createWorkbenchScreen(
            com.kingodogo.buildscape.menu.BuildersWorkbenchMenu menu,
            net.minecraft.world.entity.player.Inventory inventory,
            net.minecraft.network.chat.Component title) {
        com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen delegate =
                new com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen(menu, inventory, title);
        return new net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<com.kingodogo.buildscape.menu.BuildersWorkbenchMenu>(
                                menu, inventory, title,
                                com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen.GRADIENT_WIDTH,
                                com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen.GUI_HEIGHT) {
                            // Keep slots and the delegate at one origin across tabs; the gradient background grows right.
                            private int delegateLeft() {
                                return this.leftPos;
                            }

                            @Override
                            protected void init() {
                                super.init();
                                this.titleLabelX = -9999;
                                this.titleLabelY = -9999;
                                this.inventoryLabelX = -9999;
                                this.inventoryLabelY = -9999;
                                this.leftPos = (this.width - com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen.COLOR_WIDTH) / 2;
                                delegate.init(delegateLeft(), this.topPos, this.width, this.height);
                            }

                            @Override
                            protected void extractLabels(net.minecraft.client.gui.GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
                            }

                            @Override
                            protected void containerTick() {
                                super.containerTick();
                                delegate.containerTick();
                            }

                            @Override
                            public void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor extractor,
                                                        int mouseX, int mouseY, float partialTick) {
                                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor,
                                        () -> delegate.renderBg(extractor, partialTick, mouseX, mouseY, delegateLeft(), this.topPos));
                                super.extractContents(extractor, mouseX, mouseY, partialTick);
                                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor,
                                        () -> delegate.renderRerollControls(extractor, mouseX, mouseY, delegateLeft(), this.topPos));
                            }

                            @Override
                            protected void extractTooltip(net.minecraft.client.gui.GuiGraphicsExtractor extractor,
                                                          int mouseX, int mouseY) {
                                if (!delegate.renderCustomTooltip(extractor, mouseX, mouseY, delegateLeft(), this.topPos)) {
                                    super.extractTooltip(extractor, mouseX, mouseY);
                                }
                            }

                            @Override
                            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
                                if (delegate.mouseClicked(event.x(), event.y(), toLegacyMouseButton(event.button()), delegateLeft(), this.topPos)) {
                                    return true;
                                }
                                return super.mouseClicked(event, doubleClick);
                            }

                            @Override
                            protected boolean hasClickedOutside(double mouseX, double mouseY, int leftPos, int topPos) {
                                if (delegate.isInsideGui(mouseX, mouseY, delegateLeft(), this.topPos)) {
                                    return false;
                                }
                                return super.hasClickedOutside(mouseX, mouseY, leftPos, topPos);
                            }
                        };
    }

    public static net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<com.kingodogo.buildscape.menu.BuildersPouchMenu> createPouchScreen(
            com.kingodogo.buildscape.menu.BuildersPouchMenu menu,
            net.minecraft.world.entity.player.Inventory inventory,
            net.minecraft.network.chat.Component title) {
        com.kingodogo.buildscape.client.screen.BuildersPouchScreen delegate =
                new com.kingodogo.buildscape.client.screen.BuildersPouchScreen(menu, inventory, title);
        return new net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<com.kingodogo.buildscape.menu.BuildersPouchMenu>(
                                menu, inventory, title,
                                com.kingodogo.buildscape.client.screen.BuildersPouchScreen.GUI_WIDTH,
                                com.kingodogo.buildscape.client.screen.BuildersPouchScreen.GUI_HEIGHT) {
                            @Override
                            protected void init() {
                                super.init();
                                this.titleLabelX = -9999;
                                this.titleLabelY = -9999;
                                this.inventoryLabelX = -9999;
                                this.inventoryLabelY = -9999;
                            }

                            @Override
                            protected void extractLabels(net.minecraft.client.gui.GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
                            }

                            @Override
                            public void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor extractor,
                                                        int mouseX, int mouseY, float partialTick) {
                                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor,
                                        () -> delegate.renderBg(extractor, partialTick, mouseX, mouseY, this.leftPos, this.topPos));
                                super.extractContents(extractor, mouseX, mouseY, partialTick);
                            }
                        };
    }

    public static Screen wrapScreen(net.minecraft.network.chat.Component title, Screen parent, com.kingodogo.buildscape.client.screen.IScreenDelegate delegate) {
        Screen screen = new Screen(title) {
            @Override
            protected void init() {
                super.init();
                if (this.minecraft != null) {
                    this.minecraft.textInputManager().startTextInput(this);
                }
                delegate.init(this.minecraft, this.width, this.height, this::addRenderableWidget, this::removeWidget);
            }

            @Override
            public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
                super.extractRenderState(extractor, mouseX, mouseY, partialTick);
                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor, () -> {
                    delegate.render(extractor, mouseX, mouseY, partialTick);
                    delegate.renderAfterWidgets(extractor, mouseX, mouseY, partialTick);
                });
            }

            @Override
            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
                if (delegate.mouseClicked(event.x(), event.y(), toLegacyMouseButton(event.button()))) return true;
                return super.mouseClicked(event, doubleClick);
            }

            @Override
            public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
                if (delegate.mouseReleased(event.x(), event.y(), toLegacyMouseButton(event.button()))) return true;
                return super.mouseReleased(event);
            }

            @Override
            public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
                if (delegate.mouseDragged(event.x(), event.y(), toLegacyMouseButton(event.button()), dragX, dragY)) return true;
                return super.mouseDragged(event, dragX, dragY);
            }

            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                if (delegate.mouseScrolled(mouseX, mouseY, scrollY)) return true;
                return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            }

            @Override
            public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
                net.minecraft.client.input.KeyEvent prev = activeKeyEvent;
                activeKeyEvent = event;
                try {
                    if (delegate.keyPressed(toLegacyKeyCode(event), event.keycode(), toLegacyModifiers(event))) return true;
                } finally {
                    activeKeyEvent = prev;
                }
                return super.keyPressed(event);
            }

            @Override
            public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
                if (delegate.charTyped((char) event.codepoint(), 0)) return true;
                return super.charTyped(event);
            }

            @Override
            public void removed() {
                if (this.minecraft != null) {
                    this.minecraft.textInputManager().stopTextInput(this);
                }
                delegate.removed();
                super.removed();
            }

            @Override
            public void onClose() {
                if (this.minecraft != null) {
                    this.minecraft.textInputManager().stopTextInput(this);
                }
                delegate.onClose();
                super.onClose();
            }

            @Override
            public void tick() {
                super.tick();
                delegate.tick();
            }

            @Override
            public void resize(int width, int height) {
                super.resize(width, height);
                delegate.resize(this.minecraft, width, height);
            }

            @Override
            public boolean isPauseScreen() {
                return delegate.isPauseScreen();
            }

            @Override
            public net.minecraft.network.chat.Component getNarrationMessage() {
                return delegate.getNarrationMessage();
            }
        };
        delegate.setWrapperScreen(screen);
        return screen;
    }

    public static Screen createConfigScreen(Screen parent) {
        try {
            Class<?> clazz = Class.forName("com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen");
            com.kingodogo.buildscape.client.screen.IScreenDelegate delegate =
                    (com.kingodogo.buildscape.client.screen.IScreenDelegate) clazz.getConstructor(Screen.class).newInstance(parent);
            return wrapScreen(com.kingodogo.buildscape.util.ComponentHelper.translatable("buildscape.config.title"), parent, delegate);
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to create Buildscape config screen", t);
            return null;
        }
    }

    public static void renderGuiItem(Object poseStackOrGraphics, net.minecraft.world.item.ItemStack stack, int x, int y) {
        if (poseStackOrGraphics instanceof net.minecraft.client.gui.GuiGraphicsExtractor extractor
                && stack != null && !stack.isEmpty()) {
            extractor.item(stack, x, y);
        }
    }

    public static void renderGuiItemDecorations(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) {
        if (poseStackOrGraphics instanceof net.minecraft.client.gui.GuiGraphicsExtractor extractor
                && stack != null && !stack.isEmpty()) {
            extractor.itemDecorations(font, stack, x, y);
        }
    }

    public static java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.world.item.ItemStack stack) {
        return net.minecraft.client.gui.screens.Screen.getTooltipFromItem(net.minecraft.client.Minecraft.getInstance(), stack);
    }

    public static net.minecraft.client.gui.components.Button createButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress) {
        return net.minecraft.client.gui.components.Button.builder(message, onPress).bounds(x, y, width, height).build();
    }

    public static net.minecraft.client.gui.components.Button createCustomButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress, com.kingodogo.buildscape.client.screen.widget.CustomButtonRenderer renderer) {
        return new net.minecraft.client.gui.components.Button(x, y, width, height, message, onPress, supplier -> supplier.get()) {
            @Override
            protected void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor,
                        () -> renderer.render(this, extractor, mouseX, mouseY, partialTick));
            }
        };
    }

    public static void renderWidget(Object poseStackOrGraphics, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (widget != null && poseStackOrGraphics instanceof net.minecraft.client.gui.GuiGraphicsExtractor extractor) {
            widget.extractRenderState(extractor, mouseX, mouseY, partialTick);
        }
    }

    public static net.minecraft.client.gui.components.AbstractWidget wrapCustomWidget(int x, int y, int width, int height, net.minecraft.network.chat.Component message, com.kingodogo.buildscape.client.screen.widget.ICustomWidget customWidget) {
        return new net.minecraft.client.gui.components.AbstractWidget(x, y, width, height, message) {
            @Override
            protected void extractWidgetRenderState(net.minecraft.client.gui.GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
                com.kingodogo.buildscape.adapter.client.ClientGuiHooks.withGraphics(extractor,
                        () -> customWidget.render(extractor, mouseX, mouseY, partialTick));
            }

            @Override
            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
                if (customWidget.mouseClicked(event.x(), event.y(), toLegacyMouseButton(event.button()))) return true;
                return super.mouseClicked(event, doubleClick);
            }

            @Override
            public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
                if (customWidget.mouseReleased(event.x(), event.y(), toLegacyMouseButton(event.button()))) return true;
                return super.mouseReleased(event);
            }

            @Override
            public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
                if (customWidget.mouseDragged(event.x(), event.y(), toLegacyMouseButton(event.button()), dragX, dragY)) return true;
                return super.mouseDragged(event, dragX, dragY);
            }

            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                if (customWidget.mouseScrolled(mouseX, mouseY, scrollY)) return true;
                return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            }

            @Override
            public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
                net.minecraft.client.input.KeyEvent prev = activeKeyEvent;
                activeKeyEvent = event;
                try {
                    if (customWidget.keyPressed(toLegacyKeyCode(event), event.keycode(), toLegacyModifiers(event))) return true;
                } finally {
                    activeKeyEvent = prev;
                }
                return super.keyPressed(event);
            }

            @Override
            public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
                if (customWidget.charTyped((char) event.codepoint(), 0)) return true;
                return super.charTyped(event);
            }

            @Override
            protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput narrationElementOutput) {}
        };
    }

    private static int toLegacyModifiers(net.minecraft.client.input.KeyEvent event) {
        int mods = 0;
        if (event.hasShiftDown()) mods |= 1;
        if (event.hasControlDown() || event.hasControlDownWithQuirk()) mods |= 2;
        if (event.hasAltDown()) mods |= 4;
        return mods;
    }

    private static int toLegacyKeyCode(net.minecraft.client.input.KeyEvent event) {
        int k = event.key();
        if (event.isEscape() || k == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) return 256;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) return 257;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) return 335;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_TAB) return 258;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE) return 259;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE) return 261;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT) return 262;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT) return 263;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN) return 264;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_UP) return 265;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_HOME) return 268;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_END) return 269;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE) return 32;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_COMMA) return 44;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_MINUS) return 45;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_PERIOD) return 46;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_SLASH) return 47;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_EQUALS) return 61;
        if (k == com.mojang.blaze3d.platform.InputConstants.KEY_0) return 48;
        if (k >= com.mojang.blaze3d.platform.InputConstants.KEY_1 && k <= com.mojang.blaze3d.platform.InputConstants.KEY_9) {
            return 49 + (k - com.mojang.blaze3d.platform.InputConstants.KEY_1);
        }
        // SDL3 scancodes A..Z (4..29) -> GLFW A..Z (65..90)
        if (k >= com.mojang.blaze3d.platform.InputConstants.KEY_A && k <= com.mojang.blaze3d.platform.InputConstants.KEY_Z) {
            return 65 + (k - com.mojang.blaze3d.platform.InputConstants.KEY_A);
        }
        return -1;
    }
}
