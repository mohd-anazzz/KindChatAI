
import pytest

from app.core.config import Settings


def test_default_configuration(monkeypatch):
    monkeypatch.setenv("APP_ENV", "development")
    monkeypatch.delenv("DEBUG", raising=False)

    config = Settings.from_environment()

    assert config.environment == "development"
    assert config.debug is True
    assert config.max_message_length == 4000
    assert config.gemini_api_key == ""


def test_production_debug_disabled_by_default(monkeypatch):
    monkeypatch.setenv("APP_ENV", "production")
    monkeypatch.delenv("DEBUG", raising=False)

    config = Settings.from_environment()

    assert config.environment == "production"
    assert config.debug is False


def test_production_rejects_debug_true(monkeypatch):
    monkeypatch.setenv("APP_ENV", "production")
    monkeypatch.setenv("DEBUG", "true")

    with pytest.raises(ValueError, match="DEBUG must be false"):
        Settings.from_environment()


def test_invalid_environment_rejected(monkeypatch):
    monkeypatch.setenv("APP_ENV", "invalid")

    with pytest.raises(ValueError, match="APP_ENV"):
        Settings.from_environment()


def test_invalid_gemini_timeout_rejected(monkeypatch):
    monkeypatch.setenv("APP_ENV", "development")
    monkeypatch.setenv("GEMINI_TIMEOUT_SECONDS", "abc")

    with pytest.raises(ValueError, match="GEMINI_TIMEOUT_SECONDS"):
        Settings.from_environment()


def test_gemini_timeout_out_of_range_rejected(monkeypatch):
    monkeypatch.setenv("APP_ENV", "development")
    monkeypatch.setenv("GEMINI_TIMEOUT_SECONDS", "500")

    with pytest.raises(ValueError, match="GEMINI_TIMEOUT_SECONDS"):
        Settings.from_environment()


def test_invalid_message_length_rejected(monkeypatch):
    monkeypatch.setenv("APP_ENV", "development")
    monkeypatch.setenv("MAX_MESSAGE_LENGTH", "0")

    with pytest.raises(ValueError, match="MAX_MESSAGE_LENGTH"):
        Settings.from_environment()


def test_invalid_port_rejected(monkeypatch):
    monkeypatch.setenv("APP_ENV", "development")
    monkeypatch.setenv("PORT", "70000")

    with pytest.raises(ValueError, match="PORT"):
        Settings.from_environment()
