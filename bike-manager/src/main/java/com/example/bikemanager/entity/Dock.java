package com.example.bikemanager.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "docks")
public class Dock {

    @Id
    @Column(name = "dock_id", length = 20)
    private String dockId;

    @Column(nullable = false)
    private Double battery;

    @Column(name = "lock_open", nullable = false)
    private Boolean lockOpen;

    @Column(nullable = false)
    private Boolean stuck;

    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    @Column(name = "last_report", nullable = false)
    private Instant lastReport;

    public Dock() {}

    public Dock(String dockId, Double battery, Boolean lockOpen, Boolean stuck, Instant lastReport) {
        this.dockId = dockId;
        this.battery = battery;
        this.lockOpen = lockOpen;
        this.stuck = stuck;
        this.lastReport = lastReport;
    }

    public String getDockId() { return dockId; }
    public void setDockId(String dockId) { this.dockId = dockId; }

    public Double getBattery() { return battery; }
    public void setBattery(Double battery) { this.battery = battery; }

    public Boolean getLockOpen() { return lockOpen; }
    public void setLockOpen(Boolean lockOpen) { this.lockOpen = lockOpen; }

    public Boolean getStuck() { return stuck; }
    public void setStuck(Boolean stuck) { this.stuck = stuck; }

    public Instant getLastReport() { return lastReport; }
    public void setLastReport(Instant lastReport) { this.lastReport = lastReport; }
}
