package com.queuectl.repository;

import com.queuectl.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, String> {
    List<Job> findByState(String state);

    @Query("select j from Job j where j.state = 'pending' and j.availableAt <= :now order by j.createdAt")
    List<Job> findAvailablePending(@Param("now") long now);
}
