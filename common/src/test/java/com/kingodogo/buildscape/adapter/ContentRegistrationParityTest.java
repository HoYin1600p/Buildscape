package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.item.ModItems;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.ContentRemovalPolicy;
import com.kingodogo.buildscape.registry.RegistrySupplier;
import com.kingodogo.buildscape.trophy.Trophies;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class ContentRegistrationParityTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrapMinecraft() {
        // Trophies touch BuiltInRegistries, which refuse access before Minecraft's bootstrap.
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void actualRegistrationQueuesEqualMainMinusExpectedRemovals() throws Exception {
        ModBlocks.init();
        ModItems.init();
        Trophies.init();
        // main's real registry (helpers, loops and trophies included), captured from a parity dump of main's jar.
        var reference = new String(ContentRegistrationParityTest.class.getResourceAsStream("/main-1.18.2-registry-ids.txt").readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8).lines().filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
        // Content added since the main snapshot above (release 4.2.0). Set BUILDSCAPE_WRITE_REGISTRY_ADDITIONS to a
        // directory to regenerate the file for this version after a deliberate addition.
        var additions = new java.util.ArrayList<String>();
        var additionsStream = ContentRegistrationParityTest.class.getResourceAsStream("/registry-additions-4.2.0.txt");
        if (additionsStream != null) {
            new String(additionsStream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#")).forEach(additions::add);
        }
        String dumpDirectory = System.getenv("BUILDSCAPE_WRITE_REGISTRY_ADDITIONS");
        var dump = new java.util.ArrayList<String>();
        var problems = new java.util.ArrayList<String>();
        for (String kind : new String[]{"block", "item"}) {
            var expected = new TreeSet<String>();
            reference.stream().filter(line -> line.startsWith(kind + " ")).forEach(line -> expected.add(line.substring(kind.length() + 1)));
            assertFalse(expected.isEmpty(), "Missing reference registration ids");
            for (var removal : ContentRemovalPolicy.removals(ContentRemovalPolicy.removalScope("minecraft1211"))) {
                if (kind.equals("block") ? removal.block() : removal.item()) expected.remove(removal.id());
            }
            Collection<RegistrySupplier<?>> queue = kind.equals("block")
                    ? Services.REGISTRY.getRegisteredBlocks() : Services.REGISTRY.getRegisteredItems();
            var actual = new TreeSet<String>();
            queue.forEach(entry -> assertTrue(actual.add(entry.getId()), "Duplicate registered ID: " + entry.getId()));
            var missing = new TreeSet<>(expected);
            missing.removeAll(actual);
            var extra = new TreeSet<>(actual);
            extra.removeAll(expected);
            extra.forEach(id -> dump.add(kind + " " + id));
            var listed = new TreeSet<String>();
            additions.stream().filter(line -> line.startsWith(kind + " ")).forEach(line -> listed.add(line.substring(kind.length() + 1)));
            var stale = new TreeSet<>(listed);
            stale.removeAll(actual);
            extra.removeAll(listed);
            if (!missing.isEmpty() || !extra.isEmpty() || !stale.isEmpty()) {
                problems.add(kind + " registry differs from main minus the removal policy plus the listed 4.2.0 additions; missing "
                        + missing.size() + ": " + missing + "; unexpected " + extra.size() + ": " + extra
                        + "; listed but not registered " + stale.size() + ": " + stale);
            }
        }
        if (dumpDirectory != null && !dump.isEmpty()) {
            Files.write(Path.of(dumpDirectory).resolve("registry-additions-" + System.getProperty("buildscape.targetMinecraft") + ".txt"), dump);
        }
        assertTrue(problems.isEmpty(), String.join(System.lineSeparator(), problems));
    }

    private static TreeSet<String> declaredIds(Path file, String call) throws Exception {
        String source = Files.readString(file).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//[^\\r\\n]*", "");
        var matcher = Pattern.compile("\\b" + call + "\\s*\\(\\s*\"([a-z0-9_]+)\"").matcher(source);
        var ids = new TreeSet<String>();
        while (matcher.find()) ids.add("buildscape:" + matcher.group(1));
        return ids;
    }

    private static Path repositoryRoot() {
        for (Path root = Path.of("").toAbsolutePath(); root != null; root = root.getParent()) {
            if (Files.isRegularFile(root.resolve("sync/1.21.1/removals.json"))) return root;
        }
        throw new IllegalStateException("Cannot locate reference registration sources");
    }
}
