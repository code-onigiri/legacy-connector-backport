package dev.modding.legacyconnector.host.event;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** The two events of 1.20.1 for a picked up item have no type in common. */
public final class Pickups {
    private Pickups() {
    }

    public static ItemEntity item(EntityItemPickupEvent event) {
        return event.getItem();
    }

    /** The answer of NeoForge's event: a cancelled one of Forge is a no, {@code ALLOW} a yes. */
    public static void allow(EntityItemPickupEvent event, dev.modding.legacyconnector.host.TriState answer) {
        event.setResult(answer.isTrue() ? net.minecraftforge.eventbus.api.Event.Result.ALLOW : net.minecraftforge.eventbus.api.Event.Result.DEFAULT);
        event.setCanceled(answer.isFalse());
    }

    public static dev.modding.legacyconnector.host.TriState answer(EntityItemPickupEvent event) {
        return event.isCanceled() ? dev.modding.legacyconnector.host.TriState.FALSE : dev.modding.legacyconnector.host.TriState.of(event.getResult());
    }

    /** {@code EventHooks.fireItemPickupPre}. */
    public static EntityItemPickupEvent pre(ItemEntity item, net.minecraft.world.entity.player.Player player) {
        var event = new EntityItemPickupEvent(player, item);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    public static ItemEntity item(PlayerEvent.ItemPickupEvent event) {
        return event.getOriginalEntity();
    }
}
