package com.kingodogo.buildscape.command;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.network.ClaimCodeCommandPacket;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class BuildscapeCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        FireworkTestCommand.register(dispatcher);

        LiteralArgumentBuilder<CommandSourceStack> buildscapeCommand = Commands.literal("buildscape")
                .then(Commands.literal("recover")
                        .then(Commands.literal("PillarData")
                                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                                .executes(context -> {
                                    CommandSourceStack source = context.getSource();
                                    MinecraftServer server = source.getServer();

                                    if (server == null || !server.isRunning()) {
                                        Services.PLATFORM.sendCommandFailure(source, "Server is not running");
                                        return 0;
                                    }

                                    PillarIdManager manager = PillarIdManager.get();
                                    if (manager == null) {
                                        Services.PLATFORM.sendCommandFailure(source, "PillarIdManager is not available");
                                        return 0;
                                    }

                                    Services.PLATFORM.sendCommandSuccess(source, "Starting pillar recovery...", true);

                                    server.execute(() -> {
                                        try {
                                            manager.recoverPillarsFromWorld(server, false);
                                            Services.PLATFORM.sendCommandSuccess(source, "Pillar recovery completed. Check console for details.", true);
                                        } catch (Exception e) {
                                            Services.PLATFORM.sendCommandFailure(source, "Error during recovery: " + e.getMessage());
                                            e.printStackTrace();
                                        }
                                    });

                                    return 1;
                                })))
                .then(Commands.literal("cosmatics")
                        .then(Commands.literal("UNLOCK")
                                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                                .executes(context -> {
                                    Services.PLATFORM.sendCommandFailure(context.getSource(),
                                            "Cosmetic unlocks are managed via Insider Rewards and cannot be forced with this command.");
                                    return 0;
                                })))
                .then(Commands.literal("cosmetics")
                        .then(Commands.literal("UNLOCK")
                                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                                .executes(context -> {
                                    Services.PLATFORM.sendCommandFailure(context.getSource(),
                                            "Cosmetic unlocks are managed via Insider Rewards and cannot be forced with this command.");
                                    return 0;
                                })))
                .then(Commands.literal("code")
                        .then(Commands.argument("code", greedyStringArgument())
                                .executes(context -> {
                                    CommandSourceStack source = context.getSource();
                                    if (!(source.getEntity() instanceof ServerPlayer player)) {
                                        Services.PLATFORM.sendCommandFailure(source, "Only players can redeem Buildscape Insider Reward codes.");
                                        return 0;
                                    }
                                    String code = StringArgumentType.getString(context, "code").trim();
                                    if (code.isEmpty()) {
                                        Services.PLATFORM.sendCommandFailure(source, "Please provide a code.");
                                        return 0;
                                    }
                                    if (code.length() > ClaimCodeCommandPacket.MAX_CODE_LENGTH
                                            || code.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > ClaimCodeCommandPacket.MAX_CODE_LENGTH) {
                                        Services.PLATFORM.sendCommandFailure(source, "Code is too long (max "
                                                + ClaimCodeCommandPacket.MAX_CODE_LENGTH + " UTF-8 bytes).");
                                        return 0;
                                    }
                                    PacketFactory.sendToPlayer(player, new ClaimCodeCommandPacket(code));
                                    return 1;
                                })));

        dispatcher.register(buildscapeCommand);
    }

    @SuppressWarnings("unchecked")
    private static ArgumentType<String> greedyStringArgument() {
        try {
            // Minecraft 26.4 release requires SerializableArgument wrappers; 26.4-pre.1 uses raw Brigadier.
            Class<?> stringArgument = Class.forName("net.minecraft.commands.arguments.StringArgument");
            return (ArgumentType<String>) stringArgument.getMethod("greedyString").invoke(null);
        } catch (ReflectiveOperationException ignored) {
            return StringArgumentType.greedyString();
        }
    }
}
