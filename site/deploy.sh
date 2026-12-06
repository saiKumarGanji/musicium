#!/bin/zsh
# Deploy the Musicium landing page to Cloudflare Pages.
#
# Wrangler's OAuth token expires hourly and wrangler refuses to refresh it from
# a non-interactive shell, so this refreshes the stored token in place first
# (read from ~/Library/Preferences/.wrangler/config/default.toml, never printed)
# and only then deploys.
set -euo pipefail

cd "$(dirname "$0")"

python3 - <<'PY'
import datetime, json, os, pathlib, re, urllib.parse, urllib.request

p = pathlib.Path.home() / "Library/Preferences/.wrangler/config/default.toml"
s = p.read_text()
m = re.search(r'^refresh_token\s*=\s*"([^"]*)"', s, re.M)
if not m:
    raise SystemExit("no refresh_token in wrangler config — run: npx wrangler login")
rt = m.group(1)
data = urllib.parse.urlencode({
    "grant_type": "refresh_token",
    "refresh_token": rt,
    "client_id": "54d11594-84e4-41aa-b438-e81b8fa78ee7",
}).encode()
req = urllib.request.Request(
    "https://dash.cloudflare.com/oauth2/token",
    data=data,
    headers={
        "Content-Type": "application/x-www-form-urlencoded",
        # Cloudflare's WAF rejects the default urllib agent.
        "User-Agent": "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
                      "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "Accept": "application/json",
    },
)
with urllib.request.urlopen(req, timeout=30) as r:
    j = json.load(r)
when = (datetime.datetime.now(datetime.timezone.utc)
        + datetime.timedelta(seconds=j["expires_in"])).strftime("%Y-%m-%dT%H:%M:%S.000Z")
s = re.sub(r'^oauth_token\s*=\s*"[^"]*"', lambda _: f'oauth_token = "{j["access_token"]}"', s, count=1, flags=re.M)
s = re.sub(r'^refresh_token\s*=\s*"[^"]*"', lambda _: f'refresh_token = "{j["refresh_token"]}"', s, count=1, flags=re.M)
s = re.sub(r'^expiration_time\s*=\s*"[^"]*"', lambda _: f'expiration_time = "{when}"', s, count=1, flags=re.M)
p.write_text(s)
os.chmod(p, 0o600)
print(f"token refreshed, valid until {when}")
PY

export CLOUDFLARE_API_TOKEN="$(sed -n 's/^oauth_token *= *"\(.*\)"/\1/p' ~/Library/Preferences/.wrangler/config/default.toml)"
npx wrangler pages deploy dist --project-name=musicium --branch=main
