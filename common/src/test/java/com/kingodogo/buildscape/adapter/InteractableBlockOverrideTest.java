package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.ICommonInteractable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads class files, because getDeclaredClasses() omits the anonymous blocks the factory creates. */
class InteractableBlockOverrideTest {
    private static final String OWN = "com/kingodogo/buildscape/";
    private static final String FACTORY = OWN + "adapter/BlockFactory";
    private static final String USE = Type.getMethodDescriptor(Type.getType(InteractionResult.class),
            Type.getType(BlockState.class), Type.getType(Level.class), Type.getType(BlockPos.class),
            Type.getType(Player.class), Type.getType(InteractionHand.class), Type.getType(BlockHitResult.class));
    private static final String ON_INTERACT = Type.getMethodDescriptor(Type.getType(InteractionResult.class),
            Type.getType(Level.class), Type.getType(BlockPos.class), Type.getType(BlockState.class),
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
                    for (String current = name; !block && !current.equals("java/lang/Object"); ) {
                        ClassNode node = read(current);
                        block = current.equals(Type.getInternalName(Block.class));
                        interactable |= node.interfaces.contains(Type.getInternalName(ICommonInteractable.class));
                        current = node.superName;
                    }
                    if (!block || !interactable) continue;
                    checked++;
                    if (!forwardsUse(name)) missing.add(name + " extends " + read(name).superName);
                }
            }
        }
        assertTrue(checked >= 30, "Scan found only " + checked + " interactable blocks");
        assertTrue(missing.isEmpty(), "use(...) does not reach onInteract:\n" + String.join("\n", missing));
    }

    @Test
    void unrelatedUseOverrideDoesNotCount() throws IOException {
        assertFalse(forwardsUse(Type.getInternalName(LeverBlock.class)));
    }

    /** Whether the inherited or declared use(...) calls onInteract, possibly by way of super.use(...). */
    private static boolean forwardsUse(String blockClass) throws IOException {
        for (String current = blockClass; !current.equals(Type.getInternalName(BlockBehaviour.class)); ) {
            ClassNode node = read(current);
            for (MethodNode method : node.methods) {
                if (!method.name.equals("use") || !method.desc.equals(USE)) continue;
                boolean callsSuper = false;
                for (AbstractInsnNode instruction : method.instructions) {
                    if (!(instruction instanceof MethodInsnNode call)) continue;
                    if (call.name.equals("onInteract") && call.desc.equals(ON_INTERACT)) return true;
                    callsSuper |= call.getOpcode() == Opcodes.INVOKESPECIAL
                            && call.name.equals("use") && call.desc.equals(USE);
                }
                if (!callsSuper) return false;
            }
            current = node.superName;
        }
        return false;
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
