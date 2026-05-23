package hu.malaclord.shire.client.integration;

import com.google.common.util.concurrent.AtomicDouble;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public class UpdateScheduler {

    private final Runnable task;
    private final Supplier<Double> intervalSupplier;
    private ScheduledFuture<?> future;

    private final AtomicDouble interval = new AtomicDouble();

    public UpdateScheduler(Runnable task, Supplier<Double> intervalSupplier) {
        this.task = task;
        this.intervalSupplier = intervalSupplier;
        start();
    }

    public void pause()  {
        if (future != null) future.cancel(false);
    }

    public void resume() {
        start();
    }

    private static final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(1);

    private double getInterval() {
        return Math.max(0.1, intervalSupplier.get());
    }

    private void start() {
        interval.set(getInterval());
        future = scheduler.scheduleAtFixedRate(() -> {
            if (interval.get() != getInterval()) {
                pause();
                resume();
            }
            task.run();
        }, 0, (long) (getInterval()*1000), TimeUnit.MILLISECONDS);
    }
}
