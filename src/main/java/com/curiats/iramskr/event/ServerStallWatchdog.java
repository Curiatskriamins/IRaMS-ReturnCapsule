package com.curiats.iramskr.event;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;

import com.curiats.iramskr.IramskrMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerStallWatchdog {
    private static final long STALL_NANOS = 10_000_000_000L;

    private static volatile long lastTickNanos = System.nanoTime();

    private static volatile boolean armed;

    private static volatile boolean reported;

    private static Thread thread;

    public static void setHeartbeat() {
        lastTickNanos = System.nanoTime();
        if (reported) {
            reported = false;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            setHeartbeat();
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        armed = true;
        reported = false;
        lastTickNanos = System.nanoTime();
        if (thread != null && thread.isAlive()) {
            return;
        }
        thread = new Thread(ServerStallWatchdog::loop, "iramskr-stall-watchdog");
        thread.setDaemon(true);
        thread.start();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        armed = false;
    }

    private static void loop() {
        while (true) {
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException interrupted) {
                return;
            }
            if (!armed || reported) {
                continue;
            }
            if (System.nanoTime() - lastTickNanos < STALL_NANOS) {
                continue;
            }
            if (stopped()) {
                continue;
            }
            reported = true;
            dump();
        }
    }

    private static boolean stopped() {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long id = ServerThreads.serverId();
        if (id < 0) {
            return true;
        }
        ThreadInfo info = bean.getThreadInfo(id, 8);
        if (info == null || info.getThreadState() != Thread.State.RUNNABLE) {
            return true;
        }
        for (StackTraceElement element : info.getStackTrace()) {
            String cls = element.getClassName();
            if (cls.startsWith("net.minecraft.server.MinecraftServer")
                    || cls.startsWith("net.minecraft.util.thread.BlockableEventLoop")) {
                return true;
            }
        }
        return false;
    }

    private static void dump() {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long serverId = ServerThreads.serverId();
        if (serverId < 0) {
            return;
        }
        ThreadInfo info = bean.getThreadInfo(new long[]{serverId}, true, true)[0];
        if (info == null) {
            return;
        }
        StringBuilder builder = new StringBuilder("server tick stalled > 10s, stack of the server thread:");
        builder.append('\n').append(info.getThreadName()).append(' ').append(info.getThreadState());
        for (StackTraceElement element : info.getStackTrace()) {
            builder.append("\n  at ").append(element);
        }
        if (info.getLockInfo() != null) {
            builder.append("\n  waiting on ").append(info.getLockInfo());
        }
        for (ThreadInfo other : bean.dumpAllThreads(false, false)) {
            if (other == null || other.getThreadId() == serverId || other.getThreadState() != Thread.State.RUNNABLE) {
                continue;
            }
            if (other.getThreadName().startsWith("iramskr-stall-watchdog")) {
                continue;
            }
            builder.append("\n-- other runnable: ").append(other.getThreadName());
            StackTraceElement[] trace = bean.getThreadInfo(other.getThreadId(), 12).getStackTrace();
            for (StackTraceElement element : trace) {
                builder.append("\n     at ").append(element);
            }
        }
        IramskrMod.LOGGER.error(builder.toString());
    }

    private static final class ServerThreads {
        private static long serverId() {
            for (Thread candidate : Thread.getAllStackTraces().keySet()) {
                if ("Server thread".equals(candidate.getName())) {
                    return candidate.getId();
                }
            }
            return -1L;
        }
    }

    private ServerStallWatchdog() {
    }
}
