package com.example.bikemanager.dto;

import java.util.List;

public class ReportRequest {

    private Long timestamp;
    private List<DockData> docks;

    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }

    public List<DockData> getDocks() { return docks; }
    public void setDocks(List<DockData> docks) { this.docks = docks; }

    public static class DockData {
        private String dockId;
        private Double battery;
        private Boolean lockOpen;
        private Boolean stuck;

        public String getDockId() { return dockId; }
        public void setDockId(String dockId) { this.dockId = dockId; }

        public Double getBattery() { return battery; }
        public void setBattery(Double battery) { this.battery = battery; }

        public Boolean getLockOpen() { return lockOpen; }
        public void setLockOpen(Boolean lockOpen) { this.lockOpen = lockOpen; }

        public Boolean getStuck() { return stuck; }
        public void setStuck(Boolean stuck) { this.stuck = stuck; }
    }
}
