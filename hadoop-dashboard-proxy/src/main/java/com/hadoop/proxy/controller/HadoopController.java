package com.hadoop.proxy.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.hadoop.proxy.service.HadoopService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HadoopController {

    private final HadoopService hadoopService;

    public HadoopController(HadoopService hadoopService) {
        this.hadoopService = hadoopService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> status() {
        Map<String, String> response = new HashMap<>();
        response.put("proxy", "running");
        response.put("message", "Hadoop Dashboard Proxy is active");
        response.put("java_version", System.getProperty("java.version"));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/cluster/health")
    public ResponseEntity<JsonNode> clusterHealth() {
        return ResponseEntity.ok(hadoopService.getClusterHealth());
    }

    @GetMapping("/hdfs/info")
    public ResponseEntity<JsonNode> hdfsInfo() {
        return ResponseEntity.ok(hadoopService.getHdfsInfo());
    }

    @GetMapping("/hdfs/datanodes")
    public ResponseEntity<JsonNode> datanodes() {
        return ResponseEntity.ok(hadoopService.getDataNodes());
    }

    @GetMapping("/hdfs/ls")
    public ResponseEntity<JsonNode> listDir(@RequestParam(defaultValue = "/") String path) {
        return ResponseEntity.ok(hadoopService.listHdfsDirectory(path));
    }

    @GetMapping("/yarn/apps")
    public ResponseEntity<JsonNode> yarnApps(
            @RequestParam(required = false, defaultValue = "") String state) {
        return ResponseEntity.ok(hadoopService.getYarnApps(state));
    }

    @GetMapping("/yarn/queues")
    public ResponseEntity<JsonNode> yarnQueues() {
        return ResponseEntity.ok(hadoopService.getYarnQueues());
    }
}
