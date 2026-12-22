package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.ICommonInteractable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads class files, because getDeclaredClasses() omits the anonymous blocks the factory creates. */
class InteractableBlockOverrideTest {
    private static final String OWN = "com/kingodogo/buildscape/";
    private static final String FACTORY = OWN + "adapter/BlockFactory";
    private static final String USE = Type.getMethodDescriptor(Type.getType(InteractionResult.class),
            Type.getType(BlockState.class), Type.getType(Level.class), Type.getType(BlockPos.class),
            Type.getType(Player.class), Type.getType(InteractionHand.class), Type.getType(BlockHitResult.class));

    @Test
    void everyInteractableBlockForwardsUse() throws IOException {
        Set<String> seen = new HashSet<>();
        ArrayDeque<String> factoryClasses = new ArrayDeque<>(List.of(FACTORY));
        List<String> missing = new ArrayList<>();
        int checked = 0;
        while (!factoryClasses.isEmpty()) {
            for (MethodNode method : read(factoryClasses.remove()).methods) {
                for (AbstractInsnNode instruction : method.instructions) {
                    if (instruction.getOpcode() != Opcodes.NEW) continue;
                    String name = ((TypeInsnNode) instruction).desc;
                    if (!name.startsWith(OWN) || !seen.add(name)) continue;
                    if (name.startsWith(FACTORY + "$")) factoryClasses.add(name);

                    boolean block = false;
                    boolean interactable = false;
                    boolean overrides = false;
                    String parent = null;
                    for (String current = name; !block && !current.equals("java/lang/Object"); ) {
                        ClassNode node = read(current);
                        block = current.equals(Type.getInternalName(Block.class));
                        interactable |= node.interfaces.contains(Type.getInternalName(ICommonInteractable.class));
                        if (current.startsWith(OWN)) {
                            overrides |= node.methods.stream()
                                    .anyMatch(m -> m.name.equals("use") && m.desc.equals(USE));
                            parent = node.superName;
                        }
                        current = node.superName;
                    }
                    if (!block || !interactable) continue;
                    checked++;
                    if (!overrides) missing.add(name + " extends " + parent);
                }
            }
        }
        assertTrue(checked >= 30, "Scan found only " + checked + " interactable blocks");
        assertTrue(missing.isEmpty(), "Missing use(...) override:\n" + String.join("\n", missing));
    }

    private static ClassNode read(String name) throws IOException {
        try (InputStream bytes = InteractableBlockOverrideTest.class.getClassLoader()
                .getResourceAsStream(name + ".class")) {
            assertNotNull(bytes, "Missing class file: " + name);
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }
}
