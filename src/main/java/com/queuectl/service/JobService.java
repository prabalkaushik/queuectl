package com.queuectl.service;

import com.queuectl.model.Job;
import com.queuectl.repository.JobRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class JobService {
    private final JobRepository repo;
    private int defaultMaxRetries = 3;

    public JobService(JobRepository repo) {
        this.repo = repo;
    }

    public Job enqueue(String command) {
        Job j = new Job(command, defaultMaxRetries);
        return repo.save(j);
    }

    public List<Job> listByState(String state) {
        return repo.findByState(state);
    }

    public List<Job> pendingAvailable() {
        return repo.findAvailablePending(System.currentTimeMillis());
    }

    public Optional<Job> findById(String id) {
        return repo.findById(id);
    }

    public Job save(Job j) {
        return repo.save(j);
    }

    public void setDefaultMaxRetries(int r) {
        this.defaultMaxRetries = r;
    }

    public int getDefaultMaxRetries() {
        return defaultMaxRetries;
    }
}
