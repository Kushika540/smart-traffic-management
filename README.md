# Smart Traffic Management with Edge AI

A Java control platform for city intersections. Each junction runs an edge node that does detection locally and reports compact results; a central server stores them, adapts signal timing to live demand, pre-empts signals for emergency vehicles, and flags failures. Operators work from a Swing desktop client or a JSP web dashboard.

Built as a 3rd-year project at Alliance University. The edge devices and detection models are simulated (no cameras or Jetson boards available), but the server side is complete and talks to edge nodes over a real HTTP API, so a physical device could replace a simulated one without server changes.

## Why

Most signals still run fixed cycles: every approach gets the same green regardless of queue. Streaming video to a central server to fix that is expensive and fragile. The idea here is to keep inference at the junction, send only counts and detections upstream, and let the junction keep running when the uplink drops.

## Architecture

```
   junction (x8)                         central server (single JVM)
 ┌────────────────────┐   POST JSON   ┌──────────────────────────────────────┐
 │ edge node thread   │ ────────────▶ │ /api/detections  (servlet)           │
 │  vehicle/violation │               │   TrafficService.process()           │
 │  /emergency detect │ ◀──────────── │     counts, density, detections      │
 │  local buffer      │  signal plan  │     congestion forecast              │
 └────────────────────┘  in response  │     adaptive green split             │
                                      │     violations / emergency / parking │
                                      │              │ JDBC                  │
                                      │           MySQL                      │
                                      │     Swing client     JSP dashboard   │
                                      └──────────────────────────────────────┘
```

Every 5 seconds each node sends one payload per signal cycle and gets the next signal plan back in the same response.

## Design decisions

**The signal plan rides on the HTTP response.** There's no second channel from server to edge. If the server is unreachable, the node keeps applying its last plan, so a network fault degrades to "slightly stale timing" instead of "dark junction".

**Store-and-forward on the edge.** When a POST fails, the node appends the payload to a local JSONL file and replays it in order once the link is back. Replayed payloads keep their original timestamps and carry a `replayed` flag; the server stores their data but skips side effects that only make sense in real time (heartbeat refresh, emergency pre-emption, signal re-planning).

**Proportional green split, clamped.** Demand per approach = queue + arrivals. Green time is the cycle's available time split in proportion to demand, clamped to [15 s, 90 s]. The floor protects pedestrian crossing time; the ceiling stops one heavy approach from starving the rest. Simpler than Webster's method, and easy to reason about when it misbehaves.

**Emergency pre-emption through a priority queue.** Requests (from a camera detection or a dispatcher) go into a `PriorityBlockingQueue` ordered ambulance > fire > police, then by arrival. One worker thread drains it, so two vehicles never fight over the same junction. The route is Dijkstra over the junction graph with haversine edge weights. Each signal on the route remembers its previous mode and is released on a staggered timer, which gives a rough green wave.

**Failure detection is pull-based.** A scheduled monitor marks any node silent for 15 s as `OFFLINE` and opens an incident. It doesn't depend on the node reporting its own death.

**Humans confirm enforcement.** Detected violations land as `PENDING` with a confidence score; an officer verifies or rejects. Detections under a configurable confidence threshold (default 0.60) are dropped on arrival.

**One process, one command.** Tomcat is embedded, so the API, the web dashboard, the simulators and the desktop client start from a single `main`. No separate app-server setup for whoever runs it.

## Results

From a 2.5-minute run with 8 junctions, 6 on adaptive timing and 2 left on fixed timing as a control:

| Mode | Avg queue (vehicles) | Avg occupancy | Readings at red congestion |
|---|---|---|---|
| Adaptive | 10.9 | 28.0% | 7% |
| Fixed | 77.6 | 61.9% | 42% |

This is measured against the simulator's own queue model (arrivals vs. green-time discharge), so read it as evidence that the controller behaves sensibly, not as a traffic-engineering claim. Validating it properly would need real counts, or a SUMO scenario.

Scenarios checked by hand: node failure → offline + incident within ~25 s; 15 s server outage → zero lost readings after resync; emergency dispatch across 5 junctions → all pre-empted within ~3 s and restored afterwards; unauthenticated and malformed API calls rejected (401 / 400).

## Running it

Requirements: JDK 17, MySQL 8, Maven (IntelliJ bundles one).

```bash
mysql -u root -p < sql/schema.sql          # creates smart_traffic with demo data
cp config.example.properties config.properties   # then set db.password
mvn compile exec:java                      # or run Main from your IDE
```

Log in as `admin` / `admin123` (other roles: `officer`, `operator`, `emergency`, `engineer`, `aiengineer`, each with password `<name>123`, except `aiengineer` / `ai123`). The web dashboard is at http://localhost:8080/login. Run `Main --headless` to start only the server and simulators.

`config.properties` is git-ignored. Settings such as the confidence threshold and green-time limits can also be changed from the Settings screen.

## Edge API

Anything that can POST JSON can act as an edge node:

```bash
curl -X POST http://localhost:8080/api/detections \
  -H "Content-Type: application/json" \
  -H "X-Edge-Key: edge-secret-2026" \
  -d '{
    "nodeId": "EN-01", "intersectionId": 1, "timestamp": 1796169600000,
    "cpu": 41.5, "memory": 52.0, "fps": 26.3, "latencyMs": 38,
    "occupancy": 47.5, "activeRoad": "North",
    "roads": [
      {"road": "North", "cars": 9, "bikes": 5, "buses": 1, "trucks": 1, "queue": 14, "avgSpeed": 31.0},
      {"road": "South", "cars": 4, "bikes": 2, "buses": 0, "trucks": 0, "queue": 3,  "avgSpeed": 42.0},
      {"road": "East",  "cars": 6, "bikes": 3, "buses": 1, "trucks": 0, "queue": 8,  "avgSpeed": 36.5},
      {"road": "West",  "cars": 2, "bikes": 2, "buses": 0, "trucks": 0, "queue": 1,  "avgSpeed": 44.0}
    ],
    "detections": [
      {"type": "VIOLATION", "objectClass": "NO_HELMET", "confidence": 0.87,
       "cameraId": "EN-01-CAM-N", "road": "North", "vehicleNumber": "KA05MX4821"}
    ]
  }'
```

Response, which is the plan the node should apply next cycle:

```json
{"mode": "ADAPTIVE", "greens": {"North": 50, "South": 15, "East": 30, "West": 15}}
```

## Layout

```
src/main/java/com/smarttraffic/
  ai/        detectors (interface + 3 simulated models), signal controllers, congestion predictor
  edge/      EdgeNode (Jetson / Raspberry Pi subclasses), simulator threads, HTTP client,
             offline buffer, heartbeat monitor
  service/   TrafficService (ingest pipeline), EmergencyService, RouteFinder, reports, auth
  web/       embedded Tomcat, API servlet, login/dashboard servlets
  ui/        Swing client: 16 screens, role-filtered navigation
  db/        thin JDBC layer (PreparedStatement everywhere, batch inserts for readings)
sql/schema.sql   19 tables + seed data for 8 Bengaluru junctions
```

## Stack

Java 17 · Swing (FlatLaf) · Jakarta Servlets/JSP on embedded Tomcat 10 · JDBC · MySQL 8 · Gson · Maven

## Limitations and next steps

- Detection is simulated. The obvious next step is a YOLO model on a Raspberry Pi or Jetson posting to the same endpoint.
- Edge authentication is a shared key. Real deployment would need per-device credentials (mTLS or signed tokens).
- Dashboards poll every few seconds; server-sent events would be the cleaner fit.
- The congestion forecast is a linear fit over the last 8 readings. Fine for a trend signal, not a real forecaster.
- There are no automated tests yet. The controller and predictor are pure functions and are the first candidates for JUnit.
- Single server instance; nothing here is designed for horizontal scale.


