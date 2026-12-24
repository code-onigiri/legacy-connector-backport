import dev.modding.legacyconnector.host.component.Components;
import dev.modding.legacyconnector.host.component.CustomData;
import dev.modding.legacyconnector.host.component.DataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the two versions start differently. */
public final class Env {
    public static void main(String[] a) throws Exception {
        java.io.PrintStream out = System.out;
        HolderLookup.Provider registries = boot();
        System.setOut(out); // the game sends it to its log
        ComponentProbe.run(registries);
        changedInPlace();
    }

    /** 1.20.1 code writes into the tag of a stack; a value read before must still tell that the data changed. */
    private static void changedInPlace() {
        CompoundTag tag = new CompoundTag(), inner = new CompoundTag();
        inner.putInt("charge", 1);
        tag.put("own", inner);
        ItemStack stack = new ItemStack(Items.STICK);
        Components.set(stack, DataComponents.CUSTOM_DATA, CustomData.of(tag));
        CustomData before = Components.get(stack, DataComponents.CUSTOM_DATA);
        check(before.equals(Components.get(stack, DataComponents.CUSTOM_DATA)), "read twice");
        stack.getTag().getCompound("own").putInt("charge", 2);
        CustomData nested = Components.get(stack, DataComponents.CUSTOM_DATA);
        check(!before.equals(nested), "nested change");
        stack.getTag().putInt("top", 1);
        check(!nested.equals(Components.get(stack, DataComponents.CUSTOM_DATA)), "change at the top");
        Components.set(stack, DataComponents.CUSTOM_DATA, before);
        stack.getTag().getCompound("own").putInt("charge", 3);
        check(before.copyTag().getCompound("own").getInt("charge") == 1, "change after a write");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        System.err.println("in place: " + what + " ok");
    }

    private static HolderLookup.Provider boot() {
        net.minecraft.SharedConstants.tryDetectVersion();
        try {
            net.minecraft.server.Bootstrap.bootStrap();
        } catch (Throwable t) {
            // Forge's network needs its loader; by then everything is registered
            if (BuiltInRegistries.ITEM.size() < 1000) throw t;
        }
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
