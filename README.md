# Device Event Service

Spring Boot REST API for validating, authorizing, persisting, and auditing device events.

## Run locally

Requires Java 21 and Maven. The default profile uses an in-memory H2 database. The database and tables are recreated on every app start, so data does not persist after shutdown.

```bash
mvn spring-boot:run
```

The demo has two caller identities, each mapped to its own bearer token:

- `device-client`: token from `DEVICE_API_TOKEN` (default `my-secret-token`)
- `fleet-service`: token from `FLEET_SERVICE_API_TOKEN` (default `fleet-service-token`)

Supply the corresponding token in the `Authorization: Bearer <token>` header. These defaults are for local demonstration only; configure secret values through environment variables outside the POC.

## Endpoint behavior

Every supported POST and PUT request requires the six payload fields shown in the example below and a valid bearer token.
`RecordType` is limited to 50 characters, `DeviceId` to 64 characters, and `FieldB` to 255 characters. `FieldC` accepts up to 13 integer digits and 6 decimal places, matching its database precision. `FieldA` must be a 32-bit integer.
If request validation fails, the API returns `400 Bad Request` with a field-to-message `errors` object, for example: `{"status":400,"message":"Validation failed","errors":{"recordType":"RecordType is mandatory"}}`. Invalid `EventDateTime` values return a `400` response identifying `eventDateTime`; use an ISO-8601 value such as `2014-05-12T05:09:48Z`.
POST requests are deduplicated by the combination of `DeviceId`, `RecordType`, and `EventDateTime`. A repeated combination returns `409 Conflict` and does not create another record. A matching database unique constraint also protects the combination. The response includes `{"status":409,"message":"Device event already exists for DeviceId: 357370040159770","error":"Duplicate device event"}`.
Unexpected application errors return `500 Internal Server Error` with `{"status":500,"message":"An unexpected error occurred"}`. The exception details are logged server-side and are not exposed in the response.

- `POST /api/device-events/nocontent`: saves the event, returns `204 No Content`.
- `POST /api/device-events/echo`: saves the event, returns the submitted JSON with `200 OK`.
- `POST /api/device-events/device`: saves the event, returns only `DeviceId` with `200 OK`.
- Other POST paths return `400 Bad Request`.
- `GET /api/device-events` reads all events.
- `PUT /api/device-events` locates an event by `DeviceId`, `RecordType`, and `EventDateTime`, then updates only `FieldA`, `FieldB`, and `FieldC`. It returns the updated event with `200 OK`, or `404 Not Found` if no event matches.

## API documentation

With the application running, open Swagger UI at `http://localhost:8080/swagger-ui/index.html`. The OpenAPI document is available at `http://localhost:8080/v3/api-docs`.
The documentation routes are public, but API operations still require a bearer token. In Swagger UI, select **Authorize** and enter the token value without the `Bearer ` prefix.

The H2 console is available at `http://localhost:8080/h2-console`. Connect with JDBC URL `jdbc:h2:mem:device_db`, username `sa`, and an empty password.

Spring Data JPA auditing fills `CreatedBy` and `CreatedDate` when an event is created, and `ModifiedBy` and `ModifiedDate` when it is updated. These values come from the identity associated with the bearer token.

HTTP request auditing is separate from entity auditing. `RequestAuditFilter` writes a `REQUEST_RECEIVED` and a `REQUEST_COMPLETED` entry for each request to `logs/request-audit.log`, correlated by a generated request ID. Completion entries include the authenticated user, method, path, status, duration, request body, and response body. HTTP error responses include the response body as the failure reason. Unexpected MVC exceptions are logged with their stack trace by `GlobalExceptionHandler`; the request audit entry records the resulting 500 response. The request ID is also returned in the `X-Request-ID` response header.

Logs roll daily and when they reach 10 MB, with 30 days retained. Set `REQUEST_AUDIT_LOG_DIR` to change the log directory. Request and response bodies are currently logged for every outcome without redaction or an application-level per-body size cap. They may contain sensitive data, and large bodies can increase memory and disk usage. Authorization headers are not logged.

## curl demo

```bash
curl -i -X POST http://localhost:8080/api/device-events/echo \
  -H 'Authorization: Bearer my-secret-token' \
  -H 'Content-Type: application/json' \
  -d '{
    "RecordType": "xxx",
    "DeviceId": "357370040159770",
    "EventDateTime": "2014-05-12T05:09:48Z",
    "FieldA": 68,
    "FieldB": "xxx",
    "FieldC": 123.45
  }'

curl -i -X POST http://localhost:8080/api/device-events/device \
  -H 'Authorization: Bearer my-secret-token' \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":68,"FieldB":"xxx","FieldC":123.45}'

curl -i -X POST http://localhost:8080/api/device-events/nocontent \
  -H 'Authorization: Bearer my-secret-token' \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":68,"FieldB":"xxx","FieldC":123.45}'

curl -i http://localhost:8080/api/device-events \
  -H 'Authorization: Bearer my-secret-token'

curl -i -X PUT http://localhost:8080/api/device-events \
  -H 'Authorization: Bearer my-secret-token' \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":69,"FieldB":"updated","FieldC":456.78}'
```

Run tests with `mvn test`. Controller tests mock the service and exclude database auto-configuration, so tests do not connect to a database.
