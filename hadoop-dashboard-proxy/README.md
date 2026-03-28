# Hadoop Dashboard Proxy

A Spring Boot proxy that connects to Hadoop's NameNode and ResourceManager REST APIs, providing a unified interface for monitoring your Hadoop cluster.

## Architecture

```
Browser Dashboard
        ↓
Spring Boot Proxy (Port 8080)
        ↓
    ├── NameNode (Port 9870) - HDFS metrics
    └── ResourceManager (Port 8088) - YARN metrics
```

## Prerequisites

- Java 8 or higher
- Maven
- Hadoop cluster running with:
  - NameNode on port 9870
  - ResourceManager on port 8088

## Quick Start

### 1. Clone the repository
```bash
git clone https://github.com/yourusername/hadoop-dashboard-proxy.git
cd hadoop-dashboard-proxy
```

### 2. Build the project
```bash
mvn clean package -DskipTests
```

### 3. Run the proxy
```bash
java -jar target/hadoop-proxy-1.0.0.jar
```

### 4. Open the dashboard
Open `dashboard.html` in your browser and configure the proxy URL (default: http://localhost:8080)

## API Endpoints

| Endpoint | Description |
|----------|-------------|
| `GET /api/status` | Proxy health check |
| `GET /api/cluster/health` | Cluster health snapshot |
| `GET /api/hdfs/info` | HDFS capacity and metrics |
| `GET /api/hdfs/datanodes` | List of DataNodes |
| `GET /api/hdfs/ls?path=/` | Directory listing |
| `GET /api/yarn/apps?state=RUNNING` | YARN applications |
| `GET /api/yarn/queues` | Scheduler queues |

## Configuration

Edit `src/main/resources/application.properties`:

```properties
server.port=8080
hadoop.namenode.url=http://localhost:9870
hadoop.resourcemanager.url=http://localhost:8088
```

## WSL2 Networking

If running in WSL2, use your WSL IP address instead of localhost:

```bash
ip addr show eth0 | grep inet | awk '{print $2}' | cut -d/ -f1
```

Then configure the dashboard with `http://<WSL_IP>:8080`

## License

MIT
