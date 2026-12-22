package com.kingodogo.buildscape.mixin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guard against non-private static helper methods on concrete/abstract {@code @Mixin} classes,
 * which Sponge Mixin rejects at startup with {@code InvalidMixinException}.
 */
class MixinVisibilityTest {
    private static final String MIXIN_DESC = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String OVERWRITE_DESC = "Lorg/spongepowered/asm/mixin/Overwrite;";

    @Test
    void mixinClassesDeclareNoNonPrivateStaticMethods() throws IOException {
        JsonObject config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("buildscape.mixins.json")) {
            assertNotNull(stream, "buildscape.mixins.json must be on the test classpath");
            config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String basePackage = config.get("package").getAsString();
        ClassLoader loader = getClass().getClassLoader();
        List<String> violations = new ArrayList<>();
        int checked = 0;

        for (String section : List.of("mixins", "client", "server")) {
            JsonArray entries = config.getAsJsonArray(section);
            if (entries == null) {
                continue;
            }
            for (var element : entries) {
                String className = basePackage + "." + element.getAsString();
                ClassNode node = readClass(loader, className);
                if (node == null) {
                    violations.add("Missing configured mixin class: " + className);
                    continue;
                }
                if ((node.access & Opcodes.ACC_INTERFACE) != 0) {
                    continue;
                }
                if (!hasAnnotation(node.visibleAnnotations, node.invisibleAnnotations, MIXIN_DESC)) {
                    continue;
                }
                checked++;
                for (MethodNode method : node.methods) {
                    if ("<clinit>".equals(method.name)) {
                        continue;
                    }
                    boolean isStatic = (method.access & Opcodes.ACC_STATIC) != 0;
                    boolean isPrivate = (method.access & Opcodes.ACC_PRIVATE) != 0;
                    boolean isSynthetic = (method.access & Opcodes.ACC_SYNTHETIC) != 0;
                    if (isStatic && !isPrivate && !isSynthetic
                            && !hasAnnotation(method.visibleAnnotations, method.invisibleAnnotations, OVERWRITE_DESC)) {
                        violations.add(className + "#" + method.name + method.desc);
                    }
                }
            }
        }

        assertTrue(checked > 0, "Expected at least one concrete/abstract @Mixin class in buildscape.mixins.json");
        assertTrue(violations.isEmpty(),
                "Mixin classes must not declare non-private static methods:\n" + String.join("\n", violations));
    }

    private static ClassNode readClass(ClassLoader loader, String binaryName) throws IOException {
        String resource = binaryName.replace('.', '/') + ".class";
        try (InputStream stream = loader.getResourceAsStream(resource)) {
            if (stream == null) {
                return null;
            }
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static boolean hasAnnotation(List<AnnotationNode> visible, List<AnnotationNode> invisible, String descriptor) {
        if (visible != null) {
            for (AnnotationNode annotation : visible) {
                if (descriptor.equals(annotation.desc)) {
                    return true;
                }
            }
        }
        if (invisible != null) {
            for (AnnotationNode annotation : invisible) {
                if (descriptor.equals(annotation.desc)) {
                    return true;
                }
            }
        }
        return false;
    }
}
