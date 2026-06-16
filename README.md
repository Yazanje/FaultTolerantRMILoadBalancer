# Fault-Tolerant RMI Load Balancer

A Java RMI project that demonstrates a fault-tolerant load balancer.

## Concepts

- Java RMI
- RMI Registry
- Remote interfaces
- Load balancing
- Health check
- Retry + Backoff
- Circuit Breaker
- Fallback response
- Simulated latency
- Simulated server failure

## Local console run

Run these classes in this order:

```bash
mvn clean package
```

Terminal 1:

```bash
java -cp target/classes distributedlb.LoadBalancerLauncher
```

Terminal 2:

```bash
java -cp target/classes distributedlb.WorkerServerLauncher ServerA 500 1500 0.05
```

Terminal 3:

```bash
java -cp target/classes distributedlb.WorkerServerLauncher ServerB 500 2000 0.40
```

Terminal 4:

```bash
java -cp target/classes distributedlb.WorkerServerLauncher ServerC 300 1200 0.10
```

Terminal 5:

```bash
java -cp target/classes distributedlb.ClientApp
```

## Web deployment demo

The original project is a console RMI project. Cloud platforms usually require an HTTP service to provide a public URL.

For that reason, this version includes `WebDemoLauncher`, which starts the internal RMI Registry, the Load Balancer, and three Worker Servers, then exposes a simple HTTP demo:

- `/` home page
- `/demo` sends one request through the RMI Load Balancer
- `/status` shows Load Balancer state
- `/health` returns OK

Run locally:

```bash
mvn clean package
java -cp target/classes distributedlb.WebDemoLauncher
```

Open:

```text
http://localhost:8080
```

## Deploy with Docker

This repository includes a Dockerfile.

```bash
docker build -t rmi-lb-demo .
docker run -p 8080:10000 rmi-lb-demo
```

Open:

```text
http://localhost:8080
```
