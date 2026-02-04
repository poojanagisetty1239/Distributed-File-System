# Distributed-File-System
## Overview
A Java-based distributed file system inspired by HDFS.

## Components
- NameNode: Metadata management and heartbeat tracking
- DataNode: Block storage and retrieval
- Client: Read/write orchestration
- REST API: External access and cluster inspection

## Features
- Block-based storage
- Configurable replication
- Basic fault tolerance via heartbeats and replica reassignment
- Client-side load-balanced reads
- REST APIs secured with basic authentication
- Cluster and request metrics exposure

## Tech Stack
- Java (8+)
- Spring Boot
- TCP Sockets
- Maven
- JUnit

## How to Run
1. Start NameNode
2. Start multiple DataNodes
3. Start Spring Boot API
4. Use REST endpoints for DFS operations

