package com.example.bikemanager.controller;

import com.example.bikemanager.dto.ReportRequest;
import com.example.bikemanager.entity.Dock;
import com.example.bikemanager.service.DockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docks")
@CrossOrigin(origins = "*")
public class DockController {

    private static final long STALE_THRESHOLD_SECONDS = 60;

    @Value("${hardware.simulator.url}")
    private String hardwareSimulatorUrl;

    @Autowired
    private DockService dockService;

    private final RestTemplate restTemplate = new RestTemplate();

    @GetMapping
    public ResponseEntity<?> getAllDocks() {
        Instant now = Instant.now();
        List<Dock> docks = dockService.getAllDocks();

        List<Map<String, Object>> dockViews = new ArrayList<>();
        for (Dock d : docks) {
            Map<String, Object> view = new HashMap<>();
            view.put("dockId", d.getDockId());
            view.put("battery", d.getBattery());
            view.put("lockOpen", d.getLockOpen());
            view.put("stuck", d.getStuck());
            view.put("lastReport", d.getLastReport().toEpochMilli());
            boolean stale = Duration.between(d.getLastReport(), now)
                    .getSeconds() > STALE_THRESHOLD_SECONDS;
            view.put("stale", stale);
            dockViews.add(view);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("serverTime", now.toEpochMilli());
        response.put("staleThreshold", STALE_THRESHOLD_SECONDS);
        response.put("docks", dockViews);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{dockId}")
    public ResponseEntity<?> getDockById(@PathVariable String dockId) {
        return dockService.getDockById(dockId)
                .map(d -> {
                    Instant now = Instant.now();
                    Map<String, Object> view = new HashMap<>();
                    view.put("dockId", d.getDockId());
                    view.put("battery", d.getBattery());
                    view.put("lockOpen", d.getLockOpen());
                    view.put("stuck", d.getStuck());
                    view.put("lastReport", d.getLastReport().toEpochMilli());
                    boolean stale = Duration.between(d.getLastReport(), now)
                            .getSeconds() > STALE_THRESHOLD_SECONDS;
                    view.put("stale", stale);
                    return ResponseEntity.ok((Object) view);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{dockId}/force-unlock")
    public ResponseEntity<?> forceUnlock(@PathVariable String dockId) {
        java.util.Optional<Dock> existing = dockService.getDockById(dockId);
        if (existing.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "车桩 " + dockId + " 不存在"));
        }

        Dock dock = existing.get();
        if (!Boolean.TRUE.equals(dock.getStuck())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "车桩 " + dockId + " 没有卡住，无需远程敲锁",
                    "stuck", false
            ));
        }

        try {
            Map<String, String> request = Map.of("dockId", dockId);
            ResponseEntity<Map> hwResp = restTemplate.postForEntity(
                    hardwareSimulatorUrl + "/force-unlock",
                    request,
                    Map.class
            );

            if (hwResp.getStatusCode().is2xxSuccessful() && hwResp.getBody() != null) {
                dock.setStuck(false);
                dock.setLockOpen(true);
                dock.setLastReport(Instant.now());
                dockService.saveOrUpdateDock(dock);

                Map<String, Object> result = new HashMap<>();
                result.put("status", "ok");
                result.put("dockId", dockId);
                result.put("stuck", false);
                result.put("lockOpen", true);
                result.put("hardwareMessage", hwResp.getBody().get("message"));
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.status(502).body(Map.of(
                        "error", "硬件端响应异常",
                        "statusCode", hwResp.getStatusCodeValue()
                ));
            }
        } catch (Exception e) {
            return ResponseEntity.status(503).body(Map.of(
                    "error", "无法连接到硬件端: " + e.getMessage()
            ));
        }
    }

    @PostMapping("/report")
    public ResponseEntity<?> reportStatus(@RequestBody ReportRequest request) {
        if (request.getDocks() == null || request.getDocks().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "docks list is empty"));
        }

        Instant reportTime = (request.getTimestamp() != null && request.getTimestamp() > 0)
                ? Instant.ofEpochMilli(request.getTimestamp())
                : Instant.now();

        long clockSkew = Math.abs(Instant.now().toEpochMilli() - reportTime.toEpochMilli());
        if (clockSkew > 300_000) {
            reportTime = Instant.now();
        }

        List<Dock> docks = new ArrayList<>();
        for (ReportRequest.DockData dd : request.getDocks()) {
            Dock dock = new Dock(
                    dd.getDockId(),
                    dd.getBattery(),
                    dd.getLockOpen(),
                    dd.getStuck(),
                    reportTime
            );
            docks.add(dock);
        }

        dockService.saveAll(docks);
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "count", docks.size(),
                "reportTime", reportTime.toEpochMilli()
        ));
    }

    @GetMapping("/abnormal")
    public ResponseEntity<?> getAbnormalDocks() {
        Instant now = Instant.now();
        List<Dock> all = dockService.getAllDocks();

        List<Map<String, Object>> abnormal = all.stream()
                .filter(d -> d.getBattery() < 20 || Boolean.TRUE.equals(d.getStuck()))
                .map(d -> {
                    Map<String, Object> view = new HashMap<>();
                    view.put("dockId", d.getDockId());
                    view.put("battery", d.getBattery());
                    view.put("stuck", d.getStuck());
                    view.put("lastReport", d.getLastReport().toEpochMilli());
                    boolean stale = Duration.between(d.getLastReport(), now)
                            .getSeconds() > STALE_THRESHOLD_SECONDS;
                    view.put("stale", stale);
                    return view;
                })
                .toList();

        return ResponseEntity.ok(Map.of(
                "serverTime", now.toEpochMilli(),
                "abnormal", abnormal
        ));
    }
}
