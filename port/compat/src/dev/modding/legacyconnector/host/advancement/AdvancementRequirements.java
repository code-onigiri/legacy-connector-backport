package dev.modding.legacyconnector.host.advancement;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.advancements.Advancement;

/** 1.20.1 has these as an array of arrays: of each inner one, one criterion has to be done. */
public record AdvancementRequirements(List<List<String>> requirements) {
    public static final AdvancementRequirements EMPTY = new AdvancementRequirements(List.of());

    public static AdvancementRequirements of(Advancement a) {
        return of(a.getRequirements());
    }

    public static AdvancementRequirements of(String[][] rows) {
        return new AdvancementRequirements(Arrays.stream(rows).map(List::of).toList());
    }

    public static AdvancementRequirements allOf(Collection<String> names) {
        return new AdvancementRequirements(names.stream().map(List::of).toList());
    }

    public static AdvancementRequirements anyOf(Collection<String> names) {
        return new AdvancementRequirements(List.of(List.copyOf(names)));
    }

    public String[][] toArray() {
        return requirements.stream().map(r -> r.toArray(String[]::new)).toArray(String[][]::new);
    }

    public int size() {
        return requirements.size();
    }

    public boolean isEmpty() {
        return requirements.isEmpty();
    }

    public boolean test(Predicate<String> done) {
        return !requirements.isEmpty() && requirements.stream().allMatch(r -> r.stream().anyMatch(done));
    }

    public int count(Predicate<String> done) {
        return (int) requirements.stream().filter(r -> r.stream().anyMatch(done)).count();
    }

    public Set<String> names() {
        Set<String> names = new LinkedHashSet<>();
        requirements.forEach(names::addAll);
        return names;
    }
}
