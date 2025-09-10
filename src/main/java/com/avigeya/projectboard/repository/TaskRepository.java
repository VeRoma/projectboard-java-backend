package com.avigeya.projectboard.repository;

import com.avigeya.projectboard.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {
}