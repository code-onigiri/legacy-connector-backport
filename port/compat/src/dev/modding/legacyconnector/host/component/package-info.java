/**
 * The data components of Minecraft 1.21.1 on the item stacks of 1.20.1, which only have an NBT tag.
 *
 * <p>The tag is the only storage. A component with a counterpart in the tags of 1.20.1 is read from and written to it, the way Minecraft itself converts
 * old stacks ({@code Enchantments}, {@code display.Name}, {@code BlockEntityTag.Items} and so on), so the game and other mods see it. A component without one
 * is kept under its id and has no effect on the game. The custom data is every key no component owns; a key of it that collides with a component's, such as
 * a legacy {@code display}, goes to a compound of its own ({@link dev.modding.legacyconnector.host.component.StackTag#KEPT}).</p>
 *
 * <p>Only what the converted sources use is here. A component or method that is missing shows up as a compile error, never as a silent difference.</p>
 *
 * <p>Differences that remain: a component taken away from an item that has it by default comes back as the default, except for attribute modifiers;
 * a component set to an empty value where the item has no default reads as absent.</p>
 */
package dev.modding.legacyconnector.host.component;
