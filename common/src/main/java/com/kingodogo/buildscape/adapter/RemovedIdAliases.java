package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;

/** Installs loader aliases without introducing duplicate entries or numeric IDs. */
public final class RemovedIdAliases {
    private RemovedIdAliases() {}

    public static void register(Registry<?> registry, BiConsumer<Identifier, Identifier> install) {
        if (Services.isVersionCluster("minecraft1182")) return;
        boolean blocks = registry.key().equals(Registries.BLOCK);
        boolean items = registry.key().equals(Registries.ITEM);
        boolean entities = registry.key().equals(Registries.ENTITY_TYPE);
        if (!blocks && !items && !entities) {
            throw new IllegalArgumentException("Replacement aliases require the block, item or entity type registry");
        }
        Services.PLATFORM.wrapRegistryAction(() -> {
            for (var alias : VanillaReplacementAliases.forCluster("minecraft262")) {
                if (!(blocks ? alias.block() : items ? alias.item() : alias.entity())) continue;
                Identifier source = Identifier.parse(alias.source());
                // A still-registered ID retains its meaning until its removal is applied.
                if (registry.containsKey(source)) continue;
                Identifier target = Identifier.parse(alias.target());
                if (!registry.containsKey(target)) {
                    if (com.kingodogo.buildscape.registry.ContentRemovalPolicy.getAutoRemovedAliases().containsKey(alias.source())) {
                        continue;
                    }
                    throw new IllegalStateException("Missing vanilla replacement for " + source + ": " + target);
                }
                install.accept(source, target);
            }
        });
    }
}
