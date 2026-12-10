from __future__ import annotations

import os
from fastapi import FastAPI
from fastapi.responses import JSONResponse
from app.integration import router as integration_router

app = FastAPI(
    title="MultiLiveStudio Python API",
    version="0.1.0",
    docs_url="/api/docs",
    redoc_url=None,
)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "multi-live-studio-python"}


@app.get("/api/v1/readiness")
def readiness():
    required = ("DATABASE_URL", "OAUTH_STATE_SECRET")
    missing = [name for name in required if not os.getenv(name)]
    payload = {
        "status": "ready" if not missing else "configuration_required",
        "service": "multi-live-studio-python",
        "missing_settings": missing,
    }
    return JSONResponse(status_code=200 if not missing else 503, content=payload)


app.include_router(integration_router)
