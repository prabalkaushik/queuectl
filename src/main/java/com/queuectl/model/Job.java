package com.queuectl.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class Job {
    @Id
    private String id;
    private String command;
    private String state;
    private int attempts;
    private int maxRetries;
    private long availableAt;
    private Instant createdAt;

    public Job() {}

    public Job(String command, int maxRetries) {
        this.id = UUID.randomUUID().toString();
        this.command = command;
        this.state = "pending";
        this.attempts = 0;
        this.maxRetries = maxRetries;
        this.availableAt = System.currentTimeMillis();
        this.createdAt = Instant.now();
    }

    // getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCommand() { return command; }
    public void setCommand(String command) { this.command = command; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public long getAvailableAt() { return availableAt; }
    public void setAvailableAt(long availableAt) { this.availableAt = availableAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
