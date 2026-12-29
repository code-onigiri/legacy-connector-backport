package dev.modding.legacyconnector.host.network;

import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.network.NetworkHooks;

/** Menus whose opening sends the client more than the window's number. */
public final class Menus {
    @FunctionalInterface
    public interface Factory<T extends AbstractContainerMenu> {
        T create(int window, Inventory inventory, RegistryFriendlyByteBuf data);
    }

    /** NeoForge's {@code IMenuProviderExtension}: opened with {@code Player.openMenu}, and still sends more (ServerPlayerMenuDataMixin). */
    public interface WithData extends MenuProvider {
        void writeClientSideData(RegistryFriendlyByteBuf data);
    }

    private Menus() {
    }

    public static <T extends AbstractContainerMenu> MenuType<T> create(Factory<T> factory) {
        return IForgeMenuType.create((window, inventory, data) -> factory.create(window, inventory, RegistryFriendlyByteBuf.of(data)));
    }

    /** The number of the window, empty when no menu opened. */
    public static OptionalInt open(Player player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> data) {
        if (!(player instanceof ServerPlayer server)) return OptionalInt.empty();
        AbstractContainerMenu before = server.containerMenu;
        NetworkHooks.openScreen(server, provider, out -> data.accept(RegistryFriendlyByteBuf.of(out)));
        return server.containerMenu == before ? OptionalInt.empty() : OptionalInt.of(server.containerMenu.containerId);
    }

    public static OptionalInt open(Player player, MenuProvider provider, BlockPos pos) {
        return open(player, provider, out -> out.writeBlockPos(pos));
    }
}
