package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RemovedSignChestMigrationTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void upgradesLegacyFlatSignWithFilteredColorAndGlow() {
        CompoundTag saved = base("buildscape:bamboo_sign_block_entity");
        saved.putString("Text1", "{\"text\":\"Line 1\"}");
        saved.putString("Text2", "Plain line");
        saved.putString("Text3", "{\"text\":\"\"}");
        saved.putString("Text4", "{\"text\":\"\"}");
        saved.putString("FilteredText1", "{\"text\":\"Filtered 1\"}");
        saved.putString("FilteredText2", "Plain filtered");
        saved.putString("Color", "blue");
        saved.putBoolean("GlowingText", true);

        CompoundTag converted = RemovedBlockEntityData.convertSign(saved, "minecraft:sign");
        assertEquals("minecraft:sign", converted.getStringOr("id", ""));
        assertTrue(converted.contains("front_text"));
        assertFalse(converted.contains("Text1"));
        CompoundTag front = converted.getCompound("front_text").orElseThrow();
        assertEquals("blue", front.getStringOr("color", ""));
        assertTrue(front.getBooleanOr("has_glowing_text", false));
        ListTag messages = front.getListOrEmpty("messages");
        assertEquals(4, messages.size());
        assertEquals("Line 1", extractText(messages.get(0)));
        assertEquals("Plain line", extractText(messages.get(1)));
        ListTag filtered = front.getListOrEmpty("filtered_messages");
        assertEquals(4, filtered.size());
        assertEquals("Filtered 1", extractText(filtered.get(0)));
        assertEquals("Plain filtered", extractText(filtered.get(1)));
    }

    @Test
    void upgradesPre1215JsonSignMessages() {
        CompoundTag saved = base("buildscape:mangrove_sign_block_entity");
        CompoundTag front = new CompoundTag();
        ListTag messages = new ListTag();
        messages.add(StringTag.valueOf("{\"text\":\"Hello\",\"color\":\"gold\"}"));
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf("\"\""));
        front.put("messages", messages);
        front.putString("color", "black");
        front.putBoolean("has_glowing_text", false);
        saved.put("front_text", front);

        CompoundTag converted = RemovedBlockEntityData.convertSign(saved, "minecraft:sign");
        assertEquals("minecraft:sign", converted.getStringOr("id", ""));
        CompoundTag upgradedFront = converted.getCompound("front_text").orElseThrow();
        var first = upgradedFront.getListOrEmpty("messages").get(0);
        assertFalse(first instanceof StringTag s && s.value().startsWith("{"),
                "JSON message string should be unflattened: " + first);
        assertEquals("Hello", extractText(first));
    }

    @Test
    void upgradesChestJsonCustomNameAndLeavesPlainNameAlone() {
        CompoundTag jsonChest = base("buildscape:copper_chest");
        jsonChest.putString("CustomName", "{\"text\":\"Treasure Chest\"}");
        CompoundTag convertedJson = RemovedBlockEntityData.convertChest(jsonChest, "minecraft:chest");
        assertEquals("minecraft:chest", convertedJson.getStringOr("id", ""));
        var upgradedName = convertedJson.get("CustomName");
        assertNotNull(upgradedName);
        assertFalse(upgradedName instanceof StringTag s && s.value().startsWith("{"),
                "JSON CustomName should be unflattened: " + upgradedName);
        assertEquals("Treasure Chest", extractText(upgradedName));

        CompoundTag plainChest = base("buildscape:copper_chest");
        plainChest.putString("CustomName", "Plain Chest");
        CompoundTag convertedPlain = RemovedBlockEntityData.convertChest(plainChest, "minecraft:chest");
        assertEquals("Plain Chest", convertedPlain.getStringOr("CustomName", ""));
    }

    @Test
    void preservesModernJsonShapedSignAndChestTextWhenDataVersionIsCurrent() {
        int current = net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version();
        String literal = "{\"text\":\"literal\"}";

        CompoundTag modernSign = base("buildscape:mangrove_sign_block_entity");
        modernSign.putInt("DataVersion", current);
        CompoundTag front = new CompoundTag();
        ListTag messages = new ListTag();
        messages.add(StringTag.valueOf(literal));
        messages.add(StringTag.valueOf("[\"a\"]"));
        messages.add(StringTag.valueOf("\"quoted\""));
        messages.add(StringTag.valueOf(""));
        front.put("messages", messages);
        front.putString("color", "black");
        front.putBoolean("has_glowing_text", false);
        modernSign.put("front_text", front);

        CompoundTag convertedSign = RemovedBlockEntityData.convertSign(modernSign, "minecraft:sign");
        ListTag convertedMessages = convertedSign.getCompound("front_text").orElseThrow().getListOrEmpty("messages");
        assertEquals(literal, ((StringTag) convertedMessages.get(0)).value());
        assertEquals("[\"a\"]", ((StringTag) convertedMessages.get(1)).value());
        assertEquals("\"quoted\"", ((StringTag) convertedMessages.get(2)).value());

        CompoundTag modernChest = base("buildscape:copper_chest");
        modernChest.putInt("DataVersion", current);
        modernChest.putString("CustomName", literal);
        CompoundTag convertedChest = RemovedBlockEntityData.convertChest(modernChest, "minecraft:chest");
        assertEquals(literal, convertedChest.getStringOr("CustomName", ""));
    }

    private static CompoundTag base(String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("x", 0);
        tag.putInt("y", 64);
        tag.putInt("z", 0);
        return tag;
    }

    private static String extractText(net.minecraft.nbt.Tag tag) {
        if (tag instanceof StringTag s) return s.value();
        if (tag instanceof CompoundTag c) return c.getStringOr("text", "");
        return "";
    }
}
