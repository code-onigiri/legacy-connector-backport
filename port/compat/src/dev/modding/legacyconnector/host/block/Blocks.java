package dev.modding.legacyconnector.host.block;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import dev.modding.legacyconnector.host.TriState;

/** What the block methods of 1.21.1 take and give, from and for those of 1.20.1. */
public final class Blocks {
    private Blocks() {
    }

    /** {@code playerWillDestroy} answers the state from 1.20.3 on. */
    public static BlockState destroyed(BlockState state, Runnable call) {
        call.run();
        return state;
    }

    /** The colour of a beacon beam: RGB from 0 to 1 in 1.20.1, ARGB in 1.21.1. */
    public static float[] beaconColor(Integer argb) {
        return argb == null ? null : new float[] {(argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F};
    }

    public static Integer beaconColor(float[] rgb) {
        return rgb == null ? null : 0xFF000000 | Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
    }

    /** The state that a plant wants to put on {@code soil}. */
    public static BlockState plant(IPlantable plant, BlockGetter level, BlockPos soil, Direction side) {
        return plant.getPlant(level, soil.relative(side));
    }

    public static IPlantable plantable(BlockState plant) {
        return plant.getBlock() instanceof IPlantable p ? p : (level, pos) -> plant;
    }

    /** The answer of a soil; the default is what the game says. */
    public static boolean sustains(TriState answer, BooleanSupplier vanilla) {
        return answer == TriState.TRUE || answer == TriState.DEFAULT && vanilla.getAsBoolean();
    }

    public static LevelAccessor accessor(LevelReader level) {
        return level instanceof LevelAccessor a ? a : null;
    }

    /** 1.20.1 asks for the experience with the levels of two enchantments, not with the tool. */
    public static ItemStack tool(int fortune, int silkTouch) {
        if (fortune <= 0 && silkTouch <= 0) return ItemStack.EMPTY;
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (fortune > 0) tool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
        if (silkTouch > 0) tool.enchant(Enchantments.SILK_TOUCH, silkTouch);
        return tool;
    }

    public static int fortune(ItemStack tool) {
        return tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
    }

    public static int silkTouch(ItemStack tool) {
        return tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool);
    }

    /** What was handed out of the block entity's capabilities is void, and the next one who asks gets them anew. */
    public static void invalidateCapabilities(net.minecraft.world.level.Level level, BlockPos pos) {
        var be = level.getBlockEntity(pos);
        if (be == null) return;
        be.invalidateCaps();
        be.reviveCaps();
    }

    public static net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket dataPacket(net.minecraft.world.level.block.entity.BlockEntity be,
            java.util.function.BiFunction<net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.core.RegistryAccess, net.minecraft.nbt.CompoundTag> tag) {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(be, b -> tag.apply(b, dev.modding.legacyconnector.host.Registries.current()));
    }

    /** NeoForge's harvest check asks the block itself whether the tool is right; Forge's is told. */
    public static boolean canHarvest(net.minecraft.world.entity.player.Player player, BlockState state) {
        return net.minecraftforge.event.ForgeEventFactory.doPlayerHarvestCheck(player, state, !state.requiresCorrectToolForDrops() || player.hasCorrectToolForDrops(state));
    }

    public static LivingEntity living(net.minecraft.world.entity.Entity e) {
        return e instanceof LivingEntity l ? l : null;
    }

    public static void checkSpawn(net.minecraft.world.level.Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SkullBlockEntity skull) net.minecraft.world.level.block.WitherSkullBlock.checkSpawn(level, pos, skull);
    }

    /** The comparator's answer to the disc in a jukebox. */
    public static int comparator(net.minecraft.world.level.block.entity.JukeboxBlockEntity jukebox) {
        return jukebox.getFirstItem().getItem() instanceof net.minecraft.world.item.RecordItem disc ? disc.getAnalogOutput() : 0;
    }

    /** Where a player gets up; 1.21.1 also gives the direction to look. */
    public record RespawnPosAngle(net.minecraft.world.phys.Vec3 position, float yaw) {
    }

    public static java.util.Optional<RespawnPosAngle> respawn(BlockState state, net.minecraft.world.entity.EntityType<?> type, LevelReader level, BlockPos pos, float angle) {
        return state.getRespawnPosition(type, level, pos, angle, null).map(at -> new RespawnPosAngle(at, angle));
    }

    /** {@code RespawnPosAngle.of}: who gets up at {@code at} looks at the bed or anchor. */
    public static RespawnPosAngle respawnAt(net.minecraft.world.phys.Vec3 at, BlockPos towards) {
        var to = net.minecraft.world.phys.Vec3.atBottomCenterOf(towards).subtract(at).normalize();
        return new RespawnPosAngle(at, (float) net.minecraft.util.Mth.wrapDegrees(net.minecraft.util.Mth.atan2(to.z, to.x) * 180 / Math.PI - 90));
    }

    /** What a block of 1.20.1 answers, with the view of 1.21.1. */
    public static java.util.Optional<RespawnPosAngle> respawn(java.util.Optional<net.minecraft.world.phys.Vec3> at, float angle) {
        return at.map(p -> new RespawnPosAngle(p, angle));
    }
}
