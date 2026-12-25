package dev.modding.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;

/** Sites of coremod hooks whose place in 1.20.1 hands other values than the one in 1.21.1. */
public final class HostSites1122 {
    private HostSites1122() {
    }

    public static int protection(Iterable<ItemStack> stacks, DamageSource source, int value) {
        var site = CoremodSitesGame1122.PROTECTION;
        if (!site.listed() || !site.active()) return value;
        List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> armour = new ArrayList<>();
        for (var s : stacks) armour.add(Stacks1122.view(s));
        return site.modify(0, value, armour, legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(source)) instanceof Number n ? n.intValue() : value;
    }

    public static void userHurt(LivingEntity hurt, Entity attacker) {
        if (hurt == null || attacker == null || !CoremodSitesMore1122.USER_HURT.active()) return;
        Object a = EntityBridge1122.wrap(hurt), b = EntityBridge1122.wrap(attacker);
        if (a != null && b != null) CoremodSitesMore1122.USER_HURT.fire(a, b);
    }

    public static void targetDamaged(LivingEntity attacker, Entity target) {
        if (attacker == null || target == null || !CoremodSitesMore1122.TARGET_DAMAGED.active()) return;
        Object a = EntityBridge1122.wrap(attacker), b = EntityBridge1122.wrap(target);
        if (a != null && b != null) CoremodSitesMore1122.TARGET_DAMAGED.fire(a, b);
    }

    public static ItemStack enchantRandomly(ItemStack stack, LootContext context, List<Enchantment> options) {
        return CoremodSitesGame1122b.enchantRandomly(stack, context, options == null || options.isEmpty() ? java.util.Optional.empty()
                : java.util.Optional.of(HolderSet.direct(dev.modding.legacyconnector.host.Holders::enchantment, options)));
    }
}
