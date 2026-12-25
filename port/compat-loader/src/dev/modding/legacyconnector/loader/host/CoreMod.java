package dev.modding.legacyconnector.loader.host;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** A Java coremod of 1.21.1 as a transformation service: ModLauncher asks for the transformers once the locators have found the mods. */
public abstract class CoreMod implements ITransformationService {
    public abstract Iterable<? extends ITransformer<?>> getTransformers();

    @Override
    public String name() {
        return "legacyconnector_" + getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
    }

    /** Before Forge looks at the mods folder. */
    @Override
    public void initialize(IEnvironment environment) {
        dev.modding.legacyconnector.loader.EarlySort.run();
    }

    @Override
    public void onLoad(IEnvironment environment, Set<String> otherServices) {
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List<cpw.mods.modlauncher.api.ITransformer> transformers() {
        List<cpw.mods.modlauncher.api.ITransformer> out = new ArrayList<>();
        for (ITransformer<?> t : getTransformers()) out.add(new Adapter<>(t));
        return out;
    }

    private record Adapter<T>(ITransformer<T> to) implements cpw.mods.modlauncher.api.ITransformer<T> {
        @Override
        public T transform(T input, ITransformerVotingContext context) {
            return to.transform(input, context);
        }

        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            return to.castVote(context);
        }

        @Override
        public Set<Target> targets() {
            return to.targets().stream().map(ITransformer.Target::target).collect(Collectors.toSet());
        }

        @Override
        public String[] labels() {
            return to.labels();
        }
    }
}
