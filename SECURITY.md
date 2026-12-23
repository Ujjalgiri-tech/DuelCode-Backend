# DuelCode backend security guide

## 1. Where secrets belong

Put real local secrets only in `DuelCode_Backend/.env`.
That file is ignored by Git and must never be committed.

`DuelCode_Backend/.env` holds values such as:

- `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`
- `JWT_SECRET`
- `DB_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`
- `ONLINECOMPILER_API_KEY` and `JUDGE0_API_KEY`

Spring Boot loads `.env` with the existing line in `application.properties`:

```properties
spring.config.import=optional:file:.env[.properties]
```

Use only that loader. Do not add a second dotenv loader.

`application.yml`, `application.properties`, and Java classes must use
environment placeholders such as `${GOOGLE_CLIENT_ID}` or `${GOOGLE_CLIENT_SECRET}`.
They must not contain real values.

## 2. Files that must never be committed

- `.env`, `.env.local`, `.env.production`, and any other `.env.*` file
- private keys and certificates: `*.pem`, `*.key`, `*.p12`, `*.pfx`, `*.jks`
- local database dumps or backups
- any file with a real password, API key, OAuth secret, JWT secret, or token
- `application-local.yml` and other local override files

`.env.example` is a template with placeholders only. It is safe to commit.

## 3. Create `.env` on Windows (PowerShell)

```powershell
cd C:\Users\Dell\OneDrive\Desktop\DuelCode\DuelCode_Backend
Copy-Item .env.example .env
notepad .env
```

Fill in the real values in Notepad. Save the file. Never paste secrets into chat,
issues, commits, or logs.

## 4. Check ignored files

```powershell
cd C:\Users\Dell\OneDrive\Desktop\DuelCode\DuelCode_Backend
git check-ignore -v .env
git ls-files --error-unmatch .env
```

Expected result:

- `git check-ignore -v .env` prints the `.gitignore` rule for `.env`.
- `git ls-files --error-unmatch .env` prints an error, which means `.env` is not tracked.
- `git ls-files .env.example` prints `.env.example`, which means the template is tracked.

If `.env` is ever tracked, stop it from being tracked without deleting the local file:

```powershell
git rm --cached .env
git commit -m "Stop tracking local .env"
```

## 5. Local pre-commit secret scanning

The repository uses `.githooks/pre-commit`.
Enable it once for your clone:

```powershell
cd C:\Users\Dell\OneDrive\Desktop\DuelCode\DuelCode_Backend
git config core.hooksPath .githooks
git config --get core.hooksPath
```

The hook scans staged changes only. It uses Gitleaks when it is installed, and a
Python fallback scanner when it is not. It prints rule names and file names only;
secret values are hidden.

Install Gitleaks on Windows (optional but recommended):

```powershell
winget install Gitleaks.Gitleaks
gitleaks version
```

The hook also checks `C:\Users\<you>\AppData\Local\gitleaks\gitleaks.exe` and the
`GITLEAKS_BIN` environment variable.

Test the hook:

```powershell
# Stage a real change, then commit. The hook must pass.
git add README.md
git commit -m "test hook"
```

If the hook blocks a commit, remove the secret from the staged file, put the real
value in `.env`, use an environment placeholder, then commit again.

## 6. Scan before pushing

Scan the current working tree and all commits you plan to push:

```powershell
cd C:\Users\Dell\OneDrive\Desktop\DuelCode\DuelCode_Backend

# Scan all commits reachable from all refs (values redacted)
gitleaks git . --config .gitleaks.toml --log-opts="--all" --redact --no-banner

# Scan only the commits that are not on origin yet (example for branch auth)
gitleaks git . --config .gitleaks.toml --log-opts="origin/main..auth" --redact --no-banner
```

A clean scan exits with code 0. A finding exits with code 1 and prints redacted
rule and file details.

## 7. GitHub Actions and GitHub Push Protection

`.github/workflows/secret-scan.yml` runs Gitleaks on every push, pull request, and
manual run. It scans full Git history and fails when a secret is found.

Do not disable GitHub Push Protection. Do not use GitHub's secret-scanning unblock
links. If GitHub blocks a push, find the reported commit and path, remove the secret
from the files and from the affected history, then push the cleaned branch.

## 8. If a secret is committed by mistake

1. Stop. Do not push the branch again.
2. Treat the secret as compromised and rotate it at the provider
   (for example, create a new Google OAuth client secret).
3. Put the new value in `DuelCode_Backend/.env`.
4. Remove the secret from the current files. Replace it with an environment placeholder.
5. Remove it from all affected Git history before pushing. Use `git filter-repo` or
   `git filter-branch` on only the affected refs. Inspect remote refs first.
6. Scan the cleaned branch with Gitleaks before pushing.
7. If a remote branch already contains the secret, coordinate before replacing
   remote history. Use `git push --force-with-lease` only after checking that no
   remote-only work will be lost. Never use plain `--force`.
8. Verify the push result. If GitHub rejects it, read the new reported commit and
   path and fix that cause.

## 9. Future branches

Every new branch starts from a commit in this repository. The protections apply to
all branches:

- `.gitignore` ignores `.env` and local secret files on every branch.
- `.env.example` contains placeholders only.
- The pre-commit hook scans staged content on every branch.
- The GitHub Actions workflow scans every push and pull request.
- The config templates use environment placeholders.

Before publishing a branch such as `main`, `master`, `questions`, or a feature
branch, check its history with Gitleaks. Do not assume an old branch is clean.
