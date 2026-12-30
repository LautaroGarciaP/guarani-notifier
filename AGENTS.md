# AGENTS.md

Agents must reply to the user in the user's language. This file stays in English.

Guaraní Notifier is a self-hosted Java 21 CLI. Each student runs their own copy. It signs in to SIU Guaraní Autogestión, reads academic history and provisional results, compares them with encrypted saved state, and emails the student when a grade is new or changed.

## Part 1 — Working on this repository

### Package map

| Package | Role |
| --- | --- |
| `config` | Reads environment variables into `AppConfig` |
| `guarani` | HTTP login, pagelets, history and provisional parsers |
| `model` | Records, snapshot diff, provisional-to-history matching |
| `notify` | SMTP, Resend, change mail, test mail |
| `run` | One check: window, backoff, fetch, diff, mail, save |
| `schedule` | `BackoffPolicy` and `CheckWindow` |
| `state` | Encrypted `state.json` via `StateStore` and `StateEncryptor` |

Entry point: `ar.guaraninotifier.Main`. Modes: `once` (default), `loop`, `test-mail`.

### One check run

1. Load and decrypt state from `STATE_PATH` (default `.guarani-notifier/state.json`).
2. Skip if `CHECK_WINDOW_ENABLED=true` and the current time is outside the window.
3. Skip if backoff is active (`Hay un backoff activo por fallos anteriores; se omite esta corrida.`).
4. Sign in at `{GUARANI_BASE_URL}/acceso`, then GET `historia_academica` and, if `INCLUDE_PROVISIONAL` is true, `actuacion_provisoria`.
5. First successful run: save the baseline, do not email. Log: `Primera corrida: se guardó la línea base con N registro(s), sin enviar mail.`
6. Later runs: email only new or changed rows. A history row that matches a previously seen provisional row with the same normalized grade and result is not mailed again. If the grade or result changed, mail an update that includes the provisional value.
7. On failure: persist backoff and log `La corrida falló. Fallos consecutivos: N. Próximo intento después de ...`

`test-mail` sends mail only. It does not contact Guaraní or touch state. Success log: `Se envió un mail de prueba. No se consultó Guaraní ni se modificó el estado.`

### Build, test, run

```bash
mvn test
mvn -q package
```

CI runs `mvn -B verify`.

Local run (Java 21 and Maven):

```bash
cp .env.example .env
# edit .env
set -a && source .env && set +a
mvn -q package
java -jar target/guarani-notifier.jar once
java -jar target/guarani-notifier.jar test-mail
java -jar target/guarani-notifier.jar loop
```

Docker image used in the README: `ghcr.io/lautarogarciap/guarani-notifier:latest`. The container default command is `loop`, state lives on `/data`, default interval is 20 minutes (`LOOP_INTERVAL_MINUTES`).

```bash
docker run --rm -v guarani-notifier-data:/data --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest once
docker run --rm --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest test-mail
```

### Conventions

- Java 21, Maven, no new dependencies unless the change cannot be done with the JDK or libraries already in `pom.xml`.
- Tests live under `src/test`. HTML fixtures live under `src/test/resources/fixtures`. Use synthetic HTML. Never add a real page that contains a student's grades, username, or other personal data.
- Logs may include counts and outcomes only. Never log username, password, email address, or grades.
- Another Guaraní 3 Autogestión instance usually needs only a different `GUARANI_BASE_URL` (no trailing slash). The client resolves `acceso`, `historia_academica`, and `actuacion_provisoria` against that base. If a faculty customizes HTML, adjust the parsers in `guarani` and add a fixture. Form login only: SAML, Google, and mandatory reCAPTCHA are out of scope.
- Keep Actions pinned to full commit SHAs with a version comment. Keep workflow `permissions` minimal. Do not add `pull_request_target`.

### Hard security rules

- Never commit credentials, `.env`, or state files. `.env` and `.guarani-notifier/` are gitignored.
- Never log username, password, mail, or grades.
- State on disk is always encrypted (AES-256-GCM). Do not write plaintext `state.json`.
- Do not upload state as an Actions artifact. In a public repository, artifacts are downloadable.
- Pull request workflows can restore the base-branch cache. Encryption is what keeps grades unreadable without repository secrets.

### Behavior that must not break

- The first successful run stores the baseline and sends no grade email.
- A grade that moves from provisional results to academic history is not mailed twice when grade and result are unchanged.
- A provisional row disappearing does not send mail.
- Failed login or network errors use exponential backoff (10 min, 20, 40, … up to 6 h), stored in state.
- When `CHECK_WINDOW_ENABLED=true`, checks run only on the configured days and hours (`CHECK_WINDOW_ZONE`, default `America/Argentina/Buenos_Aires`).

## Part 2 — Configuring the notifier for a student

Reply in the user's language. Configure only that student's own Guaraní account.

### Ask the student

1. University / faculty, and the Autogestión base URL.
2. Mail provider: Gmail with an app password, or Resend.
3. Destination address (`MAIL_TO`).
4. Whether they want a check window (`CHECK_WINDOW_*`).

### Find `GUARANI_BASE_URL`

The client uses the base as a prefix: `{GUARANI_BASE_URL}/acceso`, `{GUARANI_BASE_URL}/historia_academica`, `{GUARANI_BASE_URL}/actuacion_provisoria`.

Ask the student to open their faculty Autogestión login page and copy the URL up to, but not including, `/acceso` (or any later path). No trailing slash.

UNICEN examples from the README:

- `https://guarani.unicen.edu.ar/autogestion/exactas`
- `https://guarani.unicen.edu.ar/autogestion/arte`
- `https://guarani.unicen.edu.ar/autogestion/economicas`
- `https://guarani.unicen.edu.ar/autogestion/humanas`
- `https://guarani.unicen.edu.ar/autogestion/ingenieria`

Other universities use their own host and path. Do not guess; use the URL the student actually opens.

### Fork and enable Actions

This repository is not a GitHub template. The student forks `LautaroGarciaP/guarani-notifier`.

1. Make the fork public if they want free Actions minutes for the 20-minute cron.
2. On the fork: **Settings → Actions → General → Allow all actions**.
3. Open **Actions** and enable workflows. On a fork, scheduled workflows start disabled.
4. Enable **Revisar notas**.
5. Recommend **Settings → Actions → General**: require approval for outside collaborators / all external contributors.

### Secrets and variables

The agent must **never** ask the user to paste passwords, app passwords, or API keys into the chat. The student enters them on the fork: **Settings → Secrets and variables → Actions**, or in their own terminal with interactive `gh secret set NAME` (and `gh variable set NAME` for variables). Do not pass secret values on the command line.

Secrets read by `.github/workflows/check.yml`:

| Name | Required | Notes |
| --- | --- | --- |
| `GUARANI_BASE_URL` | Yes, except `send_test_email` | Autogestión base URL, no trailing slash |
| `GUARANI_USER` | Yes, except `send_test_email` | Guaraní username |
| `GUARANI_PASSWORD` | Yes, except `send_test_email` | Guaraní password |
| `MAIL_TO` | Yes | Destination inbox |
| `MAIL_FROM` | Yes in the README | If empty, the app uses `MAIL_TO` |
| `MAIL_PROVIDER` | Yes | `smtp` or `resend` |
| `SMTP_HOST` | If SMTP | Default in the app: `smtp.gmail.com` |
| `SMTP_PORT` | If SMTP | Default in the app: `587` |
| `SMTP_USERNAME` | If SMTP | Gmail address |
| `SMTP_PASSWORD` | If SMTP | Gmail **app password**, not the account password |
| `SMTP_STARTTLS` | No | Default `true` |
| `RESEND_API_KEY` | If Resend | Resend API key |
| `STATE_ENCRYPTION_KEY` | No | If set, used to encrypt state instead of deriving the key from `GUARANI_USER` and `GUARANI_PASSWORD` |

Repository variables (not secrets), all optional:

| Name | Default |
| --- | --- |
| `CHECK_WINDOW_ENABLED` | `false` |
| `CHECK_WINDOW_DAYS` | `MON,TUE,WED,THU,FRI` |
| `CHECK_WINDOW_START` | `08:00` |
| `CHECK_WINDOW_END` | `22:00` |
| `CHECK_WINDOW_ZONE` | `America/Argentina/Buenos_Aires` |
| `INCLUDE_PROVISIONAL` | `true` |

The workflow sets `STATE_PATH` to `.guarani-notifier/state.json`. That is not a user secret.

Gmail: 2-step verification on, then an app password for Mail. Resend: verified sender and API key.

### Verify

1. **Actions → Revisar notas → Run workflow**, enable `send_test_email`.
2. Confirm the test message arrives at `MAIL_TO`. Success log: `Se envió un mail de prueba. No se consultó Guaraní ni se modificó el estado.`
3. Run **Revisar notas** again **without** `send_test_email`.
4. First successful check log: `Sesión iniciada en Guaraní.`, `Historia académica leída: N filas`, and `Primera corrida: se guardó la línea base con N registro(s), sin enviar mail.`
5. Logs must not contain username, password, email address, or grades.

After that, the workflow runs on cron `7,27,47 * * * *`. GitHub may delay scheduled runs.

### Troubleshooting

| Symptom | Cause | What to do |
| --- | --- | --- |
| Login failed, or later runs skip | Wrong credentials, login form not accepted, or backoff after a failure | Check `GUARANI_USER` / `GUARANI_PASSWORD` / `GUARANI_BASE_URL`. Failed runs log `La corrida falló...`. Later runs may log `Hay un backoff activo por fallos anteriores; se omite esta corrida.` Wait until the next attempt time. Form login only. |
| Unexpected page format | Faculty HTML or operation names differ, or the base URL is wrong | Confirm the URL is the Autogestión prefix. History failure: `La página de historia académica no tiene el formato esperado.` Provisional read can fail without aborting history: `No se pudo leer la actuación provisoria; se continúa solo con la historia académica.` |
| Test mail or grade mail does not arrive | Gmail account password instead of app password, 2FA not enabled, Resend key/sender wrong, message in spam | Use a Gmail app password. Check spam. Confirm `MAIL_PROVIDER`, `MAIL_TO`, and the SMTP or Resend secrets. `test-mail` failure log: `No se pudo enviar el mail de prueba.` |
| Cron does not run, or runs late | GitHub delays scheduled workflows, and under high load may delay them substantially or drop them; public repos disable schedules after 60 days without activity; fork schedules start disabled | This is known GitHub behavior. Re-enable **Revisar notas**. A commit or a `cron` edit also re-enables it. Grades are not lost: the next run compares against the last saved state. For a reliable interval, use Docker. |
| Baseline saved again, no mail | Actions cache unused for 7 days, or state could not be decrypted | Expected: the next run stores a new baseline and does not notify. Decrypt failure log: `No se pudo descifrar el estado guardado (formato anterior o clave distinta); se descarta y se restablece la línea base.` |
| After changing the Guaraní password, baseline is rebuilt | Default encryption key is derived from `GUARANI_USER` and `GUARANI_PASSWORD` | Expected without `STATE_ENCRYPTION_KEY`. Set that optional secret if password changes should keep the previous state. |

### GitHub Actions terms and Docker

Read the README section [Sobre los términos de GitHub Actions](README.md#sobre-los-términos-de-github-actions) / [About GitHub Actions terms](README.en.md#about-github-actions-terms). Running the notifier on hosted runners may fall outside GitHub's terms for activity unrelated to producing, testing, deploying, or publishing the repository's software. The recommended alternative is Docker in loop mode on the student's own machine, a Raspberry Pi, or a free VM: [Docker](README.md#docker-vm-propia-por-ejemplo-oracle-always-free) / [Docker](README.en.md#docker-your-own-vm-for-example-oracle-always-free).

### What an agent must not do

- Do not lower the check interval aggressively. Actions cron is `7,27,47 * * * *`. Loop mode rejects `LOOP_INTERVAL_MINUTES` below 5; the default is 20.
- Do not configure the notifier for someone else's Guaraní account.
- Do not store, paste, or forward credentials.
