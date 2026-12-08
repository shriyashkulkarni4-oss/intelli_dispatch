package com.intellidispatch.repository;

import com.intellidispatch.model.ProcessingLogEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessingLogRepository extends JpaRepository<ProcessingLogEntry, Long> {

    List<ProcessingLogEntry> findTop200ByOrderByLoggedAtDesc();
}
