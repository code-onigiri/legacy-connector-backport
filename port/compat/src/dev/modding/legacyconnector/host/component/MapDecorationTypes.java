package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Lifecycle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapDecoration;

/** The icons of maps: an enum in 1.20.1, a registry in 1.21.1. Those of trial chambers and villages came later and are missing. */
public final class MapDecorationTypes {
    static final Registry<MapDecorationType> REGISTRY = new MappedRegistry<>(ResourceKey.createRegistryKey(new ResourceLocation("map_decoration_type")), Lifecycle.stable());
    private static final Map<MapDecoration.Type, Holder<MapDecorationType>> OF = new EnumMap<>(MapDecoration.Type.class);
    private static final Map<Holder<MapDecorationType>, MapDecoration.Type> TYPES = new HashMap<>();

    public static final Holder<MapDecorationType> PLAYER = add("player", MapDecoration.Type.PLAYER);
    public static final Holder<MapDecorationType> FRAME = add("frame", MapDecoration.Type.FRAME);
    public static final Holder<MapDecorationType> RED_MARKER = add("red_marker", MapDecoration.Type.RED_MARKER);
    public static final Holder<MapDecorationType> BLUE_MARKER = add("blue_marker", MapDecoration.Type.BLUE_MARKER);
    public static final Holder<MapDecorationType> TARGET_X = add("target_x", MapDecoration.Type.TARGET_X);
    public static final Holder<MapDecorationType> TARGET_POINT = add("target_point", MapDecoration.Type.TARGET_POINT);
    public static final Holder<MapDecorationType> PLAYER_OFF_MAP = add("player_off_map", MapDecoration.Type.PLAYER_OFF_MAP);
    public static final Holder<MapDecorationType> PLAYER_OFF_LIMITS = add("player_off_limits", MapDecoration.Type.PLAYER_OFF_LIMITS);
    public static final Holder<MapDecorationType> WOODLAND_MANSION = add("mansion", MapDecoration.Type.MANSION);
    public static final Holder<MapDecorationType> OCEAN_MONUMENT = add("monument", MapDecoration.Type.MONUMENT);
    public static final Holder<MapDecorationType> WHITE_BANNER = add("banner_white", MapDecoration.Type.BANNER_WHITE);
    public static final Holder<MapDecorationType> ORANGE_BANNER = add("banner_orange", MapDecoration.Type.BANNER_ORANGE);
    public static final Holder<MapDecorationType> MAGENTA_BANNER = add("banner_magenta", MapDecoration.Type.BANNER_MAGENTA);
    public static final Holder<MapDecorationType> LIGHT_BLUE_BANNER = add("banner_light_blue", MapDecoration.Type.BANNER_LIGHT_BLUE);
    public static final Holder<MapDecorationType> YELLOW_BANNER = add("banner_yellow", MapDecoration.Type.BANNER_YELLOW);
    public static final Holder<MapDecorationType> LIME_BANNER = add("banner_lime", MapDecoration.Type.BANNER_LIME);
    public static final Holder<MapDecorationType> PINK_BANNER = add("banner_pink", MapDecoration.Type.BANNER_PINK);
    public static final Holder<MapDecorationType> GRAY_BANNER = add("banner_gray", MapDecoration.Type.BANNER_GRAY);
    public static final Holder<MapDecorationType> LIGHT_GRAY_BANNER = add("banner_light_gray", MapDecoration.Type.BANNER_LIGHT_GRAY);
    public static final Holder<MapDecorationType> CYAN_BANNER = add("banner_cyan", MapDecoration.Type.BANNER_CYAN);
    public static final Holder<MapDecorationType> PURPLE_BANNER = add("banner_purple", MapDecoration.Type.BANNER_PURPLE);
    public static final Holder<MapDecorationType> BLUE_BANNER = add("banner_blue", MapDecoration.Type.BANNER_BLUE);
    public static final Holder<MapDecorationType> BROWN_BANNER = add("banner_brown", MapDecoration.Type.BANNER_BROWN);
    public static final Holder<MapDecorationType> GREEN_BANNER = add("banner_green", MapDecoration.Type.BANNER_GREEN);
    public static final Holder<MapDecorationType> RED_BANNER = add("banner_red", MapDecoration.Type.BANNER_RED);
    public static final Holder<MapDecorationType> BLACK_BANNER = add("banner_black", MapDecoration.Type.BANNER_BLACK);
    public static final Holder<MapDecorationType> RED_X = add("red_x", MapDecoration.Type.RED_X);

    private MapDecorationTypes() {
    }

    private static Holder<MapDecorationType> add(String name, MapDecoration.Type type) {
        ResourceLocation id = new ResourceLocation(name);
        Holder<MapDecorationType> holder = Registry.registerForHolder(REGISTRY, id, new MapDecorationType(id, type.isRenderedOnFrame(),
                type.hasMapColor() ? type.getMapColor() : MapDecorationType.NO_MAP_COLOR, type == MapDecoration.Type.MANSION || type == MapDecoration.Type.MONUMENT, type.shouldTrackCount()));
        OF.put(type, holder);
        TYPES.put(holder, type);
        return holder;
    }

    public static Holder<MapDecorationType> of(MapDecoration.Type type) {
        return OF.get(type);
    }

    public static MapDecoration icon(Holder<MapDecorationType> type, byte x, byte y, byte rotation, Optional<Component> name) {
        return new MapDecoration(type(type), x, y, rotation, name.orElse(null));
    }

    public static MapDecoration.Type type(Holder<MapDecorationType> holder) {
        return TYPES.get(holder);
    }
}
