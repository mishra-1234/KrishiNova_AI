"""Tests for root, health, and service info endpoints."""

from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_root_endpoint() -> None:
    response = client.get("/")
    assert response.status_code == 200
    data = response.json()
    assert data["service"] == "KrishiNova AI Service"
    assert data["status"] == "running"
    assert data["docs_url"] == "/docs"


def test_health_endpoint() -> None:
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "UP"
    assert data["service"] == "KrishiNova AI Service"


def test_service_info_endpoint() -> None:
    response = client.get("/api/v1/info")
    assert response.status_code == 200
    data = response.json()
    assert data["service"] == "KrishiNova AI Service"
    assert data["api_prefix"] == "/api/v1"
    modules = {m["id"]: m for m in data["supported_ai_modules"]}
    assert "crop-recommendation" in modules
    assert modules["crop-recommendation"]["status"] == "loaded"
