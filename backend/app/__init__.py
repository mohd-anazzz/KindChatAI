
"""KindChat AI Flask application factory."""

import time
import uuid

from flask import Flask, jsonify, request, g
from flask_cors import CORS
from werkzeug.exceptions import HTTPException

from app.api.routes import api
from app.core.config import settings
from app.core.validation import ValidationError
from app.core.limiter import limiter
from app.core.logging_config import configure_logging
from app.services.analytics_service import initialize_database


def configure_cors(app):
    """Configure CORS for trusted browser origins."""

    CORS(
        app,
        resources={
            r"/api/*": {
                "origins": list(settings.cors_origins),
            }
        },
        methods=["GET", "POST", "OPTIONS"],
        allow_headers=["Content-Type", "Authorization"],
        expose_headers=[
            "X-RateLimit-Limit",
            "X-RateLimit-Remaining",
            "Retry-After",
            "X-Request-ID",
        ],
        supports_credentials=False,
        max_age=600,
    )


def configure_request_logging(app, logger):
    """Add request IDs and structured HTTP request logs."""

    @app.before_request
    def start_request():
        g.request_id = uuid.uuid4().hex
        g.request_started_at = time.perf_counter()

    @app.after_request
    def log_request(response):
        request_id = getattr(g, "request_id", "unknown")

        started_at = getattr(
            g,
            "request_started_at",
            time.perf_counter(),
        )

        duration_ms = round(
            (time.perf_counter() - started_at) * 1000,
            2,
        )

        response.headers["X-Request-ID"] = request_id

        logger.info(
            "HTTP request completed",
            extra={
                "request_id": request_id,
                "method": request.method,
                "path": request.path,
                "status_code": response.status_code,
                "duration_ms": duration_ms,
            },
        )

        return response


def configure_error_handlers(app, logger):
    """Register centralized error handlers."""

    @app.errorhandler(ValidationError)
    def handle_validation_error(error):
        return jsonify({
            "success": False,
            "error": {
                "code": error.code,
                "message": error.message,
            },
        }), error.status_code

    @app.errorhandler(HTTPException)
    def handle_http_exception(error):
        return jsonify({
            "success": False,
            "error": {
                "code": error.name.upper().replace(" ", "_"),
                "message": error.description,
            },
        }), error.code

    @app.errorhandler(Exception)
    def handle_unexpected_exception(error):
        logger.exception(
            "Unexpected application error",
            extra={
                "request_id": getattr(
                    g,
                    "request_id",
                    "unknown",
                ),
            },
        )

        return jsonify({
            "success": False,
            "error": {
                "code": "INTERNAL_SERVER_ERROR",
                "message": "An unexpected error occurred.",
            },
        }), 500


def configure_security_headers(app):
    """Add security-related HTTP response headers."""

    @app.after_request
    def add_security_headers(response):

        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["Referrer-Policy"] = "no-referrer"

        response.headers[
            "X-Permitted-Cross-Domain-Policies"
        ] = "none"

        response.headers["Permissions-Policy"] = (
            "camera=(), microphone=(), geolocation=()"
        )

        response.headers["Content-Security-Policy"] = (
            "default-src 'none'; "
            "frame-ancestors 'none'; "
            "base-uri 'none'"
        )

        if request.path.startswith("/api/"):
            response.headers["Cache-Control"] = "no-store"

        if (
            settings.environment.lower() == "production"
            and request.is_secure
        ):
            response.headers["Strict-Transport-Security"] = (
                "max-age=31536000"
            )

        return response


def create_app(test_config=None):
    """Create and configure the Flask application."""

    app = Flask(__name__)

    app.config.update(
        TESTING=False,

        # Allow audio and image uploads up to 10 MB.
        MAX_CONTENT_LENGTH=10 * 1024 * 1024,

        JSON_SORT_KEYS=False,
        RATELIMIT_HEADERS_ENABLED=True,
    )

    if test_config:
        app.config.update(test_config)

    # Configure structured logging.
    logger = configure_logging()

    # Initialize rate limiter.
    limiter.init_app(app)

    # Configure trusted browser origins.
    configure_cors(app)

    # Register API routes.
    app.register_blueprint(
        api,
        url_prefix="/api/v1",
    )

    # Initialize analytics database.
    initialize_database()

    # Register request logging and error handling.
    configure_request_logging(app, logger)
    configure_error_handlers(app, logger)

    # Register security headers.
    configure_security_headers(app)

    @app.get("/")
    def index():
        return jsonify({
            "success": True,
            "name": settings.app_name,
            "status": "running",
            "api_version": "v1",
        })

    return app
