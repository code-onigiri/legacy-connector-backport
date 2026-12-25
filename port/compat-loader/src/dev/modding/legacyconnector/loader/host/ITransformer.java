package dev.modding.legacyconnector.loader.host;

import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.util.Set;

/** The transformer of the ModLauncher of 1.21.1, whose targets have a type. */
public interface ITransformer<T> {
    T transform(T input, ITransformerVotingContext context);

    TransformerVoteResult castVote(ITransformerVotingContext context);

    Set<Target<T>> targets();

    TargetType<T> getTargetType();

    default String[] labels() {
        return new String[] {"default"};
    }

    record Target<T>(cpw.mods.modlauncher.api.ITransformer.Target target) {
        public static Target<org.objectweb.asm.tree.ClassNode> targetClass(String name) {
            return new Target<>(cpw.mods.modlauncher.api.ITransformer.Target.targetClass(name));
        }
    }
}
