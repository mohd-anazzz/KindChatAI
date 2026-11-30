# Backend API — Phase 1

Base URL (local): `http://127.0.0.1:5000/api/v1`

## GET `/health`

Returns API health status.

## POST `/moderation/analyze`

Request:

```json
{
  "message": "Could we review this together?",
  "conversation_type": "private"
}
```

`conversation_type` accepts `private`, `group`, or `community`.

## POST `/ai/rephrase`

Request:

```json
{
  "message": "You never listen to my concerns.",
  "tone": "polite",
  "count": 3
}
```

`tone` accepts `polite`, `professional`, `friendly`, `empathetic`, `neutral`, `assertive`, or `concise`. `count` is an integer from 1 to 5.

## GET `/analytics/summary`

Returns aggregate counts from the local SQLite event store.

## Error conventions

- `400`: invalid request body or field
- `413`: message exceeds configured length
- `415`: request is not JSON
- `502`: AI provider request/response failure
- `503`: AI provider key is not configured

**Security note:** Phase 1 endpoints are not authenticated. Do not deploy them publicly until Firebase token verification, rate limiting, and conversation authorization are implemented.
