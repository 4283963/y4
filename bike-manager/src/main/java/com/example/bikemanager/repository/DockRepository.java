package com.example.bikemanager.repository;

import com.example.bikemanager.entity.Dock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DockRepository extends JpaRepository<Dock, String> {
}
