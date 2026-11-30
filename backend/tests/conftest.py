import os
import tempfile
import pytest
from app import create_app
import app.services.analytics_service as analytics_service
from dataclasses import replace
from app.core.config import settings


@pytest.fixture
def client(monkeypatch):
    fd, path = tempfile.mkstemp(suffix=".db")
    os.close(fd)
    monkeypatch.setattr(analytics_service, "settings", replace(settings, database_path=path))
    app = create_app({"TESTING": True})
    with app.test_client() as test_client:
        yield test_client
    os.unlink(path)
