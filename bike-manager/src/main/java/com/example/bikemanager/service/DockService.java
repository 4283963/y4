package com.example.bikemanager.service;

import com.example.bikemanager.entity.Dock;
import com.example.bikemanager.repository.DockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DockService {

    @Autowired
    private DockRepository dockRepository;

    public List<Dock> getAllDocks() {
        return dockRepository.findAll();
    }

    public Optional<Dock> getDockById(String dockId) {
        return dockRepository.findById(dockId);
    }

    public Dock saveOrUpdateDock(Dock dock) {
        Optional<Dock> existing = dockRepository.findById(dock.getDockId());
        if (existing.isPresent()) {
            Dock e = existing.get();
            e.setBattery(dock.getBattery());
            e.setLockOpen(dock.getLockOpen());
            e.setStuck(dock.getStuck());
            e.setLastReport(dock.getLastReport());
            return dockRepository.save(e);
        }
        return dockRepository.save(dock);
    }

    public void saveAll(List<Dock> docks) {
        for (Dock d : docks) {
            saveOrUpdateDock(d);
        }
    }
}
