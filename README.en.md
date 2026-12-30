# Guaraní Notifier

Open source notifier for new grades in **SIU Guaraní Autogestión**, the student self-service system used by many Argentine universities. Every 20 minutes it signs in with your username, reads academic history and provisional results, and emails you when a grade is new or has changed.

There is no central service: **each student deploys their own copy**. Nobody stores anyone else's password.

[Versión en español](README.md)

Using an AI assistant? Point it at [AGENTS.md](AGENTS.md).

## What it does

1. Signs in to Guaraní 3 with username and password (form `acceso?auth=form`).
2. Reads academic history and, when available, provisional results (grades on records that are not closed yet).
3. Compares that snapshot with the previous run.
4. On the **first run** it stores the baseline and **does not notify**.
5. Later, if something is new or changed, it sends an email.
6. If a grade already reported from provisional results later appears in academic history with the same grade and result, it does not send another email; if the grade or result changed, it reports an update. A row disappearing from provisional results does not trigger mail.

Parsing is tolerant and the base URL is configurable, so it can target different Guaraní 3 installations, not only UNICEN.

## Get it running in about 5 minutes (GitHub Actions)

This is the main path: you do not need a server.

### 1. The repository must be public

GitHub Actions is free, including a 20-minute cron, on **public** repositories. On a private repo the same cron consumes plan minutes. You can keep it private while developing; make it public for real use.

Secrets (username, password, mail) do **not** go in the code: they are repository secrets. Grade state is not committed either: it lives encrypted in the Actions cache.

### 2. Fork and enable Actions

1. Fork this repository.
2. On the fork: **Settings → Actions → General → Allow all actions**.
3. Open **Actions** and enable the workflows. On a fork, GitHub leaves **scheduled** workflows disabled until you turn them on.
4. In **Settings → Actions → General**, require workflow approval for outside collaborators (**Require approval for all external contributors**). That way a fork pull request cannot immediately run a workflow that restores the cache.

### 3. Add the secrets

On the fork: **Settings → Secrets and variables → Actions → New repository secret**.

| Secret | Required | Value |
| --- | --- | --- |
| `GUARANI_BASE_URL` | Yes | Your faculty Autogestión URL, no trailing slash. UNICEN examples: `https://guarani.unicen.edu.ar/autogestion/exactas`, `.../arte`, `.../economicas`, `.../humanas`, `.../ingenieria` |
| `GUARANI_USER` | Yes | Your Guaraní username (usually national ID without dots) |
| `GUARANI_PASSWORD` | Yes | Your Guaraní password |
| `MAIL_TO` | Yes | Inbox that should receive alerts |
| `MAIL_FROM` | Yes | Sender. For Gmail, the same address as `SMTP_USERNAME`. For Resend, a verified sender |
| `MAIL_PROVIDER` | Yes | `smtp` or `resend` |
| `SMTP_HOST` | If SMTP | `smtp.gmail.com` |
| `SMTP_PORT` | If SMTP | `587` |
| `SMTP_USERNAME` | If SMTP | Your Gmail address |
| `SMTP_PASSWORD` | If SMTP | Gmail **app password**, not the account password |
| `SMTP_STARTTLS` | No | `true` (default) |
| `RESEND_API_KEY` | If Resend | API key from [Resend](https://resend.com) |
| `STATE_ENCRYPTION_KEY` | No | Optional key used to encrypt saved state. If unset, the key is derived from `GUARANI_USER` and `GUARANI_PASSWORD` |

Optional **variables** (not secrets) on the same screen:

| Variable | Default | Purpose |
| --- | --- | --- |
| `CHECK_WINDOW_ENABLED` | `false` | If `true`, only checks inside the time window |
| `CHECK_WINDOW_DAYS` | `MON,TUE,WED,THU,FRI` | Enabled days |
| `CHECK_WINDOW_START` | `08:00` | Window start |
| `CHECK_WINDOW_END` | `22:00` | Window end |
| `CHECK_WINDOW_ZONE` | `America/Argentina/Buenos_Aires` | Time zone |
| `INCLUDE_PROVISIONAL` | `true` | Also read provisional results |

### 4. Mail: Gmail or Resend

**Gmail (SMTP)**

1. Enable 2-Step Verification on the Google account.
2. Open [App passwords](https://myaccount.google.com/apppasswords).
3. Create a password for “Mail” and store it in `SMTP_PASSWORD`.
4. Set `MAIL_PROVIDER=smtp`, `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`.

**Resend (HTTP API, free plan)**

1. Create an account at [resend.com](https://resend.com).
2. Verify a domain or use the test sender Resend provides.
3. Create an API key and store it in `RESEND_API_KEY`.
4. Set `MAIL_PROVIDER=resend` and `MAIL_FROM` to the verified sender.

### 5. Manual test run

1. Go to **Actions → Revisar notas → Run workflow**.
2. To check mail without touching saved state, enable **send_test_email** and run the workflow. A short test message should arrive at `MAIL_TO`.
3. Then run the workflow again **without** that option. The first successful run stores the baseline and does not send mail.
4. Check the logs: they must not contain username, password, email address, or grades.

After that, the workflow runs on the `7,27,47 * * * *` cron.

## GitHub caveats

- **Scheduled crons are delayed.** GitHub does not guarantee the exact minute. Under high load it may delay runs substantially or drop them. The cron `7,27,47 * * * *` avoids the load peak at the start of each hour. Grades are not lost: the next run compares against the last saved state. For a reliable interval, use Docker.
- **After 60 days without repository activity, GitHub disables scheduled workflows** on public repos. If you stop visiting the repo, the notifier stops.
- **How to turn them back on:** Actions → Revisar notas → **Enable workflow**. A commit, or a change to the workflow `cron` line, also re-enables it.
- On a **fork**, scheduled workflows start disabled and must be enabled by hand.
- **The Actions cache is deleted if it is unused for 7 days.** If that happens, the next run stores the baseline again and does not send mail. A backup artifact is not used: in a public repository any logged-in GitHub user can download Actions artifacts, which would expose grades.
- **Pull request workflows, including those from forks, can restore caches from the base branch.** Saved state is therefore encrypted: without the repository secrets the file cannot be read. Requiring workflow approval for outside collaborators is still recommended.

## About GitHub Actions terms

[GitHub's terms for hosted runners](https://docs.github.com/en/site-policy/github-terms/github-terms-for-additional-products-and-features#actions) ask that they not be used for activity unrelated to producing, testing, deploying, or publishing the software project in the repository. Running this notifier on a cron may fall into that gray area.

The job is light: one login and a couple of pages every 20 minutes. Each person decides whether to use it that way and accepts that risk. If GitHub finds the use outside those terms, it may disable Actions on the repository or, in serious cases, take action on the account.

The recommended alternative is to run it with Docker in loop mode on your own machine, a Raspberry Pi, or a free VM. See [Docker](#docker-your-own-vm-for-example-oracle-always-free).

The notifier signs in only to your own Guaraní account, with your credentials. Follow your university's rules and do not lower the check interval aggressively.

## Docker (your own VM, for example Oracle Always Free)

If you would rather not use Actions:

```bash
docker run -d --name guarani-notifier \
  --restart unless-stopped \
  -v guarani-notifier-data:/data \
  -e GUARANI_BASE_URL="https://guarani.unicen.edu.ar/autogestion/exactas" \
  -e GUARANI_USER="your-username" \
  -e GUARANI_PASSWORD="your-password" \
  -e MAIL_TO="you@mail.com" \
  -e MAIL_FROM="you@mail.com" \
  -e MAIL_PROVIDER="smtp" \
  -e SMTP_HOST="smtp.gmail.com" \
  -e SMTP_PORT="587" \
  -e SMTP_USERNAME="you@mail.com" \
  -e SMTP_PASSWORD="app-password" \
  ghcr.io/lautarogarciap/guarani-notifier:latest
```

The container runs in `loop` mode every 20 minutes and stores **encrypted** state on the `/data` volume.

For a single run:

```bash
docker run --rm -v guarani-notifier-data:/data --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest once
```

To send a test email without touching saved state:

```bash
docker run --rm --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest test-mail
```

The image is published to GitHub Container Registry on pushes to `main` and on `v*` tags. If you fork the repo and publish your own image, GHCR creates the package as **private**: make it public in the package settings so it can be pulled without logging in.

## Local use

Requirements: Java 21 and Maven.

```bash
cp .env.example .env
# edit .env
set -a && source .env && set +a
mvn -q package
java -jar target/guarani-notifier.jar once
```

Test email, without contacting Guaraní or changing saved state:

```bash
java -jar target/guarani-notifier.jar test-mail
```

Loop mode (same as Docker):

```bash
java -jar target/guarani-notifier.jar loop
```

## How it talks to Guaraní

Guaraní 3 Autogestión does not return fully assembled HTML: each block (pagelet) travels as JSON inside `kernel.renderer.on_arrival(...)`. Login is a POST of `usuario` and `password` to `acceso?auth=form`. Academic history is read from `historia_academica` (by-subject view, full-history filters).

The client:

- sends an identifiable User-Agent (`GuaraniNotifier/1.0`);
- issues requests **in series**, never in parallel;
- on login or network failure, applies **exponential backoff** (10 min, 20, 40, … up to 6 h) and stores that state so the next run does not hammer the faculty server;
- can be limited to a day/hour window.

It does not use SIU's institutional REST API: that API is not meant for students.

## Privacy and security

- Username and password live only in **your** repository secrets, environment variables, or VM. There is no shared backend.
- State (grades already seen, and backoff) is stored **encrypted** (AES-256-GCM) only in the Actions cache, or on a Docker volume if you run the image. **It is not committed** and **it is not uploaded as an artifact**: in a public repository any logged-in GitHub user can download Actions artifacts, which would leak grades.
- The Actions cache **is** readable by pull request workflows, including those from forks: they can restore caches from the base branch. The encrypted file is useless without a secret that those pull requests do not receive. The key is derived from `GUARANI_USER` and `GUARANI_PASSWORD`, or from the optional `STATE_ENCRYPTION_KEY` secret when it is set.
- If the file cannot be decrypted (legacy plaintext, a changed password, or a different key), it is discarded and the run stores the baseline again **without notifying**. The same happens if the cache expires (GitHub deletes it after 7 days without use).
- Require workflow approval for outside collaborators: **Settings → Actions → General**.
- Logs do not print secrets or personal data: only counts and the run outcome.
- The email does include subject, grade, and result: it is sent only to `MAIL_TO`.
- Use a Gmail app password or a Resend API key. Do not use your mailbox password.
- If your faculty requires reCAPTCHA or SAML/Google login (no username/password form), this notifier cannot sign in on its own.
- If your user has more than one profile, set **Alumno** as the default profile in Guaraní.
- This is not an official SIU or university system. Always confirm the grade in Guaraní.

## Known limitations

- Form login only. SAML, Google, and other SSO flows are out of scope.
- Some installations rename operations or customize HTML. The parser is tolerant, but a tweak may be needed.
- Academic history shows **closed** records. Provisional results cover grades loaded before close, if your faculty publishes that report.
- GitHub may delay or skip scheduled runs.

## Development

```bash
mvn test
```

Tests use HTML fixtures: the real UNICEN login page (no personal data) plus academic-history / provisional-result pages built from the Guaraní 3 structure.

## License

MIT. See [LICENSE](LICENSE).
