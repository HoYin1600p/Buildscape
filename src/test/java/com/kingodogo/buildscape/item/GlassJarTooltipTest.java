package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.platform.IPlatformAdapter;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
@Tag("needs-vanilla-minecraft")
class GlassJarTooltipTest {

    @BeforeAll
    static void bootstrap() throws Exception {
        try {
            Class<?> testBootstrap = Class.forName("com.kingodogo.buildscape.TestBootstrap");
            testBootstrap.getMethod("initialize").invoke(null);
            return;
        } catch (ClassNotFoundException ignored) {
            // Older version clusters do not ship TestBootstrap.
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        try {
            Class<?> initClass = Class.forName("net.minecraft.core.component.DataComponentInitializers");
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            Class<?> vanilla = Class.forName("net.minecraft.data.registries.VanillaRegistries");
            Object initializers = registries.getField("DATA_COMPONENT_INITIALIZERS").get(null);
            Object lookup = invokeCreateLookup(vanilla);
            Object built = initClass.getMethod("build", Class.forName("net.minecraft.core.HolderLookup$Provider"))
                    .invoke(initializers, lookup);
            Class<?> pendingClass = Class.forName("net.minecraft.core.component.DataComponentInitializers$PendingComponents");
            Method apply = pendingClass.getMethod("apply");
            for (Object pending : (Iterable<?>) built) {
                apply.invoke(pending);
            }
        } catch (ClassNotFoundException ignored) {
            // Pre-26.x versions do not require DataComponentInitializers.
        }
    }

    private static Object invokeCreateLookup(Class<?> vanilla) throws ReflectiveOperationException {
        try {
            return vanilla.getMethod("createLookup").invoke(null);
        } catch (NoSuchMethodException ignored) {
            return vanilla.getMethod("createWorldLookup").invoke(null);
        }
    }

    @Test
    void returnsNothingForNullOrEmptyFlaggedTag() {
        List<Component> lines = new ArrayList<>();
        IPlatformAdapter platform = adapter(identityMap(), identityMap(), identityMap(), identityMap());
        GlassJarItem.appendStoredTooltipFromTag(null, lines::add, platform);
        assertTrue(lines.isEmpty());

        CompoundTag root = new CompoundTag();
        CompoundTag itemTag = nonEmptyTag("item");
        Map<CompoundTag, Map<String, Boolean>> booleans = identityMap();
        booleans.put(root, Map.of("IsEmpty", Boolean.TRUE));
        Map<CompoundTag, Map<String, CompoundTag>> compounds = identityMap();
        compounds.put(root, Map.of("StoredItem", itemTag));
        Map<CompoundTag, Map<String, Integer>> ints = identityMap();
        ints.put(itemTag, Map.of("RealCount", 32));
        Map<CompoundTag, ItemStack> items = identityMap();
        items.put(itemTag, new ItemStack(Items.APPLE));
        GlassJarItem.appendStoredTooltipFromTag(root, lines::add, adapter(booleans, compounds, ints, items));
        assertTrue(lines.isEmpty());
    }

    @Test
    void appendsStoredItemCountAndXpLiquidLevelInGray() {
        CompoundTag root = new CompoundTag();
        CompoundTag itemTag = nonEmptyTag("item");
        itemTag.putInt("count", 32);
        CompoundTag liquidTag = nonEmptyTag("liquid");

        Map<CompoundTag, Map<String, Boolean>> booleans = identityMap();
        booleans.put(root, Map.of("IsEmpty", Boolean.FALSE));
        Map<CompoundTag, Map<String, CompoundTag>> compounds = identityMap();
        compounds.put(root, Map.of("StoredItem", itemTag, "StoredLiquidItem", liquidTag));
        Map<CompoundTag, Map<String, Integer>> ints = identityMap();
        ints.put(itemTag, Map.of("RealCount", 32, "count", 32));
        ints.put(root, Map.of("LiquidLevel", 2));
        Map<CompoundTag, ItemStack> items = identityMap();
        items.put(itemTag, new ItemStack(Items.APPLE));
        items.put(liquidTag, new ItemStack(Items.EXPERIENCE_BOTTLE));

        List<Component> lines = new ArrayList<>();
        GlassJarItem.appendStoredTooltipFromTag(root, lines::add, adapter(booleans, compounds, ints, items));

        assertEquals(2, lines.size());
        TextColor gray = TextColor.fromLegacyFormat(ChatFormatting.GRAY);
        assertTrue(lines.get(0).getString().contains("Stored:"));
        assertTrue(lines.get(0).getString().contains("x32"));
        assertEquals(gray, lines.get(0).getStyle().getColor());
        assertTrue(lines.get(1).getString().contains("Stored Liquid:"));
        assertTrue(lines.get(1).getString().contains("(2/3)"));
        assertEquals(gray, lines.get(1).getStyle().getColor());
    }

    @Test
    void skipsLiquidLineWhenLevelIsZero() {
        CompoundTag root = new CompoundTag();
        CompoundTag liquidTag = nonEmptyTag("liquid");

        Map<CompoundTag, Map<String, Boolean>> booleans = identityMap();
        booleans.put(root, Map.of("IsEmpty", Boolean.FALSE));
        Map<CompoundTag, Map<String, CompoundTag>> compounds = identityMap();
        compounds.put(root, Map.of("StoredLiquidItem", liquidTag));
        Map<CompoundTag, Map<String, Integer>> ints = identityMap();
        ints.put(root, Map.of("LiquidLevel", 0));
        Map<CompoundTag, ItemStack> items = identityMap();
        items.put(liquidTag, new ItemStack(Items.EXPERIENCE_BOTTLE));

        List<Component> lines = new ArrayList<>();
        GlassJarItem.appendStoredTooltipFromTag(root, lines::add, adapter(booleans, compounds, ints, items));
        assertTrue(lines.isEmpty());
    }

    private static CompoundTag nonEmptyTag(String marker) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(marker, true);
        return tag;
    }

    private static <V> Map<CompoundTag, V> identityMap() {
        return new IdentityHashMap<>();
    }

    private static MutableComponent createLiteral(String text) {
        try {
            Method literal = Component.class.getMethod("literal", String.class);
            return (MutableComponent) literal.invoke(null, text);
        } catch (ReflectiveOperationException ignored) {
            try {
                Class<?> textComponent = Class.forName("net.minecraft.network.chat.TextComponent");
                return (MutableComponent) textComponent.getConstructor(String.class).newInstance(text);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("Unable to create literal Component", ex);
            }
        }
    }

    private static IPlatformAdapter adapter(
            Map<CompoundTag, Map<String, Boolean>> booleans,
            Map<CompoundTag, Map<String, CompoundTag>> compounds,
            Map<CompoundTag, Map<String, Integer>> ints,
            Map<CompoundTag, ItemStack> items) {
        Map<CompoundTag, Map<String, Boolean>> idBooleans = booleans;
        Map<CompoundTag, Map<String, CompoundTag>> idCompounds = compounds;
        Map<CompoundTag, Map<String, Integer>> idInts = ints;
        Map<CompoundTag, ItemStack> idItems = items;
        return (IPlatformAdapter) Proxy.newProxyInstance(
                GlassJarTooltipTest.class.getClassLoader(),
                new Class<?>[]{IPlatformAdapter.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getTagBoolean".equals(name)) {
                        Map<String, Boolean> map = idBooleans.get(args[0]);
                        return map != null && map.containsKey(args[1]) ? map.get(args[1]) : args[2];
                    }
                    if ("getTagCompound".equals(name)) {
                        Map<String, CompoundTag> map = idCompounds.get(args[0]);
                        return map != null ? map.get(args[1]) : null;
                    }
                    if ("getTagInt".equals(name)) {
                        Map<String, Integer> map = idInts.get(args[0]);
                        return map != null && map.containsKey(args[1]) ? map.get(args[1]) : args[2];
                    }
                    if ("loadSingleItemStack".equals(name)) {
                        return idItems.getOrDefault(args[0], ItemStack.EMPTY);
                    }
                    if ("literal".equals(name)) {
                        return createLiteral((String) args[0]);
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }
}
