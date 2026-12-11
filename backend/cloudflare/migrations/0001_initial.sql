CREATE TABLE IF NOT EXISTS connected_accounts (
  id TEXT PRIMARY KEY,
  provider TEXT NOT NULL,
  provider_subject TEXT NOT NULL,
  encrypted_access_token TEXT NOT NULL,
  encrypted_refresh_token TEXT NOT NULL,
  token_expires_at INTEGER NOT NULL,
  refresh_token_expires_at INTEGER NOT NULL,
  granted_scopes TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL,
  UNIQUE(provider, provider_subject)
);

CREATE INDEX IF NOT EXISTS idx_connected_accounts_provider
  ON connected_accounts(provider);

CREATE INDEX IF NOT EXISTS idx_connected_accounts_token_expiry
  ON connected_accounts(token_expires_at);
