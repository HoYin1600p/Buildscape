package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.BuildersPouchScreen;
import com.kingodogo.buildscape.client.screen.BuildersWorkbenchScreen;
import com.kingodogo.buildscape.menu.BuildersPouchMenu;
import com.kingodogo.buildscape.menu.BuildersWorkbenchMenu;
import com.kingodogo.buildscape.menu.ModMenuTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
public final class GuiProvider {
    private GuiProvider() {}

    @FunctionalInterface
    public interface ScreenFactory<M extends net.minecraft.world.inventory.AbstractContainerMenu> {
        AbstractContainerScreen<M> create(M menu, net.minecraft.world.entity.player.Inventory inventory,
                                         net.minecraft.network.chat.Component title);
    }

    public interface Registrar {
        <M extends net.minecraft.world.inventory.AbstractContainerMenu> void register(
                net.minecraft.world.inventory.MenuType<M> type, ScreenFactory<M> factory);
    }

    public static void registerMenuScreens(Registrar registrar) {
        registrar.<BuildersWorkbenchMenu>register(
                ModMenuTypes.BUILDERS_WORKBENCH_MENU,
                (menu, inventory, title) -> {
                    BuildersWorkbenchScreen delegate = new BuildersWorkbenchScreen(menu, inventory, title);
                    return new AbstractContainerScreen<BuildersWorkbenchMenu>(menu, inventory, title) {
                        @Override
                        protected void init() {
                            this.imageWidth = delegate.getImageWidth();
                            this.imageHeight = delegate.getImageHeight();
                            super.init();
                            this.titleLabelX = -9999;
                            this.titleLabelY = -9999;
                            this.inventoryLabelX = -9999;
                            this.inventoryLabelY = -9999;
                            delegate.init(this.leftPos, this.topPos, this.width, this.height);
                        }

                        @Override
                        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {
                        }

                        @Override
                        public void containerTick() {
                            super.containerTick();
                            delegate.containerTick();
                        }

                        @Override
                        protected void renderBg(PoseStack poseStack, float partialTick, int mouseX, int mouseY) {
                            delegate.renderBg(poseStack, partialTick, mouseX, mouseY, this.leftPos, this.topPos);
                        }

                        @Override
                        public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                            renderBackground(poseStack);
                            super.render(poseStack, mouseX, mouseY, partialTick);
                            delegate.renderRerollControls(poseStack, mouseX, mouseY, this.leftPos, this.topPos);
                            renderTooltip(poseStack, mouseX, mouseY);
                        }

                        @Override
                        protected void renderTooltip(PoseStack poseStack, int mouseX, int mouseY) {
                            if (delegate.renderCustomTooltip(poseStack, mouseX, mouseY, this.leftPos, this.topPos)) {
                                return;
                            }
                            super.renderTooltip(poseStack, mouseX, mouseY);
                        }

                        @Override
                        protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
                            if (delegate.isInsideGui(mouseX, mouseY, this.leftPos, this.topPos)) {
                                return false;
                            }
                            return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
                        }

                        @Override
                        public boolean mouseClicked(double mouseX, double mouseY, int button) {
                            if (delegate.mouseClicked(mouseX, mouseY, button, this.leftPos, this.topPos)) {
                                return true;
                            }
                            return super.mouseClicked(mouseX, mouseY, button);
                        }
                    };
                }
        );

        registrar.<BuildersPouchMenu>register(
                ModMenuTypes.BUILDERS_POUCH_MENU,
                (menu, inventory, title) -> {
                    BuildersPouchScreen delegate = new BuildersPouchScreen(menu, inventory, title);
                    return new AbstractContainerScreen<BuildersPouchMenu>(menu, inventory, title) {
                        @Override
                        protected void init() {
                            this.imageWidth = BuildersPouchScreen.GUI_WIDTH;
                            this.imageHeight = BuildersPouchScreen.GUI_HEIGHT;
                            super.init();
                            this.titleLabelX = -9999;
                            this.titleLabelY = -9999;
                            this.inventoryLabelX = -9999;
                            this.inventoryLabelY = -9999;
                        }

                        @Override
                        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {
                        }

                        @Override
                        protected void renderBg(PoseStack poseStack, float partialTick, int mouseX, int mouseY) {
                            delegate.renderBg(poseStack, partialTick, mouseX, mouseY, this.leftPos, this.topPos);
                        }

                        @Override
                        public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                            renderBackground(poseStack);
                            super.render(poseStack, mouseX, mouseY, partialTick);
                            renderTooltip(poseStack, mouseX, mouseY);
                        }
                    };
                }
        );
    }

    public static Screen wrapScreen(net.minecraft.network.chat.Component title, Screen parent, com.kingodogo.buildscape.client.screen.IScreenDelegate delegate) {
        Screen screen = new Screen(title) {
            @Override
            protected void init() {
                super.init();
                delegate.init(this.minecraft, this.width, this.height, this::addRenderableWidget, this::removeWidget);
            }

            @Override
            public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                this.renderBackground(poseStack);
                delegate.render(poseStack, mouseX, mouseY, partialTick);
                super.render(poseStack, mouseX, mouseY, partialTick);
                delegate.renderAfterWidgets(poseStack, mouseX, mouseY, partialTick);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (delegate.mouseClicked(mouseX, mouseY, button)) return true;
                return super.mouseClicked(mouseX, mouseY, button);
            }

            @Override
            public boolean mouseReleased(double mouseX, double mouseY, int button) {
                if (delegate.mouseReleased(mouseX, mouseY, button)) return true;
                return super.mouseReleased(mouseX, mouseY, button);
            }

            @Override
            public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
                if (delegate.mouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
                return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            }

            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
                if (delegate.mouseScrolled(mouseX, mouseY, delta)) return true;
                return super.mouseScrolled(mouseX, mouseY, delta);
            }

            @Override
            public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
                if (delegate.keyPressed(keyCode, scanCode, modifiers)) return true;
                return super.keyPressed(keyCode, scanCode, modifiers);
            }

            @Override
            public boolean charTyped(char codePoint, int modifiers) {
                if (delegate.charTyped(codePoint, modifiers)) return true;
                return super.charTyped(codePoint, modifiers);
            }

            @Override
            public void onClose() {
                delegate.onClose();
            }

            @Override
            public void removed() {
                delegate.removed();
                super.removed();
            }

            @Override
            public void tick() {
                super.tick();
                delegate.tick();
            }

            @Override
            public void resize(net.minecraft.client.Minecraft mc, int width, int height) {
                super.resize(mc, width, height);
                delegate.resize(mc, width, height);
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
        return wrapScreen(com.kingodogo.buildscape.util.ComponentHelper.translatable("buildscape.config.title"), parent, new BuildScapeConfigScreen(parent));
    }

    public static void renderGuiItem(Object poseStackOrGraphics, net.minecraft.world.item.ItemStack stack, int x, int y) {
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y);
    }

    public static void renderGuiItemDecorations(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) {
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y);
    }

    /**
     * Resolves the graphics context to PoseStack in 1.18.2.
     */
    public static PoseStack toPoseStack(Object poseStackOrGraphics) {
        if (poseStackOrGraphics instanceof PoseStack ps) {
            return ps;
        }
        return null;
    }

    public static java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        return stack.getTooltipLines(com.kingodogo.buildscape.adapter.client.ClientAccess.player(), net.minecraft.world.item.TooltipFlag.Default.NORMAL);
    }

    public static net.minecraft.client.gui.components.Button createButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress) {
        return new net.minecraft.client.gui.components.Button(x, y, width, height, message, onPress);
    }

    public static net.minecraft.client.gui.components.Button createCustomButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress, com.kingodogo.buildscape.client.screen.widget.CustomButtonRenderer renderer) {
        return new net.minecraft.client.gui.components.Button(x, y, width, height, message, onPress) {
            @Override
            public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                renderer.render(this, poseStack, mouseX, mouseY, partialTick);
            }
        };
    }

    public static void renderWidget(Object poseStackOrGraphics, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (widget != null && poseStackOrGraphics instanceof PoseStack ps) {
            widget.render(ps, mouseX, mouseY, partialTick);
        }
    }

    public static net.minecraft.client.gui.components.AbstractWidget wrapCustomWidget(int x, int y, int width, int height, net.minecraft.network.chat.Component message, com.kingodogo.buildscape.client.screen.widget.ICustomWidget customWidget) {
        return new net.minecraft.client.gui.components.AbstractWidget(x, y, width, height, message) {
            @Override
            public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                customWidget.render(poseStack, mouseX, mouseY, partialTick);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (customWidget.mouseClicked(mouseX, mouseY, button)) return true;
                return super.mouseClicked(mouseX, mouseY, button);
            }

            @Override
            public boolean mouseReleased(double mouseX, double mouseY, int button) {
                if (customWidget.mouseReleased(mouseX, mouseY, button)) return true;
                return super.mouseReleased(mouseX, mouseY, button);
            }

            @Override
            public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
                if (customWidget.mouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
                return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            }

            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
                if (customWidget.mouseScrolled(mouseX, mouseY, delta)) return true;
                return super.mouseScrolled(mouseX, mouseY, delta);
            }

            @Override
            public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
                if (customWidget.keyPressed(keyCode, scanCode, modifiers)) return true;
                return super.keyPressed(keyCode, scanCode, modifiers);
            }

            @Override
            public boolean charTyped(char codePoint, int modifiers) {
                if (customWidget.charTyped(codePoint, modifiers)) return true;
                return super.charTyped(codePoint, modifiers);
            }

            @Override
            public void updateNarration(net.minecraft.client.gui.narration.NarrationElementOutput narrationElementOutput) {}
        };
    }
}
