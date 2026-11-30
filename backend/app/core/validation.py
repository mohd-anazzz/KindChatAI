
"""Reusable request validation utilities for KindChat AI."""

from flask import request


class ValidationError(Exception):
    """Application-level request validation error."""

    def __init__(
        self,
        message: str,
        status_code: int = 400,
        code: str = "INVALID_REQUEST",
    ):
        super().__init__(message)
        self.message = message
        self.status_code = status_code
        self.code = code


def get_json_object() -> dict:
    """Return a validated JSON request body."""

    if not request.is_json:
        raise ValidationError(
            "Content-Type must be application/json.",
            status_code=415,
            code="UNSUPPORTED_MEDIA_TYPE",
        )

    body = request.get_json(silent=True)

    if not isinstance(body, dict):
        raise ValidationError(
            "A valid JSON object is required."
        )

    return body


def validate_message(body: dict, max_length: int) -> str:
    """Validate and normalize a message."""

    message = body.get("message")

    if not isinstance(message, str) or not message.strip():
        raise ValidationError(
            "message must be a non-empty string."
        )

    message = message.strip()

    if len(message) > max_length:
        raise ValidationError(
            f"message must be {max_length} characters or fewer.",
            status_code=413,
            code="MESSAGE_TOO_LONG",
        )

    return message


def validate_choice(value, field: str, allowed: set[str]) -> str:
    """Validate a string against an allowed set of values."""

    if not isinstance(value, str) or value not in allowed:
        choices = ", ".join(sorted(allowed))

        raise ValidationError(
            f"{field} must be one of: {choices}."
        )

    return value


def validate_integer(
    value,
    field: str,
    minimum: int,
    maximum: int,
) -> int:
    """Validate an integer within an inclusive range."""

    # bool is a subclass of int in Python, so reject it explicitly.
    if (
        not isinstance(value, int)
        or isinstance(value, bool)
        or not minimum <= value <= maximum
    ):
        raise ValidationError(
            f"{field} must be an integer between "
            f"{minimum} and {maximum}."
        )

    return value
