package dev.modding.legacyconnector.host.event;

import dev.modding.legacyconnector.host.component.DataComponentPatch;
import dev.modding.legacyconnector.host.component.ItemDefaults;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Changes what the items give their stacks, once after the registries are full. */
public final class ModifyDefaultComponentsEvent extends Event implements IModBusEvent {
    public void modify(ItemLike item, Consumer<DataComponentPatch.Builder> change) {
        DataComponentPatch.Builder patch = DataComponentPatch.builder();
        change.accept(patch);
        ItemDefaults.modify(item.asItem(), patch.build());
    }

    public void modifyMatching(Predicate<? super Item> which, Consumer<DataComponentPatch.Builder> change) {
        getAllItems().filter(which).forEach(item -> modify(item, change));
    }

    public Stream<Item> getAllItems() {
        return BuiltInRegistries.ITEM.stream();
    }
}
