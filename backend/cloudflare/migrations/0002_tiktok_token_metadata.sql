-- Additional metadata needed for encrypted TikTok OAuth token lifecycle.
ALTER TABLE connected_accounts ADD COLUMN refresh_token_expires_at INTEGER;
ALTER TABLE connected_accounts ADD COLUMN granted_scopes TEXT NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS idx_connected_accounts_token_expiry
  ON connected_accounts(token_expires_at);
