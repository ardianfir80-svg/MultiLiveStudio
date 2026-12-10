from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["service"] == "multi-live-studio-python"


def test_readiness_requires_server_side_secrets(monkeypatch):
    monkeypatch.delenv("DATABASE_URL", raising=False)
    monkeypatch.delenv("OAUTH_STATE_SECRET", raising=False)
    response = client.get("/api/v1/readiness")
    assert response.status_code == 503
    assert set(response.json()["missing_settings"]) == {
        "DATABASE_URL",
        "OAUTH_STATE_SECRET",
    }
