package dev.modding.legacyconnector.mixin;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The table as its JSON gives it, before the loot table event ({@link LootPoolProvenance1122}). */
@Mixin(value = ForgeHooks.class, remap = false)
public abstract class LootPoolProvenanceCaptureMixin {
    @WrapOperation(method = "loadLootTable", at = @At(value = "INVOKE", target = "Lcom/google/gson/Gson;fromJson(Lcom/google/gson/JsonElement;Ljava/lang/Class;)Ljava/lang/Object;"))
    private static Object legacyconnector$captureLootSource(com.google.gson.Gson gson, JsonElement json, Class<?> type, Operation<Object> original) {
        Object read = original.call(gson, json, type);
        if (read instanceof net.minecraft.world.level.storage.loot.LootTable table) dev.modding.legacyconnector.v1_12_2.bridge.LootPoolProvenance1122.capture(table);
        return read;
    }
}
