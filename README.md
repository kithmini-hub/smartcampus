# Smart Campus Sensor & Room Management API

A RESTful API built with **JAX-RS (Jersey 3)** and an embedded **Grizzly HTTP server** for managing campus rooms and sensors as part of the University of Westminster 5COSC022W coursework.

---

## API Overview

The API provides endpoints to manage:
- **Rooms** — physical spaces on campus (e.g., labs, libraries)
- **Sensors** — hardware devices deployed in rooms (temperature, CO2, occupancy, etc.)
- **Sensor Readings** — historical measurement logs per sensor

Base URL: `http://localhost:8080/api/v1`

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1` | Discovery – API metadata and resource links |
| GET | `/api/v1/rooms` | List all rooms |
| POST | `/api/v1/rooms` | Create a new room |
| GET | `/api/v1/rooms/{roomId}` | Get a specific room |
| DELETE | `/api/v1/rooms/{roomId}` | Delete a room (blocked if sensors exist) |
| GET | `/api/v1/sensors` | List all sensors (supports `?type=` filter) |
| POST | `/api/v1/sensors` | Register a new sensor |
| GET | `/api/v1/sensors/{sensorId}` | Get a specific sensor |
| GET | `/api/v1/sensors/{sensorId}/readings` | Get reading history |
| POST | `/api/v1/sensors/{sensorId}/readings` | Add a new reading |

---

## How to Build and Run

### Prerequisites
- Java JDK 17 or newer
- NetBeans IDE (with Maven built in) **or** Maven 3.8+ installed separately

### Step 1 – Open the project in NetBeans
1. Open NetBeans
2. Click **File → Open Project**
3. Navigate to the `smartcampus` folder and open it (NetBeans will detect it as a Maven project)

### Step 2 – Build the project
1. Right-click the project in the Projects panel
2. Click **Clean and Build**
3. Wait for Maven to download dependencies (first build takes ~1–2 minutes)

### Step 3 – Run the server
1. Right-click the project → **Run**
2. NetBeans will launch `Main.java`, which starts the Grizzly server
3. You will see in the console:
   ```
   Smart Campus API started at: http://localhost:8080/api/v1
   Press ENTER to stop the server...
   ```

### Step 4 – Test with Postman or curl
The API is now running at `http://localhost:8080/api/v1`

---

## Sample curl Commands

### 1. Discovery endpoint
```bash
curl -X GET http://localhost:8080/api/v1
```

### 2. Get all rooms
```bash
curl -X GET http://localhost:8080/api/v1/rooms
```

### 3. Create a new room
```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"ENG-205","name":"Engineering Workshop","capacity":40}'
```

### 4. Create a new sensor (valid roomId)
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-002","type":"Temperature","status":"ACTIVE","currentValue":21.0,"roomId":"ENG-205"}'
```

### 5. Create a sensor with invalid roomId (triggers 422 error)
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-999","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"FAKE-999"}'
```

### 6. Filter sensors by type
```bash
curl -X GET "http://localhost:8080/api/v1/sensors?type=CO2"
```

### 7. Add a reading to a sensor
```bash
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":24.7}'
```

### 8. Get reading history for a sensor
```bash
curl -X GET http://localhost:8080/api/v1/sensors/TEMP-001/readings
```

### 9. Try to add a reading to a MAINTENANCE sensor (triggers 403)
```bash
curl -X POST http://localhost:8080/api/v1/sensors/OCC-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":5.0}'
```

### 10. Delete a room that has sensors (triggers 409 Conflict)
```bash
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```

### 11. Delete a room safely (first remove its sensors or use an empty room)
```bash
curl -X DELETE http://localhost:8080/api/v1/rooms/ENG-205
```

---

## Report – Answers to Coursework Questions

### Part 1.1 – JAX-RS Resource Lifecycle

By default, JAX-RS creates a **new instance of each resource class for every incoming HTTP request** (request-scoped). This means fields declared inside a resource class are not shared between requests and cannot be used to hold persistent state.

This has a direct impact on data management: because each request gets a fresh object, any in-memory data stored as instance variables would be lost after the request completes. To solve this, this project uses a **Singleton `DataStore` class** (accessed via `DataStore.getInstance()`) that lives for the entire lifetime of the application. All resource classes retrieve this single shared instance, so data persists across requests.

Because multiple requests can arrive simultaneously and all modify the same `DataStore`, thread safety is critical. The project uses `ConcurrentHashMap` for all data collections, which allows safe concurrent reads and writes without explicit `synchronized` blocks, preventing race conditions and data corruption.

---

### Part 1.2 – HATEOAS and Hypermedia

HATEOAS (Hypermedia as the Engine of Application State) means that API responses include links to related actions and resources, rather than requiring clients to construct URLs themselves from external documentation.

This benefits client developers significantly: instead of needing to read static docs to know that creating a sensor requires POSTing to `/api/v1/sensors`, the discovery endpoint at `/api/v1` returns those URLs directly in the response. Clients can navigate the entire API programmatically. This makes the API **self-documenting**, reduces coupling between client and server (the server can change URL structures without breaking clients), and lowers the learning curve for new integrators.

---

### Part 2.1 – Returning IDs vs Full Objects in Lists

Returning only IDs (e.g., `["LIB-301", "LAB-101"]`) minimises payload size, which benefits APIs with thousands of resources by reducing bandwidth and response time. However, clients must then make a separate GET request for each ID to retrieve useful information, leading to the "N+1 request problem."

Returning full room objects in the list is more convenient for clients (all data in one call) but increases payload size. For a campus system with hundreds of rooms, this could result in large responses. The preferred modern approach is to return full objects by default but support pagination and field filtering, which is the approach used in this implementation.

---

### Part 2.2 – Is DELETE Idempotent?

Yes, the DELETE implementation is **idempotent**. Idempotency means that making the same request multiple times produces the same server state as making it once.

In this implementation:
- First DELETE on a room that exists and has no sensors → room is removed, returns `204 No Content`
- Second DELETE on the same (now non-existent) room → the room is not found, but the server still returns `204 No Content` rather than `404`

The server state after both calls is identical: the room does not exist. This is correct REST behaviour. If the room has sensors, the first call returns `409 Conflict` every time (also consistent and therefore idempotent in effect).

---

### Part 3.1 – @Consumes and Content-Type Mismatches

The `@Consumes(MediaType.APPLICATION_JSON)` annotation tells JAX-RS that the POST endpoint only accepts requests with a `Content-Type: application/json` header.

If a client sends data with `Content-Type: text/plain` or `Content-Type: application/xml`, JAX-RS will automatically reject the request before it even reaches the resource method, returning an **HTTP 415 Unsupported Media Type** response. No custom code is needed — the JAX-RS runtime handles this mismatch entirely, protecting the endpoint from malformed or unexpected input formats.

---

### Part 3.2 – @QueryParam vs Path Parameter for Filtering

Using a query parameter (`GET /api/v1/sensors?type=CO2`) is superior to a path parameter (`GET /api/v1/sensors/type/CO2`) for filtering because:

1. **Query parameters are optional by nature** — the base endpoint `GET /api/v1/sensors` still works without any filter, whereas a path-based design would need a separate route.
2. **Multiple filters compose cleanly** — e.g., `?type=CO2&status=ACTIVE` is natural; path-based multi-filtering becomes deeply nested and unreadable.
3. **REST conventions** — path segments should identify a specific resource (e.g., `/sensors/TEMP-001`). Filtering is a query concern, not a resource identity concern.
4. **Caching and bookmarking** — query parameters are a well-understood web convention for search/filter, making them easier to cache and share.

---

### Part 4.1 – Sub-Resource Locator Pattern

The Sub-Resource Locator pattern delegates handling of a URL sub-path to a separate dedicated class. In this project, `SensorResource` handles `/sensors/{sensorId}` and then returns a `SensorReadingResource` instance to handle `/sensors/{sensorId}/readings`.

The architectural benefits are significant:

- **Separation of concerns** — sensor logic and reading logic live in separate classes, each focused on one responsibility.
- **Maintainability** — as the API grows, a single "god class" with every endpoint becomes unmaintainable. Delegation keeps files small and focused.
- **Reusability** — `SensorReadingResource` could in theory be reused in other contexts.
- **Testability** — each class can be unit-tested independently.

This mirrors real-world enterprise patterns where large APIs are broken into controller hierarchies rather than monolithic files.

---

### Part 5.2 – HTTP 422 vs 404 for Missing References

When a client POSTs a new sensor with a `roomId` that doesn't exist, returning `404 Not Found` would be misleading — it implies the URL the client requested was not found, when in reality the URL `/api/v1/sensors` is perfectly valid.

`422 Unprocessable Entity` is semantically accurate because the request was **syntactically correct** (valid JSON, correct Content-Type) but **semantically invalid** — the data inside the payload referenced a resource (`roomId`) that doesn't exist. The server understood the request but could not process it due to a logical data error. This gives the client a much clearer signal about what went wrong and where to fix it.

---

### Part 5.4 – Cybersecurity Risks of Exposing Stack Traces

Exposing raw Java stack traces to API consumers is a serious security risk for several reasons:

1. **Internal path disclosure** — stack traces reveal full file system paths (e.g., `/home/user/project/src/...`), exposing server directory structure.
2. **Library and version disclosure** — stack traces show exact library names and versions (e.g., `jersey-server-3.1.3`), allowing attackers to look up known CVEs for those specific versions.
3. **Application logic exposure** — the trace reveals class names, method names, and line numbers, giving attackers a partial map of the codebase to identify vulnerable code paths.
4. **Database/query structure** — SQL exceptions in traces can expose table names, column names, and query structures useful for SQL injection attacks.

The global `ExceptionMapper<Throwable>` in this project ensures all unexpected errors return a generic `500` message to the client, while logging the full trace server-side only — where it is useful for debugging but invisible to attackers.

---

### Part 5.5 – Why Use Filters for Cross-Cutting Concerns

Using a JAX-RS filter for logging is far superior to manually adding `Logger.info()` calls in every resource method because:

1. **Single point of control** — the `LoggingFilter` class logs every request and response automatically. Adding a new endpoint requires zero extra logging code.
2. **Consistency** — manual logging is easily forgotten or inconsistently formatted; a filter guarantees uniform log entries for every single request.
3. **Separation of concerns** — resource methods should only contain business logic. Logging, authentication, and CORS are cross-cutting concerns that belong in filters, not scattered through business code.
4. **Maintainability** — to change the log format, you edit one class, not dozens of resource methods.

This is a standard application of the **Aspect-Oriented Programming (AOP)** principle, which JAX-RS filters implement natively.
