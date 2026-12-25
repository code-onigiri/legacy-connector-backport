package lcsub;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Marks the private methods of the mixins on interfaces as synthetic. The Mixin of Forge 1.20.1 takes private methods in such a mixin only then, and
 * the handlers of {@code mixinplugin.interfaces.Inject} are private.
 */
public final class InterfaceMixins {
    /** classes-dir */
    public static void main(String[] args) throws IOException {
        List<Path> files;
        try (Stream<Path> s = Files.walk(Path.of(args[0]))) {
            files = s.filter(p -> p.toString().endsWith(".class") && p.toString().replace('\\', '/').contains("/mixin/")).toList();
        }
        int marked = 0;
        for (Path file : files) {
            ClassReader in = new ClassReader(Files.readAllBytes(file));
            if ((in.getAccess() & Opcodes.ACC_INTERFACE) == 0) continue;
            ClassNode node = new ClassNode();
            in.accept(node, 0);
            boolean changed = false;
            for (MethodNode m : node.methods) {
                if ((m.access & Opcodes.ACC_PRIVATE) == 0 || (m.access & Opcodes.ACC_SYNTHETIC) != 0) continue;
                m.access |= Opcodes.ACC_SYNTHETIC;
                changed = true;
                marked++;
            }
            if (!changed) continue;
            ClassWriter out = new ClassWriter(0);
            node.accept(out);
            Files.write(file, out.toByteArray());
        }
        System.out.println(marked + " private methods of interface mixins marked");
    }
}
