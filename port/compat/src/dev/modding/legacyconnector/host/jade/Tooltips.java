package dev.modding.legacyconnector.host.jade;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.ITooltip;
import snownee.jade.api.ui.IElement;

/** What the tooltip of Jade for 1.20.1 does in another way. */
public final class Tooltips {
    private Tooltips() {
    }

    /** Puts other lines in the place of those with the tag. 1.20.1 cannot look at the old ones, and the new ones go to the end. */
    public static boolean replace(ITooltip tooltip, ResourceLocation tag, UnaryOperator<List<List<IElement>>> change) {
        tooltip.remove(tag);
        for (List<IElement> line : change.apply(List.of())) tooltip.add(line);
        return true;
    }

    public static String message(ITooltip tooltip, ResourceLocation tag) {
        return tooltip.get(tag).stream().map(IElement::getMessage).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.joining());
    }

    /** The style in the format text of the mod name ("§9§o%s"). */
    public static Style style(String format) {
        Style style = Style.EMPTY;
        for (int i = 0; format != null && i + 1 < format.length(); i++) {
            ChatFormatting f = format.charAt(i) == '\u00a7' ? ChatFormatting.getByCode(format.charAt(i + 1)) : null;
            if (f != null) style = style.applyFormat(f);
        }
        return style;
    }
}
