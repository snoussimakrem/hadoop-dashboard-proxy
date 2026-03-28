package com.hadoop.proxy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Duration;

@Service
public class HadoopService {

    @Value("${hadoop.namenode.url}")
    private String namenodeUrl;

    @Value("${hadoop.resourcemanager.url}")
    private String resourceManagerUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public HadoopService(ObjectMapper objectMapper) {
        this.webClient = WebClient.builder()
                .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
        this.objectMapper = objectMapper;
    }

    public JsonNode getClusterHealth() {
        ObjectNode result = objectMapper.createObjectNode();

        try {
            String nnData = fetch(namenodeUrl + "/jmx?qry=Hadoop:service=NameNode,name=FSNamesystemState");
            JsonNode nnBean = objectMapper.readTree(nnData).path("beans").get(0);

            result.put("namenode_reachable", true);
            result.put("namenode_state", nnBean.path("FSState").asText("Operational"));

            long capacityUsed = nnBean.path("CapacityUsed").asLong(0);
            long capacityTotal = nnBean.path("CapacityTotal").asLong(1);
            result.put("hdfs_used_percent", capacityTotal > 0 ? (capacityUsed * 100.0 / capacityTotal) : 0);
            result.put("live_nodes", nnBean.path("NumLiveDataNodes").asInt(0));
            result.put("total_nodes", nnBean.path("NumLiveDataNodes").asInt(0) + nnBean.path("NumDeadDataNodes").asInt(0));
            result.put("under_replicated", nnBean.path("UnderReplicatedBlocks").asLong(0));
        } catch (Exception e) {
            result.put("namenode_reachable", false);
            result.put("namenode_error", e.getMessage());
        }

        try {
            String rmData = fetch(resourceManagerUrl + "/ws/v1/cluster/metrics");
            JsonNode metrics = objectMapper.readTree(rmData).path("clusterMetrics");

            result.put("resourcemanager_reachable", true);
            result.put("apps_running", metrics.path("appsRunning").asInt(0));
            result.put("apps_pending", metrics.path("appsPending").asInt(0));
            result.put("apps_completed", metrics.path("appsCompleted").asInt(0));
            result.put("total_memory_mb", metrics.path("totalMB").asLong(0));
            result.put("allocated_memory_mb", metrics.path("allocatedMB").asLong(0));
            result.put("yarn_used_percent", metrics.path("totalMB").asLong(0) > 0 ?
                (metrics.path("allocatedMB").asLong(0) * 100.0 / metrics.path("totalMB").asLong(0)) : 0);
            result.put("total_vcores", metrics.path("totalVirtualCores").asInt(0));
            result.put("allocated_vcores", metrics.path("allocatedVirtualCores").asInt(0));
        } catch (Exception e) {
            result.put("resourcemanager_reachable", false);
            result.put("resourcemanager_error", e.getMessage());
        }

        result.put("status", "ok");
        return result;
    }

    public JsonNode getHdfsInfo() {
        ObjectNode result = objectMapper.createObjectNode();
        try {
            String nnData = fetch(namenodeUrl + "/jmx?qry=Hadoop:service=NameNode,name=FSNamesystemState");
            JsonNode nnBean = objectMapper.readTree(nnData).path("beans").get(0);

            long capacityUsed = nnBean.path("CapacityUsed").asLong(0);
            long capacityTotal = nnBean.path("CapacityTotal").asLong(1);
            long capacityRemaining = capacityTotal - capacityUsed;

            result.put("capacityUsedBytes", capacityUsed);
            result.put("capacityTotalBytes", capacityTotal);
            result.put("capacityRemainingBytes", capacityRemaining);
            result.put("capacityUsedPercent", capacityTotal > 0 ? (capacityUsed * 100.0 / capacityTotal) : 0);
            result.put("totalBlocks", nnBean.path("BlocksTotal").asLong(0));
            result.put("underReplicatedBlocks", nnBean.path("UnderReplicatedBlocks").asLong(0));
            result.put("corruptBlocks", nnBean.path("CorruptBlocks").asLong(0));
            result.put("missingBlocks", nnBean.path("MissingBlocks").asLong(0));
            result.put("filesTotal", nnBean.path("FilesTotal").asLong(0));
            result.put("liveNodes", nnBean.path("NumLiveDataNodes").asInt(0));
            result.put("deadNodes", nnBean.path("NumDeadDataNodes").asInt(0));
            result.put("status", "ok");
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
        }
        return result;
    }

    public JsonNode getDataNodes() {
        ArrayNode result = objectMapper.createArrayNode();
        try {
            String nnInfo = fetch(namenodeUrl + "/jmx?qry=Hadoop:service=NameNode,name=NameNodeInfo");
            JsonNode bean = objectMapper.readTree(nnInfo).path("beans").get(0);

            String liveNodesStr = bean.path("LiveNodes").asText("{}");
            JsonNode liveNodes = objectMapper.readTree(liveNodesStr);

            liveNodes.fields().forEachRemaining(entry -> {
                String nodeName = entry.getKey();
                JsonNode n = entry.getValue();

                ObjectNode node = objectMapper.createObjectNode();
                node.put("host", nodeName);
                node.put("status", "LIVE");
                node.put("capacity", n.path("capacity").asLong(0));
                node.put("used", n.path("usedSpace").asLong(0));
                node.put("remaining", n.path("remaining").asLong(0));
                node.put("blockCount", n.path("numBlocks").asLong(0));
                node.put("lastContact", n.path("lastContact").asLong(0));
                node.put("adminState", n.path("adminState").asText("In Service"));
                result.add(node);
            });
        } catch (Exception e) {
            ObjectNode error = objectMapper.createObjectNode();
            error.put("error", e.getMessage());
            result.add(error);
        }
        return result;
    }

    public JsonNode getYarnApps(String state) {
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode apps = objectMapper.createArrayNode();

        try {
            String stateParam = (state != null && !state.isEmpty()) ? "?state=" + state.toUpperCase() : "";
            String rmData = fetch(resourceManagerUrl + "/ws/v1/cluster/apps" + stateParam);
            JsonNode root = objectMapper.readTree(rmData);
            JsonNode appList = root.path("apps").path("app");

            if (appList.isArray()) {
                for (JsonNode app : appList) {
                    ObjectNode a = objectMapper.createObjectNode();
                    a.put("id", app.path("id").asText());
                    a.put("name", app.path("name").asText());
                    a.put("user", app.path("user").asText());
                    a.put("queue", app.path("queue").asText());
                    a.put("state", app.path("state").asText());
                    a.put("finalStatus", app.path("finalStatus").asText());
                    a.put("progress", app.path("progress").asDouble(0));
                    a.put("applicationType", app.path("applicationType").asText());
                    a.put("startedTime", app.path("startedTime").asLong(0));
                    a.put("finishedTime", app.path("finishedTime").asLong(0));
                    a.put("elapsedTime", app.path("elapsedTime").asLong(0));
                    a.put("allocatedMB", app.path("allocatedMB").asInt(0));
                    a.put("allocatedVcores", app.path("allocatedVcores").asInt(0));
                    apps.add(a);
                }
            }

            result.set("apps", apps);
            result.put("count", apps.size());
            result.put("status", "ok");
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
        }
        return result;
    }

    public JsonNode getYarnQueues() {
        try {
            String rmData = fetch(resourceManagerUrl + "/ws/v1/cluster/scheduler");
            return objectMapper.readTree(rmData);
        } catch (Exception e) {
            ObjectNode error = objectMapper.createObjectNode();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return error;
        }
    }

    public JsonNode listHdfsDirectory(String path) {
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode files = objectMapper.createArrayNode();

        try {
            String url = namenodeUrl + "/webhdfs/v1" + path + "?op=LISTSTATUS";
            String raw = fetch(url);
            JsonNode root = objectMapper.readTree(raw);
            JsonNode statuses = root.path("FileStatuses").path("FileStatus");

            for (JsonNode fs : statuses) {
                ObjectNode f = objectMapper.createObjectNode();
                f.put("name", fs.path("pathSuffix").asText());
                f.put("type", fs.path("type").asText());
                f.put("length", fs.path("length").asLong(0));
                f.put("replication", fs.path("replication").asInt(0));
                f.put("owner", fs.path("owner").asText());
                f.put("group", fs.path("group").asText());
                f.put("permission", fs.path("permission").asText());
                f.put("modificationTime", fs.path("modificationTime").asLong(0));
                files.add(f);
            }

            result.set("files", files);
            result.put("path", path);
            result.put("status", "ok");
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
        }
        return result;
    }

    private String fetch(String url) {
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .block();
    }
}
