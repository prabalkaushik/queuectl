package com.queuectl.worker;

import com.queuectl.model.Job;
import com.queuectl.service.JobService;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class WorkerManager {
    private final JobService jobService;
    private ExecutorService executor;
    private int workerCount = 0;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public WorkerManager(JobService jobService) {
        this.jobService = jobService;
        this.executor = Executors.newCachedThreadPool();
    }

    public synchronized void startWorkers(int count) {
        if (running.get()) {
            stopWorkers();
        }
        workerCount = count;
        executor = Executors.newFixedThreadPool(count);
        running.set(true);
        for (int i = 0; i < count; i++) {
            executor.submit(this::workerLoop);
        }
    }

    public synchronized void stopWorkers() {
        running.set(false);
        if (executor != null) {
            executor.shutdownNow();
            try { executor.awaitTermination(2, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        }
        executor = Executors.newCachedThreadPool();
        workerCount = 0;
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getWorkerCount() {
        return workerCount;
    }

    private void workerLoop() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                List<Job> list = jobService.pendingAvailable();
                Job job = null;
                if (!list.isEmpty()) {
                    job = list.get(0);
                }
                if (job == null) {
                    Thread.sleep(200);
                    continue;
                }
                Job fresh = jobService.findById(job.getId()).orElse(null);
                if (fresh == null) continue;
                synchronized (fresh) {
                    if (!"pending".equals(fresh.getState())) continue;
                    fresh.setState("processing");
                    jobService.save(fresh);
                }
                processJob(fresh);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void processJob(Job job) {
        try {
            job.setAttempts(job.getAttempts() + 1);
            jobService.save(job);
            String cmd = job.getCommand().trim();
            if (cmd.startsWith("sleep")) {
                String[] parts = cmd.split("\\s+");
                int sec = 1;
                if (parts.length >= 2) {
                    try { sec = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {}
                }
                Thread.sleep(sec * 1000L);
                job.setState("completed");
            } else if (cmd.startsWith("echo")) {
                job.setState("completed");
            } else {
                throw new RuntimeException("Unknown command: " + cmd);
            }
            jobService.save(job);
        } catch (Exception e) {
            int attempts = job.getAttempts();
            int max = job.getMaxRetries();
            if (attempts <= max) {
                long delay = 1000L * attempts;
                job.setState("pending");
                job.setAvailableAt(System.currentTimeMillis() + delay);
                jobService.save(job);
            } else {
                job.setState("dead");
                jobService.save(job);
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        stopWorkers();
    }
}
