package com.kingodogo.buildscape.cfgscreen;

import com.kingodogo.buildscape.client.PillarMarkerManager;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.TabCacheManager;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.Objects;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.easeOutCubic;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.easeOutSine;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Tab switching, side-panel animations, screen open/close transitions, and pillar locator helpers.
 */
public final class ConfigScreenLifecycleHelper {

    private ConfigScreenLifecycleHelper() {}

    public static void toggleNavExpansion(BuildScapeConfigScreen s) {
        s.navExpanded = !s.navExpanded;
        s.isNavAnimating = true;
        int duration = getNavAnimMs();
        s.navAnimStartTime = System.currentTimeMillis() - (long) ((s.navExpanded ? s.navAnimProgress : (1.0f - s.navAnimProgress)) * duration);
    }

    public static void updateNavAnimation(BuildScapeConfigScreen s) {
        if (!s.isNavAnimating) return;
        long elapsed = System.currentTimeMillis() - s.navAnimStartTime;
        int duration = getNavAnimMs();
        float t = Math.min(1.0f, (float) elapsed / duration);
        float eased = easeOutSine(t);
        if (s.navExpanded) {
            s.navAnimProgress = eased;
            if (t >= 1.0f) {
                s.navAnimProgress = 1.0f;
                s.isNavAnimating = false;
            }
        } else {
            s.navAnimProgress = 1.0f - eased;
            if (t >= 1.0f) {
                s.navAnimProgress = 0.0f;
                s.isNavAnimating = false;
            }
        }
    }

    public static void selectTab(BuildScapeConfigScreen s, int newIndex) {
        if (newIndex < 0 || newIndex >= s.navItems.size() || s.selectedTabIndex == newIndex) {
            return;
        }
        if (s.selectedTabIndex >= 0 && s.selectedTabIndex < s.navItems.size()) {
            String prevId = s.navItems.get(s.selectedTabIndex).id;
            TabCacheManager.TabViewState oldState = s.tabCache.getOrCreate(prevId);
            oldState.scrollOffset = s.scrollOffset;
            oldState.targetScrollOffset = s.targetScrollOffset;
            oldState.maxScroll = s.maxScroll;
        }

        s.prevTabIndex = s.selectedTabIndex;
        s.selectedTabIndex = newIndex;
        try {
            BuildscapeClientConfig.get().setLastActiveTab(newIndex);
        } catch (Exception ignored) {}

        String nextId = s.navItems.get(newIndex).id;
        clearTextFocus(s);
        s.universalSearchOpen = false;
        s.rewardCodeFocused = "rewards".equals(nextId);
        if ("rewards".equals(nextId)) {
            com.kingodogo.buildscape.cfgscreen.tabs.RewardsTabHelper.onTabOpened();
        }
        TabCacheManager.TabViewState newState = s.tabCache.getOrCreate(nextId);
        if (!newState.isLoaded) {
            initTabState(s, nextId, newState);
        }
        s.scrollOffset = newState.scrollOffset;
        s.targetScrollOffset = newState.targetScrollOffset;
        s.maxScroll = newState.maxScroll;
        s.isDraggingScrollbar = false;

        if (s.sidePanelProgress > 0.001f && s.sidePanelType != SidePanelType.NONE) {
            s.closingPillarDetailId = s.selectedPillarDetailId;
            closeSidePanel(s);
        } else {
            s.selectedPillarDetailId = null;
            s.closingPillarDetailId = null;
        }

        if (newIndex == 0 && BuildscapeClientConfig.get().isSidePanelExpanded()) {
            openSidePanel(s, SidePanelType.PRESETS);
        }

        SidePanelLayout layout = s.calculateLayout();
        int tabH = 26;
        int tabGap = 3;
        int panelY = layout.panelY;
        int headerH = 24;
        int navY = panelY + 7 + headerH + 5;
        int startY = navY + 4;
        s.prevNavIndicatorY = s.currentIndicatorY > 0.01f ? s.currentIndicatorY : (startY + s.prevTabIndex * (tabH + tabGap));
        s.targetNavIndicatorY = startY + newIndex * (tabH + tabGap);
        s.navIndicatorStartTime = System.currentTimeMillis();
        s.tabTransitionStartTime = System.currentTimeMillis();
        s.isTabTransitioning = true;
    }

    public static void initTabState(BuildScapeConfigScreen s, String tabId, TabCacheManager.TabViewState state) {
        switch (tabId) {
            case "items" -> {
                ConfigScreenDataManager.refreshInventoryItemsCache(s);
                ConfigScreenDataManager.rebuildActiveItemsCache(s);
                s.itemsListDirty = true;
            }
            case "pillars" -> ConfigScreenDataManager.syncPillars();
        }
        state.isLoaded = true;
        state.isDirty = false;
    }

    /** Call before focusing a text field, so that two fields never take the same keys. */
    public static void clearTextFocus(BuildScapeConfigScreen s) {
        s.focusedSearchField = 0;
        s.searchTextSelected = false;
        s.presetNameFocused = false;
        s.presetNameSelected = false;
        s.hexColorFocused = false;
        s.hexColorSelected = false;
        s.rewardCodeFocused = false;
        s.rewardCodeSelected = false;
        s.universalSearchFocused = false;
        s.universalSearchSelected = false;
    }

    public static void openSidePanel(BuildScapeConfigScreen s, SidePanelType type) {
        if (type == SidePanelType.PRESETS) {
            // Tab selection and search land here too, so the read-only guard is not left to the callers.
            if (!s.hasEditAccess(com.kingodogo.buildscape.config.PillarParticleConfig.EditScope.LIMITED)) return;
            try {
                BuildscapeClientConfig.get().setSidePanelExpanded(true);
            } catch (Exception ignored) {}
        }
        // The picker is reopened for each swatch; a focused hex field would keep the previous swatch's value.
        if (type == SidePanelType.COLOR_PICKER || s.sidePanelType != type) {
            clearTextFocus(s);
        }
        if (s.sidePanelType == type && (s.isSidePanelOpening || s.sidePanelProgress >= 1.0f)) {
            return;
        }
        s.sidePanelType = type;
        s.isSidePanelOpening = true;
        s.isSidePanelClosing = false;
        int duration = getSidePanelAnimMs();
        s.sidePanelAnimStartTime = System.currentTimeMillis() - (long) (s.sidePanelProgress * duration);
    }

    public static void openPillarDetailInSidePanel(BuildScapeConfigScreen s, String pillarId) {
        if (pillarId == null) return;
        if (Objects.equals(s.selectedPillarDetailId, pillarId) && s.sidePanelType == SidePanelType.PILLAR_DETAIL
                && s.sidePanelProgress >= 0.99f && !s.isSidePanelClosing) {
            return;
        }

        boolean wasAlreadyOpen = (s.sidePanelType == SidePanelType.PILLAR_DETAIL && s.sidePanelProgress > 0.05f && !s.isSidePanelClosing);
        if (wasAlreadyOpen && !Objects.equals(s.selectedPillarDetailId, pillarId)) {
            s.prevPillarDetailId = s.selectedPillarDetailId;
        } else {
            s.prevPillarDetailId = null;
        }
        s.pillarSwitchStartTime = System.currentTimeMillis();
        s.isPillarSwitching = true;

        s.selectedPillarDetailId = pillarId;
        s.closingPillarDetailId = null;
        openSidePanel(s, SidePanelType.PILLAR_DETAIL);
    }

    public static void closeSidePanel(BuildScapeConfigScreen s) {
        // Inputs inside the panel must not keep capturing keys once it is gone.
        s.hexColorFocused = false;
        s.hexColorSelected = false;
        s.presetNameFocused = false;
        s.presetNameSelected = false;
        if (s.sidePanelType == SidePanelType.NONE && s.sidePanelProgress <= 0.0f) {
            return;
        }
        s.isSidePanelClosing = true;
        s.isSidePanelOpening = false;
        int duration = getSidePanelAnimMs();
        s.sidePanelAnimStartTime = System.currentTimeMillis() - (long) ((1.0f - s.sidePanelProgress) * duration);
    }

    public static void updateSidePanelAnimation(BuildScapeConfigScreen s) {
        if (!s.isSidePanelOpening && !s.isSidePanelClosing) return;
        long elapsed = System.currentTimeMillis() - s.sidePanelAnimStartTime;
        int duration = getSidePanelAnimMs();
        float t = Math.min(1.0f, (float) elapsed / duration);
        if (s.isSidePanelOpening) {
            s.sidePanelProgress = easeOutCubic(t);
            if (t >= 1.0f) {
                s.sidePanelProgress = 1.0f;
                s.isSidePanelOpening = false;
            }
        } else if (s.isSidePanelClosing) {
            s.sidePanelProgress = 1.0f - easeOutCubic(t);
            if (t >= 1.0f) {
                s.sidePanelProgress = 0.0f;
                s.isSidePanelClosing = false;
                s.sidePanelType = SidePanelType.NONE;
                s.closingPillarDetailId = null;
                s.selectedPillarDetailId = null;
            }
        }
    }

    public static float updateAnimations(BuildScapeConfigScreen s) {
        long now = System.currentTimeMillis();

        if (s.isOpening) {
            if (s.openStartTime <= 0L) {
                s.openStartTime = now;
            }
            int duration = getOpenAnimMs();
            float elapsed = (now - s.openStartTime) / (float) duration;
            if (elapsed >= 1.0f) {
                s.openProgress = 1.0f;
                s.isOpening = false;
            } else {
                s.openProgress = easeOutCubic(elapsed);
            }
        }

        if (s.isClosing) {
            int duration = getCloseAnimMs();
            float elapsed = (now - s.closeStartTime) / (float) duration;
            if (elapsed >= 1.0f) {
                s.closeProgress = 0.0f;
                s.isClosing = false;
                if (currentInstance == s) {
                    currentInstance = null;
                }
                if (s.closeToWorld) {
                    s.closeToWorld = false;
                    Services.PLATFORM.openScreen(null);
                } else {
                    Services.PLATFORM.openScreen(s.parent);
                }
                return 0.0f;
            } else {
                s.closeProgress = 1.0f - easeOutCubic(elapsed);
            }
        }

        if (Math.abs(s.targetScrollOffset - s.scrollOffset) > 0.05) {
            s.scrollOffset += (s.targetScrollOffset - s.scrollOffset) * 0.35;
        } else {
            s.scrollOffset = s.targetScrollOffset;
        }
        s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

        return s.isClosing ? s.closeProgress : s.openProgress;
    }

    public static void locatePillarInWorld(BuildScapeConfigScreen s, PillarIdManager.PillarData data) {
        if (data == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            String curDim = Services.PLATFORM.getDimensionId(mc.level).toString();
            if (data.dimension != null && data.dimension.equals(curDim)) {
                BlockPos pillarPos = new BlockPos(data.x, data.y, data.z);
                PillarMarkerManager.get().markPillar(data.id, pillarPos, data.dimension);

                double targetX = pillarPos.getX() + 0.5;
                double targetY = pillarPos.getY() + 0.5;
                double targetZ = pillarPos.getZ() + 0.5;
                double eyeY = mc.player.getY() + mc.player.getEyeHeight();

                double dx = targetX - mc.player.getX();
                double dy = targetY - eyeY;
                double dz = targetZ - mc.player.getZ();
                double distXZ = Math.sqrt(dx * dx + dz * dz);

                float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
                float pitch = (float) (-(Math.atan2(dy, distXZ) * 180.0 / Math.PI));

                mc.player.setYRot(yaw);
                mc.player.setXRot(pitch);

                if (s.sidePanelProgress > 0.001f && s.sidePanelType != SidePanelType.NONE) {
                    closeSidePanel(s);
                }
                s.startClosing(true);
            }
        }
    }
}
