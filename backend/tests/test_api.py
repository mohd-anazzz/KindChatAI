from uuid import uuid4

def test_health(client):
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    assert response.get_json()["status"] == "healthy"


def test_analyze_safe_message(client):
    response = client.post("/api/v1/moderation/analyze", json={"message": "Could we review this together?"})
    assert response.status_code == 200
    assert response.get_json()["analysis"]["flagged"] is False


def test_analyze_insult(client):
    response = client.post("/api/v1/moderation/analyze", json={"message": "You are an idiot"})
    assert response.status_code == 200
    assert response.get_json()["analysis"]["severity"] == "medium"


def test_reject_empty_message(client):
    response = client.post("/api/v1/moderation/analyze", json={"message": "  "})
    assert response.status_code == 400


def test_rephrase_requires_api_key(client):
    response = client.post("/api/v1/ai/rephrase", json={"message": "You never listen", "tone": "polite"})
    assert response.status_code in (200, 503)
    if response.status_code == 503:
        assert response.get_json()["code"] == "AI_NOT_CONFIGURED"


# --------------------------------------------------
# ADDITIONAL REQUEST VALIDATION TESTS
# --------------------------------------------------


def test_reject_invalid_json(client):
    response = client.post(
        "/api/v1/moderation/analyze",
        data="this is not valid JSON",
        content_type="application/json",
    )

    assert response.status_code == 400
    assert response.get_json()["success"] is False


def test_reject_unsupported_content_type(client):
    response = client.post(
        "/api/v1/moderation/analyze",
        data="message=hello",
        content_type="text/plain",
    )

    assert response.status_code == 415
    assert response.get_json()["error"]["code"] == "UNSUPPORTED_MEDIA_TYPE"


def test_reject_invalid_conversation_type(client):
    response = client.post(
        "/api/v1/moderation/analyze",
        json={
            "message": "Hello, how are you?",
            "conversation_type": "unknown",
        },
    )

    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "INVALID_REQUEST"


def test_reject_unsupported_tone(client):
    response = client.post(
        "/api/v1/ai/rephrase",
        json={
            "message": "You never listen to me",
            "tone": "angry",
        },
    )

    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "INVALID_REQUEST"


def test_reject_invalid_rephrase_count(client):
    response = client.post(
        "/api/v1/ai/rephrase",
        json={
            "message": "You never listen to me",
            "tone": "polite",
            "count": 10,
        },
    )

    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "INVALID_REQUEST"


def test_reject_oversized_message(client):
    response = client.post(
        "/api/v1/moderation/analyze",
        json={
            "message": "A" * 4001,
        },
    )

    assert response.status_code == 413
    assert response.get_json()["error"]["code"] == "MESSAGE_TOO_LONG"


def test_moderation_rate_limit(client):
    """Verify that the moderation endpoint enforces its rate limit."""

    unique_ip = f"test-{uuid4()}"

    for _ in range(30):
        response = client.post(
            "/api/v1/moderation/analyze",
            json={
                "message": "Hello, how are you?",
                "conversation_type": "private",
            },
            environ_base={"REMOTE_ADDR": unique_ip},
        )

        assert response.status_code == 200

    # The 31st request should be rejected.
    response = client.post(
        "/api/v1/moderation/analyze",
        json={
            "message": "Hello, how are you?",
            "conversation_type": "private",
        },
        environ_base={"REMOTE_ADDR": unique_ip},
    )

    assert response.status_code == 429
    assert response.get_json()["success"] is False


def test_security_headers(client):
    response = client.get("/api/v1/health")

    assert response.status_code == 200

    assert response.headers["X-Content-Type-Options"] == "nosniff"
    assert response.headers["X-Frame-Options"] == "DENY"
    assert response.headers["Referrer-Policy"] == "no-referrer"

    assert response.headers["Cache-Control"] == "no-store"

    assert "default-src 'none'" in response.headers[
        "Content-Security-Policy"
    ]


def test_request_id_header(client):
    """Verify that every response receives a request ID."""

    response = client.get("/api/v1/health")

    assert response.status_code == 200

    request_id = response.headers.get("X-Request-ID")

    assert request_id is not None
    assert len(request_id) == 32

    assert all(
        character in "0123456789abcdef"
        for character in request_id
    )
