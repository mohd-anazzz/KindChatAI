"""Environment-backed application configuration."""

from dataclasses import dataclass
import os


SUPPORTED_ENVIRONMENTS = {"development", "testing", "production"}
SUPPORTED_LOG_LEVELS = {"DEBUG", "INFO", "WARNING", "ERROR", "CRITICAL"}


def get_csv_env(name: str, default: str = "") -> tuple[str, ...]:
    """Read comma-separated environment values."""
    return tuple(
        item.strip()
        for item in os.getenv(name, default).split(",")
        if item.strip()
    )


def get_bool_env(name: str, default: bool) -> bool:
    """Read and validate a boolean environment variable."""
    value = os.getenv(name)

    if value is None:
        return default

    normalized = value.strip().lower()

    if normalized in {"true", "1", "yes", "on"}:
        return True

    if normalized in {"false", "0", "no", "off"}:
        return False

    raise ValueError(
        f"{name} must be a boolean value: true or false."
    )


def get_int_env(
    name: str,
    default: int,
    minimum: int,
    maximum: int,
) -> int:
    """Read and validate an integer environment variable."""
    raw_value = os.getenv(name, str(default))

    try:
        value = int(raw_value)
    except (TypeError, ValueError) as exc:
        raise ValueError(
            f"{name} must be a valid integer."
        ) from exc

    if not minimum <= value <= maximum:
        raise ValueError(
            f"{name} must be between {minimum} and {maximum}."
        )

    return value


@dataclass(frozen=True)
class Settings:
    """Validated application settings."""

    app_name: str
    environment: str
    database_path: str

    gemini_api_key: str
    gemini_model: str
    gemini_timeout_seconds: int

    max_message_length: int

    cors_origins: tuple[str, ...]

    log_level: str
    debug: bool

    host: str
    port: int

    @classmethod
    def from_environment(cls):
        """Build settings from environment variables."""

        environment = os.getenv(
            "APP_ENV",
            "development",
        ).strip().lower()

        if environment not in SUPPORTED_ENVIRONMENTS:
            raise ValueError(
                "APP_ENV must be development, testing, or production."
            )

        database_path = os.getenv(
            "DATABASE_PATH",
            "instance/kindchat.db",
        ).strip()

        if not database_path:
            raise ValueError("DATABASE_PATH cannot be empty.")

        gemini_model = os.getenv(
            "GEMINI_MODEL",
            "gemini-2.5-flash",
        ).strip()

        if not gemini_model:
            raise ValueError("GEMINI_MODEL cannot be empty.")

        log_level = os.getenv(
            "LOG_LEVEL",
            "INFO",
        ).strip().upper()

        if log_level not in SUPPORTED_LOG_LEVELS:
            raise ValueError(
                "LOG_LEVEL must be DEBUG, INFO, WARNING, ERROR, or CRITICAL."
            )

        debug = get_bool_env(
            "DEBUG",
            default=(environment == "development"),
        )

        if environment == "production" and debug:
            raise ValueError(
                "DEBUG must be false in production."
            )

        return cls(
            app_name=os.getenv(
                "APP_NAME",
                "KindChat AI API",
            ).strip(),

            environment=environment,

            database_path=database_path,

            gemini_api_key=os.getenv(
                "GEMINI_API_KEY",
                "",
            ).strip(),

            gemini_model=gemini_model,

            gemini_timeout_seconds=get_int_env(
                "GEMINI_TIMEOUT_SECONDS",
                default=25,
                minimum=1,
                maximum=120,
            ),

            max_message_length=get_int_env(
                "MAX_MESSAGE_LENGTH",
                default=4000,
                minimum=1,
                maximum=20000,
            ),

            cors_origins=get_csv_env("CORS_ORIGINS"),

            log_level=log_level,

            debug=debug,

            host=os.getenv(
                "HOST",
                "0.0.0.0",
            ).strip(),

            port=get_int_env(
                "PORT",
                default=5000,
                minimum=1,
                maximum=65535,
            ),
        )


settings = Settings.from_environment()