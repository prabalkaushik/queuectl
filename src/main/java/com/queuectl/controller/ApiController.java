package com.queuectl.controller;

import com.queuectl.model.Job;
import com.queuectl.service.JobService;
import com.queuectl.worker.WorkerManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final JobService jobService;
    private final WorkerManager workerManager;

    public ApiController(JobService jobService, WorkerManager workerManager) {
        this.jobService = jobService;
        this.workerManager = workerManager;
    }

    @PostMapping("/enqueue")
    public ResponseEntity<Job> enqueue(@RequestBody Map<String, Object> body) {
        Object cmd = body.get("command");
        if (cmd == null) return ResponseEntity.badRequest().build();
        Job j = jobService.enqueue(cmd.toString());
        return ResponseEntity.ok(j);
    }

    @GetMapping("/jobs")
    public List<Job> list(@RequestParam(value = "state", required = false) String state) {
        if (state == null) {
            return jobService.listByState("pending");
        }
        return jobService.listByState(state);
    }

    @GetMapping("/status")
    public ResponseEntity<Object> status() {
        return ResponseEntity.ok(Map.of(
                "workersRunning", workerManager.isRunning(),
                "workerCount", workerManager.getWorkerCount()
        ));
    }

    @PostMapping("/workers/start")
    public ResponseEntity<Object> startWorkers(@RequestParam(value = "count", defaultValue = "1") int count) {
        workerManager.startWorkers(count);
        return ResponseEntity.ok(Map.of("started", true, "count", count));
    }

    @PostMapping("/workers/stop")
    public ResponseEntity<Object> stopWorkers() {
        workerManager.stopWorkers();
        return ResponseEntity.ok(Map.of("stopped", true));
    }

    @GetMapping("/dlq")
    public List<Job> dlqList() {
        return jobService.listByState("dead");
    }

    @PostMapping("/dlq/retry/{id}")
    public ResponseEntity<Object> dlqRetry(@PathVariable String id) {
        var opt = jobService.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        Job j = opt.get();
        if (!"dead".equals(j.getState())) return ResponseEntity.badRequest().body(Map.of("error", "job not dead" ));
        j.setState("pending");
        j.setAttempts(0);
        j.setAvailableAt(System.currentTimeMillis());
        jobService.save(j);
        return ResponseEntity.ok(j);
    }

    @PostMapping("/config/max-retries")
    public ResponseEntity<Object> setMaxRetries(@RequestBody Map<String, Object> b) {
        Object v = b.get("maxRetries");
        if (v == null) return ResponseEntity.badRequest().build();
        int r;
        try { r = Integer.parseInt(v.toString()); } catch (Exception e) { return ResponseEntity.badRequest().build(); }
        jobService.setDefaultMaxRetries(r);
        return ResponseEntity.ok(Map.of("maxRetries", r));
    }
}
