import pytest

from app.config import load_settings


def test_google_web_client_id_is_required_without_exposing_secrets(monkeypatch):
    monkeypatch.setattr("app.config.load_dotenv", lambda *args, **kwargs: None)
    monkeypatch.setenv("MONGODB_URI", "mongodb://localhost:27017")
    monkeypatch.setenv("MONGODB_DATABASE", "test")
    monkeypatch.delenv("GOOGLE_WEB_CLIENT_ID", raising=False)
    with pytest.raises(RuntimeError, match="GOOGLE_WEB_CLIENT_ID"):
        load_settings()
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "test-only.apps.googleusercontent.com")
    assert load_settings().google_web_client_id == "test-only.apps.googleusercontent.com"
