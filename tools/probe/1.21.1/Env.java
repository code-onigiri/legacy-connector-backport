import net.minecraft.core.HolderLookup;

/** What the two versions start differently. */
public final class Env {
    public static void main(String[] a) throws Exception {
        java.io.PrintStream out = System.out;
        HolderLookup.Provider registries = boot();
        System.setOut(out); // the game sends it to its log
        ComponentProbe.run(registries);
    }

    private static HolderLookup.Provider boot() throws Exception {
        // NeoForge asks its loader for the mod list
        for (var m : Class.forName("net.neoforged.fml.loading.LoadingModList").getMethods()) {
            if (!m.getName().equals("of")) continue;
            Object[] args = new Object[m.getParameterCount()];
            for (int i = 0; i < args.length; i++) args[i] = m.getParameterTypes()[i] == java.util.Map.class ? java.util.Map.of() : java.util.List.of();
            m.invoke(null, args);
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        return net.minecraft.data.registries.VanillaRegistries.createLookup();
    }
}
