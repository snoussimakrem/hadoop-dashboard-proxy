#!/bin/bash
echo "========================================="
echo "  Hadoop Dashboard Proxy - Starting"
echo "========================================="

if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Please install Java 8+"
    exit 1
fi

if [ ! -f target/hadoop-proxy-1.0.0.jar ]; then
    echo "📦 Building project..."
    mvn clean package -DskipTests
fi

echo "🚀 Starting proxy on http://localhost:8080"
echo "   Press Ctrl+C to stop"
echo ""

java -jar target/hadoop-proxy-1.0.0.jar
