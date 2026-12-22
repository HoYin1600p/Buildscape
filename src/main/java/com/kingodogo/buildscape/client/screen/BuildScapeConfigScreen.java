package com.kingodogo.buildscape.client.screen;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenDataManager;
import com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper;
import com.kingodogo.buildscape.cfgscreen.ConfigScreenPersistence;
import com.kingodogo.buildscape.cfgscreen.input.ConfigScreenInputHandler;
import com.kingodogo.buildscape.cfgscreen.panels.ChassisAndNavHelper;
import com.kingodogo.buildscape.cfgscreen.panels.ColorPickerModalHelper;
import com.kingodogo.buildscape.cfgscreen.panels.SidePanelHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.ItemsAndTagsTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.LinksTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.ParticlesTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.PillarsTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.SystemTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.WorldTabHelper;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenLegacyLayout;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRenderer;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.ConfigSetting;
import com.kingodogo.buildscape.config.CosmeticsConfig;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.config.PresetsConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RemovePillarPacket;
import com.kingodogo.buildscape.network.ResetPillarsPacket;
import com.kingodogo.buildscape.network.RequestPillarIdsPacket;
import com.kingodogo.buildscape.network.UpdateConfigPacket;
import com.kingodogo.buildscape.network.UpdateGameRulePacket;
import com.kingodogo.buildscape.network.UpdatePillarDataPacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import com.kingodogo.buildscape.world.ModGameRules;
import com.kingodogo.buildscape.client.PillarMarkerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.net.URI;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;


// Unified Single-Panel Buildscape Configuration Screen.
public class BuildScapeConfigScreen implements IScreenDelegate {

    private static final Map<String, CommonId> UI_ICONS = new HashMap<>();
    private static final java.util.regex.Pattern SEARCH_WHITESPACE = java.util.regex.Pattern.compile("\\s+");

    public static CommonId uiIcon(String name) {
        return UI_ICONS.computeIfAbsent(name, key -> new CommonId("buildscape", "textures/client/ui/" + key + ".png"));
    }

    public static String modVersionTag() {
        String version = Services.PLATFORM.getModVersion();
        return version == null || version.isBlank() ? "" : "v" + version;
    }

    public static int themeToggleX(Font font, int headerX, int headerWidth) {
        return headerX + headerWidth - font.width(modVersionTag()) - 28 - 54;
    }

    public final Map<String, Boolean> toggleLastState = new HashMap<>();
    public final Map<String, Long> toggleChangedAt = new HashMap<>();
    public float themeTogglePosition = -1;
    public float themeToggleFrom;
    public long themeToggleChangedAt;
    public String lastToggleTheme;

    public static int getSystemSettingRowHeight() {
        return 36;
    }

    public final Screen parent;
    private final Component title;
    private Screen wrapperScreen;

    private Consumer<AbstractWidget> addWidgetConsumer;
    private Consumer<GuiEventListener> removeWidgetConsumer;

    public int width;
    public int height;

    // Local client preferences and animation scaling.
    public static int animSpeedIndex = 0;
    public static final String[] ANIM_SPEEDS = {"Smooth", "Snappy", "Instant"};

    public static float getAnimSpeedMultiplier() {
        return switch (animSpeedIndex) {
            case 1 -> 0.60f; // Snappy
            case 2 -> 0.001f; // Instant
            default -> 1.0f; // Smooth
        };
    }

    public static int getOpenAnimMs() { return Math.max(1, (int) (300 * getAnimSpeedMultiplier())); }
    public static int getCloseAnimMs() { return Math.max(1, (int) (220 * getAnimSpeedMultiplier())); }
    public static int getNavAnimMs() { return Math.max(1, (int) (260 * getAnimSpeedMultiplier())); }
    public static int getNavIndicatorAnimMs() { return Math.max(1, (int) (260 * getAnimSpeedMultiplier())); }
    public static int getTabTransitionAnimMs() { return Math.max(1, (int) (240 * getAnimSpeedMultiplier())); }
    public static int getSidePanelAnimMs() { return Math.max(1, (int) (280 * getAnimSpeedMultiplier())); }

    public long openStartTime;
    public long closeStartTime = -1;
    public boolean isOpening = true;
    public boolean isClosing = false;
    public float openProgress = 0.0f;
    public float closeProgress = 1.0f;

    // Active theme palette.
    public static ConfigThemes.Theme currentTheme = ConfigThemes.getCurrentTheme();

    public static int COLOR_OVERLAY = currentTheme.colorOverlay;
    public static int COLOR_PANEL_BG = currentTheme.colorPanelBg;
    public static int COLOR_CHASSIS_BODY = currentTheme.colorChassisBody;
    public static int COLOR_INNER_DARK = currentTheme.colorInnerDark;
    public static int COLOR_HEADER_BG = currentTheme.colorHeaderBg;

    // Metallic Beveled Border Gradients (1px wide)
    public static int COLOR_FRAME_BLACK = currentTheme.colorFrameBlack;
    public static int COLOR_BORDER_GRADIENT_START = currentTheme.colorBorderGradientStart;
    public static int COLOR_BORDER_GRADIENT_END = currentTheme.colorBorderGradientEnd;
    public static int COLOR_BORDER_SHADOW = currentTheme.colorBorderShadow;

    public static int COLOR_CHASSIS_BAND = currentTheme.colorChassisBand;
    public static int COLOR_BEVEL_SHADOW = currentTheme.colorBevelShadow;
    public static int COLOR_BEVEL_HIGHLIGHT = currentTheme.colorBevelHighlight;

    // Text & Accents
    public static int COLOR_TEXT_WHITE = currentTheme.colorTextWhite;
    public static int COLOR_TEXT_SILVER = currentTheme.colorTextSilver;
    public static int COLOR_TEXT_MUTED = currentTheme.colorTextMuted;

    // Interactive Widget Colors
    public static int COLOR_ROW_BG = currentTheme.colorRowBg;
    public static int COLOR_ROW_BG_HOVER = currentTheme.colorRowBgHover;
    public static int COLOR_ROW_BORDER = currentTheme.colorRowBorder;
    public static int COLOR_ROW_BORDER_HOVER = currentTheme.colorRowBorderHover;

    public static int COLOR_TOGGLE_ON_BG = currentTheme.colorToggleOnBg;
    public static int COLOR_TOGGLE_ON_BORDER = currentTheme.colorToggleOnBorder;
    public static int COLOR_TOGGLE_ON_TEXT = currentTheme.colorToggleOnText;

    public static int COLOR_TOGGLE_OFF_BG = currentTheme.colorToggleOffBg;
    public static int COLOR_TOGGLE_OFF_BORDER = currentTheme.colorToggleOffBorder;
    public static int COLOR_TOGGLE_OFF_TEXT = currentTheme.colorToggleOffText;

    public static int COLOR_BTN_BG = currentTheme.colorBtnBg;
    public static int COLOR_BTN_BG_HOVER = currentTheme.colorBtnBgHover;
    public static int COLOR_BTN_BG_ACTIVE = currentTheme.colorBtnBgActive;
    public static int COLOR_BTN_BORDER = currentTheme.colorBtnBorder;
    public static int COLOR_BTN_BORDER_HOVER = currentTheme.colorBtnBorderHover;

    public static int COLOR_SLOT_BG = currentTheme.colorSlotBg;
    public static int COLOR_SLOT_BG_HOVER = currentTheme.colorSlotBgHover;
    public static int COLOR_SLOT_BORDER = currentTheme.colorSlotBorder;

    public static int COLOR_ACCENT = currentTheme.colorAccent;
    public static int COLOR_ACCENT_GLOW = currentTheme.colorAccentGlow;

    public static void applyTheme(ConfigThemes.Theme theme) {
        currentTheme = theme;
        ConfigThemes.setThemeById(theme.id);
        try {
            BuildscapeClientConfig.get().setUiTheme(theme.id);
        } catch (Exception ignored) {}
        COLOR_OVERLAY = theme.colorOverlay;
        COLOR_PANEL_BG = theme.colorPanelBg;
        COLOR_CHASSIS_BODY = theme.colorChassisBody;
        COLOR_INNER_DARK = theme.colorInnerDark;
        COLOR_HEADER_BG = theme.colorHeaderBg;

        COLOR_FRAME_BLACK = theme.colorFrameBlack;
        COLOR_BORDER_GRADIENT_START = theme.colorBorderGradientStart;
        COLOR_BORDER_GRADIENT_END = theme.colorBorderGradientEnd;
        COLOR_BORDER_SHADOW = theme.colorBorderShadow;

        COLOR_CHASSIS_BAND = theme.colorChassisBand;
        COLOR_BEVEL_SHADOW = theme.colorBevelShadow;
        COLOR_BEVEL_HIGHLIGHT = theme.colorBevelHighlight;

        COLOR_TEXT_WHITE = theme.colorTextWhite;
        COLOR_TEXT_SILVER = theme.colorTextSilver;
        COLOR_TEXT_MUTED = theme.colorTextMuted;

        COLOR_ROW_BG = theme.colorRowBg;
        COLOR_ROW_BG_HOVER = theme.colorRowBgHover;
        COLOR_ROW_BORDER = theme.colorRowBorder;
        COLOR_ROW_BORDER_HOVER = theme.colorRowBorderHover;

        COLOR_TOGGLE_ON_BG = theme.colorToggleOnBg;
        COLOR_TOGGLE_ON_BORDER = theme.colorToggleOnBorder;
        COLOR_TOGGLE_ON_TEXT = theme.colorToggleOnText;

        COLOR_TOGGLE_OFF_BG = theme.colorToggleOffBg;
        COLOR_TOGGLE_OFF_BORDER = theme.colorToggleOffBorder;
        COLOR_TOGGLE_OFF_TEXT = theme.colorToggleOffText;

        COLOR_BTN_BG = theme.colorBtnBg;
        COLOR_BTN_BG_HOVER = theme.colorBtnBgHover;
        COLOR_BTN_BG_ACTIVE = theme.colorBtnBgActive;
        COLOR_BTN_BORDER = theme.colorBtnBorder;
        COLOR_BTN_BORDER_HOVER = theme.colorBtnBorderHover;

        COLOR_SLOT_BG = theme.colorSlotBg;
        COLOR_SLOT_BG_HOVER = theme.colorSlotBgHover;
        COLOR_SLOT_BORDER = theme.colorSlotBorder;

        COLOR_ACCENT = theme.colorAccent;
        COLOR_ACCENT_GLOW = theme.colorAccentGlow;
    }

    // Side navigation state.
    public static class NavItem {
        public final String id;
        public final String icon;
        public final String title;
        public final String subtitle;

        public NavItem(String id, String icon, String title, String subtitle) {
            this.id = id;
            this.icon = icon;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    public final List<NavItem> navItems = new ArrayList<>();
    public int selectedTabIndex = 0;
    public boolean navExpanded = true;

    // Scroll and viewport state.
    public double scrollOffset = 0.0;
    public double targetScrollOffset = 0.0;
    public double maxScroll = 0.0;
    public boolean isDraggingScrollbar = false;
    public String rewardCodeInput = "";
    public String rewardCodeUndo = "";
    public boolean rewardCodeFocused = false;
    public boolean rewardCodeSelected = false;
    public boolean universalSearchOpen = false;
    public boolean universalSearchFocused = false;
    public String universalSearchQuery = "";
    public String universalSearchUndo = "";
    public boolean universalSearchSelected = false;
    public int universalSearchHighlight = 0;
    public int universalSearchScroll = 0;
    public int universalSearchMouseX = Integer.MIN_VALUE;
    public int universalSearchMouseY = Integer.MIN_VALUE;
    public double scrollDragStartY = 0.0;
    public double scrollDragStartOffset = 0.0;
    public int currentScrollbarTrackX = 0;
    public int currentScrollbarTrackY = 0;
    public int currentScrollbarTrackW = 6;
    public int currentScrollbarTrackH = 0;
    public int currentScrollbarThumbH = 18;

    // Particle setting options.
    public static final String[] GLOBAL_PARTICLE_PATTERNS = {
            "none", "ring", "beam", "spiral", "fountain", "pulse", "burst", "snowflake"
    };
    public static final String[] PARTICLE_PATTERNS = {
            "none", "default", "beam", "spiral", "fountain", "pulse", "ring", "burst", "snowflake"
    };

    // Pillar selection state.
    public final Set<String> selectedPillarIds = new HashSet<>();
    private long lastPillarRefreshCheck = 0L;
    public long lastPillarRowClickTime = 0L;
    public String lastPillarRowClickId = null;

    // Cached tab view state.
    public final TabCacheManager tabCache = new TabCacheManager();

    // Preset, item, and tag state.
    public int selectedPresetIndex = 0;
    public int itemsSubTab = 0; // 0 = Display Items, 1 = Display Tags
    public int itemFilterMode = 0; // 0=All Items, 1=Inventory, 2=Active
    public int tagFilterMode = 0; // 0=All Tags, 1=Inventory, 2=Active
    public int itemSearchNamespaceIndex = -1;
    public int tagSearchNamespaceIndex = -1;
    public int focusedSearchField = 0;
    public boolean searchTextSelected = false;
    public int lastSearchClickField = 0;
    public long lastSearchClickTime = 0L;
    public long itemContentTransitionStartTime = 0L;
    public boolean itemContentTransitioning = false;
    public boolean presetNameFocused = false;
    public boolean presetNameSelected = false;
    public float presetDeleteReveal = 0.0F;
    public float presetDeleteRevealFrom = 0.0F;
    public float presetDeleteRevealTarget = 0.0F;
    public long presetDeleteRevealStartedAt = 0L;
    public String presetNameInput = "";
    public String pendingDestructiveAction = null;
    public long pendingDestructiveActionUntil = 0L;
    public String itemSearchFilter = "";
    public String tagSearchFilter = "";

    public final List<Item> availableItems = new ArrayList<>();
    public final List<String> availableModNamespaces = new ArrayList<>();
    public final List<String> availableTagNamespaces = new ArrayList<>();
    public final List<Item> cachedInventoryItems = new ArrayList<>();
    public final Set<Item> cachedActiveItems = new HashSet<>();
    public final Set<String> cachedActiveTags = new HashSet<>();
    public final List<Item> cachedFilteredItems = new ArrayList<>();
    public boolean itemsListDirty = true;

    public final List<String> allRegisteredTags = new ArrayList<>();
    public final Map<String, Integer> tagItemCounts = new HashMap<>();
    public final List<String> cachedFilteredTags = new ArrayList<>();
    public boolean tagsListDirty = true;
    public boolean inventoryTagsDirty = true;
    public final Map<Item, ItemStack> itemStackCache = new HashMap<>();
    public final Map<String, ItemStack> stringToStackCache = new HashMap<>();
    public final Set<String> cachedInventoryTags = new HashSet<>();

    // Deferred Tooltip State (prevents scale drift on Scale 3/4)
    public List<Component> deferredTooltip = null;
    public int deferredTooltipX = 0;
    public int deferredTooltipY = 0;
    public int rawMouseX = 0;
    public int rawMouseY = 0;
    public long readOnlyDeniedAt = -1L;
    public String feedbackMessage;
    public long feedbackUntil;
    public int readOnlyDeniedX = 0;
    public int readOnlyDeniedY = 0;

    // Color picker state.
    public boolean showColorModal = false;
    public boolean isEditingPillarColor = false;
    public String editingPillarId = null;
    public int editingColorIndex = 0;
    public float pickerHue = 42.0f;       // 0 to 360
    public float pickerSat = 0.89f;      // 0.0 to 1.0
    public float pickerBri = 1.0f;       // 0.0 to 1.0
    public boolean draggingGradient = false;
    public boolean draggingHue = false;
    public boolean draggingPreviewOpacity = false;
    public int previewOpacitySliderX = 0;
    public int previewOpacitySliderY = 0;
    public int previewOpacitySliderW = 100;
    public int previewOpacitySliderH = 14;
    public boolean hexColorFocused = false;
    public boolean hexColorSelected = false;
    public String hexColorInput = "";

    public static final int[] PALETTE_PRESETS = {
            0xFFFFFFFF, 0xFFFFB81C, 0xFFFF3B30, 0xFF34C759,
            0xFF00C7BE, 0xFF5856D6, 0xFFFF9500, 0xFFFF2D55,
            0xFF3CDFFF, 0xFFE8FEFD, 0xFF8E8E93, 0xFF1C1C1E
    };

    // Per-pillar detail state.
    public String selectedPillarDetailId = null;
    public String closingPillarDetailId = null;
    public String prevPillarDetailId = null;
    public long pillarSwitchStartTime = 0L;
    public boolean isPillarSwitching = false;

    // Sliding side-panel state.
    public enum SidePanelType {
        NONE,
        PILLAR_DETAIL,
        COLOR_PICKER,
        PRESETS
    }

    public SidePanelType sidePanelType = SidePanelType.NONE;
    public SidePanelType returnSidePanelType = SidePanelType.NONE;
    public float sidePanelProgress = 0.0f;
    public boolean isSidePanelOpening = false;
    public boolean isSidePanelClosing = false;
    public long sidePanelAnimStartTime = 0L;
    public int sidePanelScrollOffset = 0;
    public int sidePanelMaxScroll = 0;

    // Sidenav expansion animation
    public float navAnimProgress = 1.0f; // 1.0 = expanded, 0.0 = collapsed
    public boolean isNavAnimating = false;
    public long navAnimStartTime = 0L;

    public void toggleNavExpansion() {
        ConfigScreenLifecycleHelper.toggleNavExpansion(this);
    }

    public void updateNavAnimation() {
        ConfigScreenLifecycleHelper.updateNavAnimation(this);
    }

    // Sidenav indicator glide animation
    public float prevNavIndicatorY = 0.0f;
    public float targetNavIndicatorY = 0.0f;
    public float currentIndicatorY = 0.0f;
    public long navIndicatorStartTime = 0L;

    // Content area tab switch transition
    public int prevTabIndex = 0;
    public long tabTransitionStartTime = 0L;
    public boolean isTabTransitioning = false;

    public void selectTab(int newIndex) {
        ConfigScreenLifecycleHelper.selectTab(this, newIndex);
    }

    public void openSidePanel(SidePanelType type) {
        ConfigScreenLifecycleHelper.openSidePanel(this, type);
    }

    public void openPillarDetailInSidePanel(String pillarId) {
        ConfigScreenLifecycleHelper.openPillarDetailInSidePanel(this, pillarId);
    }

    public void closeSidePanel() {
        ConfigScreenLifecycleHelper.closeSidePanel(this);
    }

    public void updateSidePanelAnimation() {
        ConfigScreenLifecycleHelper.updateSidePanelAnimation(this);
    }

    // Legacy tab & widget support
    public AbstractConfigTab activeTab;
    private final List<GuiEventListener> widgets = new ArrayList<>();
    private final List<GuiEventListener> tabWidgets = new ArrayList<>();
    public static volatile BuildScapeConfigScreen currentInstance;
    public final ConfigUploadBatch uploadBatch = new ConfigUploadBatch();
    public static void onServerRefusal(ConfigSetting setting) {
        ConfigScreenPersistence.onServerRefusal(setting);
    }
    static {
        PillarParticleConfig.addConfigReloadCallback(remote -> {
            BuildScapeConfigScreen screen = currentInstance;
            if (remote && screen != null) {
                screen.uploadBatch.reapply(PillarParticleConfig.get());
                screen.rebuildActiveItemsCache();
                screen.itemsListDirty = true;
                screen.tagsListDirty = true;
            }
        });
    }
    public static void onPillarsSynced() {
        BuildScapeConfigScreen screen = currentInstance;
        if (screen != null) {
            screen.tabCache.invalidate("pillars");
            PillarIdManager manager = PillarIdManager.getClient();
            screen.selectedPillarIds.removeIf(id -> manager.getPillarData(id) == null);
            if (screen.selectedPillarDetailId != null && manager.getPillarData(screen.selectedPillarDetailId) == null) {
                if (screen.sidePanelType == SidePanelType.PILLAR_DETAIL
                        || (screen.sidePanelType == SidePanelType.COLOR_PICKER && screen.isEditingPillarColor)) {
                    screen.closeSidePanel();
                }
                screen.selectedPillarDetailId = null;
            }
        }
    }

    public static boolean isItemsCached() {
        return ConfigScreenDataManager.isItemsCached();
    }

    public static void warmupAsync() {
        ConfigScreenDataManager.warmupAsync();
    }

    public void resetSearchViewport() {
        scrollOffset = 0.0D;
        targetScrollOffset = 0.0D;
    }

    public void startItemContentTransition() {
        itemContentTransitionStartTime = System.currentTimeMillis();
        itemContentTransitioning = true;
    }

    public void clearActiveSearch() {
        if (focusedSearchField == 1) {
            itemSearchFilter = "";
            itemsListDirty = true;
        } else if (focusedSearchField == 2) {
            tagSearchFilter = "";
            tagsListDirty = true;
        }
        searchTextSelected = false;
        resetSearchViewport();
        startItemContentTransition();
    }

    public final ParticleRange.Migration rangeMigration = new ParticleRange.Migration();

    public Double stepRangeValue(ParticleRange range, String scope, double value, int direction) {
        return ConfigScreenPersistence.stepRangeValue(this, range, scope, value, direction);
    }

    public void offerRangeTooltip(ParticleRange range, double value, int x, int y, int width, int height,
            int mouseX, int mouseY) {
        ConfigScreenPersistence.offerRangeTooltip(this, range, value, x, y, width, height, mouseX, mouseY);
    }

    public static void resetParticleProperties(PillarParticleConfig config) {
        ConfigScreenPersistence.resetParticleProperties(config);
    }

    public static void resetParticleColors(PillarParticleConfig config) {
        ConfigScreenPersistence.resetParticleColors(config);
    }

    public BuildScapeConfigScreen(Screen parent) {
        this.parent = parent;
        uploadBatch.rebase(PillarParticleConfig.get());
        this.title = ComponentHelper.translatable("buildscape.config.title");
        PresetsConfig presets = PresetsConfig.get();
        String lastPreset = BuildscapeClientConfig.get().getLastPreset();
        if (lastPreset == null || lastPreset.isBlank()) lastPreset = presets.getLastAppliedPreset();
        this.selectedPresetIndex = Math.max(0, presets.getPresetKeys().indexOf(lastPreset));

        this.openStartTime = 0L;
        try {
            BuildscapeClientConfig cfg = BuildscapeClientConfig.get();
            String savedTheme = cfg.getUiTheme();
            applyTheme(ConfigThemes.getById(savedTheme));
            ConfigBackgrounds.refreshCustomBackgrounds();
            ConfigBackgrounds.setBackgroundById(cfg.getUiBackground());
            animSpeedIndex = Math.max(0, Math.min(ANIM_SPEEDS.length - 1, cfg.getAnimationSpeedIndex()));
            int savedTab = cfg.getLastActiveTab();
            if (savedTab >= 0 && savedTab < 7) {
                this.selectedTabIndex = savedTab;
            }
            this.rewardCodeFocused = (this.selectedTabIndex == 5);
            if (this.selectedTabIndex == 0 && cfg.isSidePanelExpanded()
                    && hasEditAccess(PillarParticleConfig.EditScope.LIMITED)) {
                this.sidePanelType = SidePanelType.PRESETS;
                this.sidePanelProgress = 1.0f;
                this.isSidePanelOpening = false;
                this.isSidePanelClosing = false;
            }
        } catch (Exception ignored) {}
        initNavItems();
        cacheAvailableItems();
    }

    private void initNavItems() {
        navItems.clear();
        navItems.add(new NavItem("items", "☵", "Items & Tags", "Display items, tags, and presets"));
        navItems.add(new NavItem("particles", "✦", "Particles", "Particle speed, patterns, and colors"));
        navItems.add(new NavItem("pillars", "▲", "Pillar IDs", "List and customize placed pillar blocks"));
        navItems.add(new NavItem("world", "⚙", "World Settings", "Griefing rules, tree felling, and stacking"));
        navItems.add(new NavItem("system", "ℹ", "System", "Client preferences and mod updates"));
        navItems.add(new NavItem("rewards", "★", "Rewards", "Redeem Buildscape Insider Reward codes and view unlocked decor"));
        navItems.add(new NavItem("links", "↗", "Links", "Buildscape resources, releases, and support"));
    }

    private void cacheAvailableItems() {
        ConfigScreenDataManager.cacheAvailableItems(this);
    }

    public static String capitalize(String str) {
        return ConfigScreenDataManager.capitalize(str);
    }

    public void rebuildActiveItemsCache() {
        ConfigScreenDataManager.rebuildActiveItemsCache(this);
    }

    public void loadRegisteredTags() {
        ConfigScreenDataManager.loadRegisteredTags(this);
    }

    public List<Item> getFilteredItemsList() {
        return ConfigScreenDataManager.getFilteredItemsList(this);
    }

    public List<String> getFilteredTagsList() {
        return ConfigScreenDataManager.getFilteredTagsList(this);
    }

    public ItemStack getItemStackFromId(String idStr) {
        return ConfigScreenDataManager.getItemStackFromId(this, idStr);
    }

    public void syncPillars() {
        ConfigScreenDataManager.syncPillars();
    }

    @Override
    public void setWrapperScreen(Object screen) {
        if (screen instanceof Screen s) {
            this.wrapperScreen = s;
        }
    }

    public Screen getWrapperScreen() {
        return wrapperScreen != null ? wrapperScreen : parent;
    }

    @Override
    public void init(Minecraft mc, int width, int height, Consumer<AbstractWidget> addWidget, Consumer<GuiEventListener> removeWidget) {
        ConfigScreenDataManager.resetTagCacheIfLevelChanged(this, mc.level);
        com.kingodogo.buildscape.rewards.PlayerUnlockManager.checkForRemoteUpdatesOnUiOpen();
        currentInstance = this;
        if (this.isOpening || this.openProgress < 0.99f) {
            this.openStartTime = 0L;
            this.isOpening = true;
            this.openProgress = 0.0f;
        }

        this.width = width;
        this.height = height;
        this.addWidgetConsumer = addWidget;
        this.removeWidgetConsumer = removeWidget;

        this.widgets.clear();
        this.tabWidgets.clear();

        cacheAvailableItems();

        String activeTabId = (selectedTabIndex >= 0 && selectedTabIndex < navItems.size()) ? navItems.get(selectedTabIndex).id : "items";
        TabCacheManager.TabViewState state = tabCache.getOrCreate(activeTabId);
        if (!state.isLoaded) {
            ConfigScreenLifecycleHelper.initTabState(this, activeTabId, state);
        }

        SidePanelLayout layout = calculateLayout();
        int tabH = 26;
        int tabGap = 3;
        int panelY = layout.panelY;
        int headerH = 24;
        int navY = panelY + 7 + headerH + 5;
        int startY = navY + 4;
        currentIndicatorY = targetNavIndicatorY = prevNavIndicatorY = startY + selectedTabIndex * (tabH + tabGap);

        if (activeTab != null) {
            activeTab.init();
        }

    }

    @Override
    public void tick() {
        if (uploadBatch.isDue(System.currentTimeMillis())) flushConfigUpload();
        if (availableItems.isEmpty() && ConfigScreenDataManager.itemsCached) {
            cacheAvailableItems();
            rebuildActiveItemsCache();
            loadRegisteredTags();
            itemsListDirty = true;
            tagsListDirty = true;
        }
    }

    // Adaptive GUI scaling.
    public float getGuiUiScale() {
        Minecraft mc = Minecraft.getInstance();
        double mcScale = mc.getWindow() != null ? mc.getWindow().getGuiScale() : 2.0;
        return GuiScaleHelper.calculateUiScale(width, height, mcScale);
    }

    public int getEffectiveWidth() {
        return GuiScaleHelper.getEffectiveWidth(width, getGuiUiScale());
    }

    public int getEffectiveHeight() {
        return GuiScaleHelper.getEffectiveHeight(height, getGuiUiScale());
    }

    public static int scaleSize(int baseSize) {
        return ConfigScreenLegacyLayout.scaleSize(baseSize);
    }

    public static int getScaledButtonHeight() {
        return ConfigScreenLegacyLayout.getScaledButtonHeight();
    }

    public static int getScaledEditBoxHeight() {
        return ConfigScreenLegacyLayout.getScaledEditBoxHeight();
    }

    public static float getStandardTextScale() {
        return ConfigScreenLegacyLayout.getStandardTextScale();
    }

    public int getContentX() {
        return (int) (getEffectiveWidth() * 0.15);
    }

    public int getContentY() {
        return 30;
    }

    public int getContentWidth() {
        return (int) (getEffectiveWidth() * 0.42);
    }

    public int getRightPanelX() {
        return getContentX() + getContentWidth() + 10;
    }

    public int getRightPanelWidth() {
        return (int) (getEffectiveWidth() * 0.42);
    }

    public int getContentHeight() {
        return getEffectiveHeight() - 40;
    }

    public int getVerticalPanelGap() {
        return 4;
    }

    public AbstractConfigTab getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(AbstractConfigTab tab) {
        if (this.activeTab != null) {
            this.activeTab.onClose();
        }
        this.activeTab = tab;
        if (this.activeTab != null) {
            this.activeTab.init();
        }
    }

    public void addTabWidget(GuiEventListener widget) {
        if (widget instanceof AbstractWidget abstractWidget && addWidgetConsumer != null) {
            this.addWidgetConsumer.accept(abstractWidget);
        }
        tabWidgets.add(widget);
    }

    public GuiEventListener addCustomWidget(com.kingodogo.buildscape.client.screen.widget.ICustomWidget widget) {
        if (widget == null || addWidgetConsumer == null) return null;
        AbstractWidget nativeWidget = Services.PLATFORM.wrapCustomWidget(
                widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(),
                ComponentHelper.literal(""), widget);
        addWidgetConsumer.accept(nativeWidget);
        tabWidgets.add(nativeWidget);
        return nativeWidget;
    }

    public void removeTabWidget(GuiEventListener widget) {
        if (widget != null && removeWidgetConsumer != null) {
            this.removeWidgetConsumer.accept(widget);
        }
        tabWidgets.remove(widget);
    }

    public float updateAnimations() {
        return ConfigScreenLifecycleHelper.updateAnimations(this);
    }

    public boolean closeToWorld = false;

    public void startClosing() {
        startClosing(false);
    }

    public void startClosing(boolean toWorld) {
        if (isClosing) return;
        flushConfigUpload();
        this.closeToWorld = toWorld;
        this.isClosing = true;
        this.isOpening = false;
        this.closeStartTime = System.currentTimeMillis();
    }

    public boolean hasOpAccess() {
        return ConfigScreenPersistence.hasOpAccess();
    }

    public boolean hasConfigAccess() {
        return ConfigScreenPersistence.hasConfigAccess();
    }

    public boolean hasEditAccess(PillarParticleConfig.EditScope scope) {
        return ConfigScreenPersistence.hasEditAccess(scope);
    }

    public static void setPaletteColor(List<String> colors, int index, String value) {
        while (colors.size() <= index) {
            colors.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(colors.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
        }
        colors.set(index, value);
    }

    public void persistServerConfig(PillarParticleConfig config) {
        ConfigScreenPersistence.persistServerConfig(this, config);
    }

    private void flushConfigUpload() {
        ConfigScreenPersistence.flushConfigUpload(this);
    }

    public boolean confirmDestructiveAction(String action) {
        return ConfigScreenPersistence.confirmDestructiveAction(this, action);
    }

    public boolean requireConfigModificationAccess() {
        return ConfigScreenPersistence.requireConfigModificationAccess(this);
    }

    public boolean requireConfigModificationAccess(PillarParticleConfig.EditScope scope) {
        return ConfigScreenPersistence.requireConfigModificationAccess(this, scope);
    }

    public boolean requireConfigFilesEditable(boolean items, boolean properties) {
        return ConfigScreenPersistence.requireConfigFilesEditable(this, items, properties);
    }

    public UUID getPlayerUuid() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getUUID() : null;
    }

    public Level getLevel() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level;
    }

    public static class SidePanelLayout {
        public final int panelX;
        public final int panelY;
        public final int panelW;
        public final int panelH;
        public final int frameX;
        public final int frameY;
        public final int frameW;
        public final int frameH;
        public final int frameRight;
        public final int sidePanelX;
        public final int sidePanelY;
        public final int sidePanelW;
        public final int sidePanelH;
        public final boolean isOverlay;

        public SidePanelLayout(int panelX, int panelY, int panelW, int panelH,
                               int frameX, int frameY, int frameW, int frameH, int frameRight,
                               int sidePanelX, int sidePanelY, int sidePanelW, int sidePanelH, boolean isOverlay) {
            this.panelX = panelX;
            this.panelY = panelY;
            this.panelW = panelW;
            this.panelH = panelH;
            this.frameX = frameX;
            this.frameY = frameY;
            this.frameW = frameW;
            this.frameH = frameH;
            this.frameRight = frameRight;
            this.sidePanelX = sidePanelX;
            this.sidePanelY = sidePanelY;
            this.sidePanelW = sidePanelW;
            this.sidePanelH = sidePanelH;
            this.isOverlay = isOverlay;
        }
    }

    public SidePanelLayout calculateLayout() {
        int effW = getEffectiveWidth();
        int effH = getEffectiveHeight();
        GuiScaleHelper.LayoutResult r = GuiScaleHelper.calculateLayout(effW, effH, sidePanelProgress, sidePanelType);
        return new SidePanelLayout(r.panelX, r.panelY, r.panelW, r.panelH,
                r.frameX, r.frameY, r.frameW, r.frameH, r.frameRight,
                r.sidePanelX, r.sidePanelY, r.sidePanelW, r.sidePanelH, false);
    }

    @Override
    public void render(Object poseStackOrGraphics, int mouseX, int mouseY, float partialTick) {
        ConfigScreenRenderer.render(this, poseStackOrGraphics, mouseX, mouseY, partialTick);
    }

    // Items and tags panel rendering.
    public static String trimTextToWidth(Font font, String text, int maximumWidth, boolean keepEnd) {
        String result = text == null ? "" : text;
        while (result.length() > 1 && font.width(result) > maximumWidth) {
            result = keepEnd ? result.substring(1) : result.substring(0, result.length() - 1);
        }
        return result;
    }

    public void renderSectionDivider(Object poseStackOrGraphics, Font font, int x, int y, int w, String label, float alpha) {
        drawText(poseStackOrGraphics, font, label.toUpperCase(Locale.ROOT), x + 5, y + 2, applyAlpha(COLOR_ACCENT, alpha));
        int lineX = x + 12 + font.width(label.toUpperCase(Locale.ROOT));
        if (lineX < x + w - 4) {
            Services.PLATFORM.fill(poseStackOrGraphics, lineX, y + 6, x + w - 4, y + 7, applyAlpha(COLOR_ROW_BORDER, alpha));
        }
    }

    // System setting rows.
    public void startPreviewOpacityDrag(int sliderX, int sliderY, int sliderW, int sliderH, double mouseX) {
        draggingPreviewOpacity = true;
        previewOpacitySliderX = sliderX;
        previewOpacitySliderY = sliderY;
        previewOpacitySliderW = sliderW;
        previewOpacitySliderH = sliderH;
        int pct = Math.max(0, Math.min(100, (int) Math.round(((mouseX - sliderX) / (double) sliderW) * 100.0)));
        BuildscapeClientConfig.get().setPlacementPreviewOpacity(pct);
    }

    public static final CommonId LOGO_TEXTURE = CommonId.of("buildscape", "textures/gui/logo.png");

    public void locatePillarInWorld(PillarIdManager.PillarData data) {
        ConfigScreenLifecycleHelper.locatePillarInWorld(this, data);
    }

    public void renderRowCardBase(Object poseStackOrGraphics, Font font, int x, int y, int w, int h, int clipY, int clipH, String label, String desc, int mouseX, int mouseY, float alpha) {
        ConfigScreenRowWidgets.renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, mouseX, mouseY, alpha);
    }

    public void renderConfigRowToggle(Object poseStackOrGraphics, Font font, int x, int y, int w, int h, int clipY, int clipH, String label, String desc, boolean value, int mouseX, int mouseY, float alpha) {
        ConfigScreenRowWidgets.renderConfigRowToggle(this, poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, value, mouseX, mouseY, alpha);
    }

    public void renderConfigRowCycleDetailed(Object graphics, Font font, int x, int y, int w, int h, int clipY,
                                              int clipH, String label, String description, String value,
                                              int mouseX, int mouseY, float alpha) {
        ConfigScreenRowWidgets.renderConfigRowCycleDetailed(graphics, font, x, y, w, h, clipY, clipH, label, description, value, mouseX, mouseY, alpha);
    }

    public void renderConfigRowSlider(Object poseStackOrGraphics, Font font, int x, int y, int w, int h, int clipY, int clipH, String label, String desc, int percent, int mouseX, int mouseY, float alpha) {
        ConfigScreenRowWidgets.renderConfigRowSlider(this, poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, percent, mouseX, mouseY, alpha);
    }

    public static int getConfigRowButtonWidth(Font font, String buttonText) {
        return ConfigScreenRowWidgets.getConfigRowButtonWidth(font, buttonText);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return ConfigScreenInputHandler.mouseClicked(this, mouseX, mouseY, button);
    }

    public void showFeedback(String message, long durationMillis) {
        feedbackMessage = message;
        feedbackUntil = System.currentTimeMillis() + durationMillis;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return ConfigScreenInputHandler.mouseReleased(this, mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return ConfigScreenInputHandler.mouseDragged(this, mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return ConfigScreenInputHandler.mouseScrolled(this, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return ConfigScreenInputHandler.keyPressed(this, keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return ConfigScreenInputHandler.charTyped(this, codePoint, modifiers);
    }

    @Override
    public Component getNarrationMessage() {
        String tab = selectedTabIndex >= 0 && selectedTabIndex < navItems.size()
                ? navItems.get(selectedTabIndex).title : "Configuration";
        String state = presetNameFocused ? ". Editing preset name"
                : focusedSearchField != 0 ? ". Editing search" : ". Use left and right arrows or Tab to change tabs";
        return ComponentHelper.literal("Buildscape Configuration. " + tab + state);
    }

    @Override
    public void removed() {
        // Closing mid-drag means no release event will save the slider.
        if (draggingPreviewOpacity) {
            draggingPreviewOpacity = false;
            BuildscapeClientConfig.get().save();
        }
        flushConfigUpload();
        if (currentInstance == this) {
            currentInstance = null;
        }
        if (activeTab != null) {
            activeTab.onClose();
        }
    }

    @Override
    public void onClose() {
        removed();
    }
}
