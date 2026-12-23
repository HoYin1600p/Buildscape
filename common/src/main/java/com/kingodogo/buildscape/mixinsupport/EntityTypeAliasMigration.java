package com.kingodogo.buildscape.mixinsupport;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.ContentRemovalPolicy;
import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.ValueInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves retired {@code buildscape:*} entity IDs to their vanilla {@link EntityType}
 * replacements during {@link EntityType#by(ValueInput)} loading across all loaders.
 */
public final class EntityTypeAliasMigration {
    private static final Logger LOGGER = LoggerFactory.getLogger(EntityTypeAliasMigration.class);
    private static final String DEFAULT_SCOPE = "minecraft264";
    private static final Map<String, Map<String, Identifier>> CACHE = new ConcurrentHashMap<>();

    private EntityTypeAliasMigration() {}

    public static String currentScope() {
        try {
            var factory = Services.BLOCK_FACTORY;
            if (factory != null) {
                return ContentRemovalPolicy.removalScope(factory.versionCluster());
            }
        } catch (IllegalStateException | ServiceConfigurationError | LinkageError e) {
            LOGGER.debug("Falling back to default entity alias scope '{}' because Services.BLOCK_FACTORY is unavailable", DEFAULT_SCOPE, e);
        }
        return DEFAULT_SCOPE;
    }

    public static Identifier resolveAliasId(String sourceId, String scope) {
        if (sourceId == null || sourceId.isEmpty() || sourceId.startsWith("minecraft:")) {
            return null;
        }
        String resolvedScope = (scope == null || scope.isEmpty()) ? DEFAULT_SCOPE : scope;
        Map<String, Identifier> table = CACHE.computeIfAbsent(resolvedScope, EntityTypeAliasMigration::buildTable);
        return table.get(sourceId);
    }

    public static Optional<EntityType<?>> resolveAlias(ValueInput input) {
        if (input == null) {
            return Optional.empty();
        }
        String id = input.getStringOr("id", "");
        Identifier targetId = resolveAliasId(id, currentScope());
        if (targetId == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(targetId);
    }

    private static Map<String, Identifier> buildTable(String scope) {
        Map<String, Identifier> table = new HashMap<>();
        for (VanillaReplacementAliases.Alias alias : VanillaReplacementAliases.forCluster(scope)) {
            if (alias.entity() && alias.target() != null) {
                table.putIfAbsent(alias.source(), Identifier.parse(alias.target()));
            }
        }
        return Map.copyOf(table);
    }
}
