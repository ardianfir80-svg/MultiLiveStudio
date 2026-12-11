# Python backend (migration foundation)

FastAPI is the target backend runtime for new MultiLiveStudio server features.
The existing Cloudflare Worker and D1 implementation remain in place during
migration. Do not disable or replace the current worker until endpoint parity,
OAuth state handling, encrypted credential storage, and deployment tests pass.

## Local run
```bash
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload
pytest -q
```

## Endpoints
- `GET /health`: process liveness.
- `GET /api/v1/readiness`: checks required environment variable presence only.

## Required configuration
- `DATABASE_URL`
- `OAUTH_STATE_SECRET`

OAuth client secrets and platform tokens must remain server-side in deployment
secret storage. Never log or commit tokens, stream keys, or signing material.
