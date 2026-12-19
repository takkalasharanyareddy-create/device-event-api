# Device Event Service

Spring Boot REST API for validating, authorizing, persisting, and auditing device events.

## Run locally

Requires Java 21 and Maven. The default profile uses an in-memory H2 database, and the database is recreated on each application start.

```bash
export DEVICE_API_TOKEN='replace-with-a-long-device-token'
export FLEET_SERVICE_API_TOKEN='replace-with-a-long-fleet-token'
export H2_PASSWORD='replace-with-a-long-h2-password'
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The app has two caller identities:

- `device-client`: bearer token from `DEVICE_API_TOKEN`
- `fleet-service`: bearer token from `FLEET_SERVICE_API_TOKEN`

Both tokens must be set, not blank, and at least 16 characters. The application refuses to start if either token is missing or invalid.

For production:

```bash
export PROD_DEVICE_API_TOKEN='replace-with-a-long-device-token'
export PROD_FLEET_SERVICE_API_TOKEN='replace-with-a-long-fleet-token'
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

H2 credentials use `H2_USERNAME` and `H2_PASSWORD`. `H2_USERNAME` defaults to `sa`; `H2_PASSWORD` must be supplied.

## Endpoint behavior

Supported POST and PUT requests require the six payload fields shown below and a valid bearer token.

Request bodies for POST, PUT, and PATCH operations are limited to 4096 bytes. Oversized requests return `413 Payload Too Large`.

- `RecordType` is limited to 50 characters.
- `DeviceId` is limited to 64 characters.
- `FieldB` is limited to 255 characters.
- `FieldC` accepts up to 13 integer digits and 6 decimal places.
- `FieldA` must be a 32-bit integer.
- `EventDateTime` must be an ISO-8601 value such as `2014-05-12T05:09:48Z`.

Request validation failures return `400 Bad Request`.

POST requests are deduplicated by `DeviceId`, `RecordType`, and `EventDateTime`. A repeated combination returns `409 Conflict`; the database unique constraint also protects this combination. The conflict response includes:

```json
{
  "status": 409,
  "message": "Device event already exists for DeviceId: 357370040159770",
  "error": "Duplicate device event"
}
```

Unexpected application errors return `500 Internal Server Error` without exposing exception details.

- `POST /api/device-events/nocontent`: saves the event and returns `204 No Content`.
- `POST /api/device-events/echo`: saves the event and returns the submitted JSON with `200 OK`.
- `POST /api/device-events/device`: saves the event and returns only `DeviceId` with `200 OK`.
- Other POST paths return `400 Bad Request`.
- `GET /api/device-events`: reads a paginated page of events. It accepts `page` and `size` query parameters, defaults to 20 rows per page, sorts by `id`, and caps `size` at 100.
- `PUT /api/device-events`: updates `FieldA`, `FieldB`, and `FieldC` for a matching device event, returning `200 OK`, or `404 Not Found` if no event matches.

## API documentation

With the application running, open Swagger UI at `http://localhost:8080/swagger-ui/index.html`. The OpenAPI document is at `http://localhost:8080/v3/api-docs`.

Swagger and OpenAPI routes are public. API operations require a bearer token. In Swagger UI, select **Authorize** and enter the token value without the `Bearer ` prefix.

## H2 console

The H2 console is available only with the `dev` profile at `http://localhost:8080/h2-console`.

Connect using:

- JDBC URL: `jdbc:h2:mem:device_db`
- Username: `H2_USERNAME`, defaulting to `sa`
- Password: `H2_PASSWORD`

The H2 console is disabled in the default and `prod` profiles.

## Auditing

Spring Data JPA auditing sets `CreatedBy` and `CreatedDate` when an event is created, and `ModifiedBy` and `ModifiedDate` when it is updated. These values come from the authenticated bearer token.

`RequestAuditFilter` writes `REQUEST_RECEIVED` and `REQUEST_COMPLETED` entries to the application terminal and `logs/request-audit.log`, correlated by `X-Request-ID`. Successful completion entries contain metadata only: authenticated user, method, path, status, duration, and outcome. Failed entries additionally include the available `DeviceId` and a sanitized error message (maximum 512 characters). The `DeviceId` is extracted only after authorization; unauthenticated request bodies are not read. Authorization headers and full request/response payloads are never logged.

Logs roll daily and at 10 MB, with 30 days retained. Set `REQUEST_AUDIT_LOG_DIR` to change the log directory.

## curl demo

```bash
curl -i -X POST http://localhost:8080/api/device-events/echo \
  -H "Authorization: Bearer $DEVICE_API_TOKEN" \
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
  -H "Authorization: Bearer $DEVICE_API_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":68,"FieldB":"xxx","FieldC":123.45}'

curl -i -X POST http://localhost:8080/api/device-events/nocontent \
  -H "Authorization: Bearer $DEVICE_API_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":68,"FieldB":"xxx","FieldC":123.45}'

curl -i http://localhost:8080/api/device-events \
  -H "Authorization: Bearer $DEVICE_API_TOKEN"

curl -i -X PUT http://localhost:8080/api/device-events \
  -H "Authorization: Bearer $DEVICE_API_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"RecordType":"xxx","DeviceId":"357370040159770","EventDateTime":"2014-05-12T05:09:48Z","FieldA":69,"FieldB":"updated","FieldC":456.78}'
```

Run tests with `mvn test`.

## RabbitMQ event publishing

Start RabbitMQ:

```bash
docker compose up -d
```

RabbitMQ management UI: `http://localhost:15672` (`guest` / `guest`)

Start the API and listener in separate terminals:

```bash
export DEVICE_API_TOKEN='replace-with-a-long-device-token'
export FLEET_SERVICE_API_TOKEN='replace-with-a-long-fleet-token'
mvn spring-boot:run
```

```bash
cd ../device-event-listener
mvn spring-boot:run
```

POST an event to `/api/device-events/echo`. The API stores the event and a durable outbox
record, then the outbox publisher sends `DeviceEventCreated` payloads to
`device-events.exchange` using routing key `device.event.created`. The listener logs each
received payload and does not change or persist it.
