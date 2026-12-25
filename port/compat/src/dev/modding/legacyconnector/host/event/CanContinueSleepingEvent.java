package dev.modding.legacyconnector.host.event;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.SleepingLocationCheckEvent;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

/** One event for the two questions of Forge about somebody who sleeps: the time of the day and the bed. */
public class CanContinueSleepingEvent extends LivingEvent {
    @Nullable
    private final Player.BedSleepingProblem problem;
    private boolean mayContinue;

    public CanContinueSleepingEvent(LivingEntity entity, @Nullable Player.BedSleepingProblem problem) {
        super(entity);
        this.problem = problem;
        this.mayContinue = problem == null;
    }

    /** Null: nothing is wrong. */
    @Nullable
    public Player.BedSleepingProblem getProblem() {
        return problem;
    }

    public boolean mayContinueSleeping() {
        return mayContinue;
    }

    public void setContinueSleeping(boolean sleeping) {
        mayContinue = sleeping;
    }

    static void register(net.minecraftforge.eventbus.api.IEventBus bus) {
        bus.addListener(EventPriority.HIGHEST, (SleepingTimeCheckEvent e) -> {
            // asked before somebody falls asleep too, which 1.21.1 does with another event
            if (e.getEntity().isSleeping()) ask(e, e.getEntity(), e.getEntity().level().isDay() ? Player.BedSleepingProblem.NOT_POSSIBLE_NOW : null);
        });
        bus.addListener(EventPriority.HIGHEST, (SleepingLocationCheckEvent e) -> ask(e, e.getEntity(),
                e.getEntity().level().getBlockState(e.getSleepingLocation()).isBed(e.getEntity().level(), e.getSleepingLocation(), e.getEntity()) ? null : Player.BedSleepingProblem.NOT_POSSIBLE_HERE));
    }

    private static void ask(Event question, LivingEntity entity, @Nullable Player.BedSleepingProblem problem) {
        CanContinueSleepingEvent event = new CanContinueSleepingEvent(entity, problem);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.mayContinue != (problem == null)) question.setResult(event.mayContinue ? Event.Result.ALLOW : Event.Result.DENY);
    }
}
