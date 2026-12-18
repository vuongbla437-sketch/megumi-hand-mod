package com.megumihand;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Tiny server-side task scheduler (server thread only). Lets moves do things "a few ticks later"
 * without needing custom entities or block entities.
 */
public final class Scheduler {
    private static final class Task {
        int ticksLeft;
        final Runnable action;

        Task(int ticksLeft, Runnable action) {
            this.ticksLeft = ticksLeft;
            this.action = action;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private Scheduler() {
    }

    /** Runs {@code action} after {@code delayTicks} server ticks (minimum 1). */
    public static void schedule(int delayTicks, Runnable action) {
        PENDING.add(new Task(Math.max(1, delayTicks), action));
    }

    /** Runs {@code action(i)} {@code times} times, once every {@code intervalTicks}, starting next tick. */
    public static void repeat(int intervalTicks, int times, IntConsumer action) {
        for (int i = 0; i < times; i++) {
            final int index = i;
            schedule(1 + i * intervalTicks, () -> action.accept(index));
        }
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        if (TASKS.isEmpty()) {
            return;
        }
        List<Runnable> due = new ArrayList<>();
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            task.ticksLeft--;
            if (task.ticksLeft <= 0) {
                due.add(task.action);
                it.remove();
            }
        }
        for (Runnable action : due) {
            try {
                action.run();
            } catch (Exception e) {
                MegumiHandMod.LOGGER.error("Scheduled Megumi's Hand task failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
        PENDING.clear();
    }
}
