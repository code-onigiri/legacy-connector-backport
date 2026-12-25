package dev.modding.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.damagesource.DamageSource;

/** Sites of coremod hooks whose place in 1.20.1 hands other values than the one in 1.21.1. */
public final class HostSites1710 {
    private HostSites1710() {
    }

    public static int armorProtection(Iterable<net.minecraft.world.item.ItemStack> stacks, DamageSource source, int total) {
        var site = CoremodSitesWorld.ARMOR_PROTECTION;
        if (!site.active()) return total;
        List<ItemStack> items = new ArrayList<>();
        for (var s : stacks) items.add(ItemStack.mcc$wrap(s));
        return site.modify(0, total, items.toArray(new ItemStack[0]), legacyconnector.v1_7_10.net.minecraft.util.DamageSource.mcc$wrap(source)) instanceof Number n
                ? n.intValue() : total;
    }
}
