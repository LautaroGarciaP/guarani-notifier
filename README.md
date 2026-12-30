# Guaraní Notifier

Notificador open source de notas nuevas en **SIU Guaraní Autogestión**, el sistema que usan muchas universidades argentinas. Cada 20 minutos inicia sesión con tu usuario, lee la historia académica y la actuación provisoria, y si aparece una nota nueva o cambia una existente te manda un mail.

No hay un servicio central: **cada alumno despliega su propia copia**. Nadie guarda la contraseña de otra persona.

[English version](README.en.md)

¿Usás un asistente de IA? Mostrale [AGENTS.md](AGENTS.md).

## Qué hace

1. Entra a Guaraní 3 con usuario y contraseña (formulario `acceso?auth=form`).
2. Lee la historia académica y, si está disponible, la actuación provisoria (notas en actas todavía no cerradas).
3. Compara con el estado de la corrida anterior.
4. En la **primera corrida** guarda la línea base y **no notifica**.
5. Si después aparece algo nuevo o cambiado, manda un mail.
6. Si una nota ya avisada en actuación provisoria pasa a historia académica con la misma nota y resultado, no manda otro mail; si cambió, avisa la actualización. Que desaparezca de provisoria tampoco genera mail.

El parseo es tolerante: la URL base es configurable, así que sirve para distintas facultades e instalaciones de Guaraní 3, no solo UNICEN.

## Puesta en marcha en unos 5 minutos (GitHub Actions)

Este es el camino principal: no hace falta un servidor.

### 1. El repo tiene que ser público

GitHub Actions es gratis, con un cron cada 20 minutos, en repositorios **públicos**. En un repo privado el mismo cron consume minutos de tu plan. Mientras desarrollás podés dejarlo privado; para usarlo en serio, hacelo público.

Los secretos (usuario, contraseña, mail) **no** van al código: se cargan como secrets del repo. El estado con tus notas tampoco se commitea: vive cifrado en el cache de Actions.

### 2. Fork y Actions

1. Hacé fork de este repositorio.
2. En el fork: **Settings → Actions → General → Allow all actions**.
3. En **Actions**, habilitá los workflows. En un fork, GitHub deja **apagados** los workflows programados hasta que los actives.
4. En **Settings → Actions → General**, activá la aprobación obligatoria de workflows para colaboradores externos (**Require approval for all outside collaborators** / **Require approval for all external contributors**). Así un PR de un fork no corre solo un workflow que intente restaurar el cache.

### 3. Cargá los secrets

En el fork: **Settings → Secrets and variables → Actions → New repository secret**.

| Secret | Obligatorio | Qué poner |
| --- | --- | --- |
| `GUARANI_BASE_URL` | Sí | URL de Autogestión de tu facultad, sin barra final. Ejemplos UNICEN: `https://guarani.unicen.edu.ar/autogestion/exactas`, `.../arte`, `.../economicas`, `.../humanas`, `.../ingenieria` |
| `GUARANI_USER` | Sí | Tu usuario de Guaraní (casi siempre el DNI sin puntos) |
| `GUARANI_PASSWORD` | Sí | Tu contraseña de Guaraní |
| `MAIL_TO` | Sí | Casilla donde querés recibir el aviso |
| `MAIL_FROM` | Sí | Remitente. En Gmail, la misma casilla que `SMTP_USERNAME`. En Resend, un remitente verificado |
| `MAIL_PROVIDER` | Sí | `smtp` o `resend` |
| `SMTP_HOST` | Si SMTP | `smtp.gmail.com` |
| `SMTP_PORT` | Si SMTP | `587` |
| `SMTP_USERNAME` | Si SMTP | Tu mail de Gmail |
| `SMTP_PASSWORD` | Si SMTP | Contraseña de aplicación de Gmail, **no** la de la cuenta |
| `SMTP_STARTTLS` | No | `true` (valor por defecto) |
| `RESEND_API_KEY` | Si Resend | API key de [Resend](https://resend.com) |
| `STATE_ENCRYPTION_KEY` | No | Clave propia para cifrar el estado. Si no está, se deriva de `GUARANI_USER` y `GUARANI_PASSWORD` |

Opcional, como **variables** (no secrets) en la misma pantalla:

| Variable | Default | Qué hace |
| --- | --- | --- |
| `CHECK_WINDOW_ENABLED` | `false` | Si es `true`, solo consulta en la ventana horaria |
| `CHECK_WINDOW_DAYS` | `MON,TUE,WED,THU,FRI` | Días habilitados |
| `CHECK_WINDOW_START` | `08:00` | Hora de inicio |
| `CHECK_WINDOW_END` | `22:00` | Hora de fin |
| `CHECK_WINDOW_ZONE` | `America/Argentina/Buenos_Aires` | Zona horaria |
| `INCLUDE_PROVISIONAL` | `true` | También lee actuación provisoria |

### 4. Mail: Gmail o Resend

**Gmail (SMTP)**

1. Activá la verificación en 2 pasos en tu cuenta Google.
2. Entrá a [Contraseñas de aplicaciones](https://myaccount.google.com/apppasswords).
3. Creá una contraseña para “Correo” y pegala en `SMTP_PASSWORD`.
4. `MAIL_PROVIDER=smtp`, `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`.

**Resend (API HTTP, plan gratis)**

1. Creá una cuenta en [resend.com](https://resend.com).
2. Verificá un dominio o usá el remitente de prueba que te da Resend.
3. Creá una API key y cargala en `RESEND_API_KEY`.
4. `MAIL_PROVIDER=resend` y `MAIL_FROM` con el remitente verificado.

### 5. Corrida manual de prueba

1. Andá a **Actions → Revisar notas → Run workflow**.
2. Para comprobar el mail sin tocar el estado, marcá **send_test_email** y ejecutá el workflow. Tiene que llegar un mail corto de prueba a `MAIL_TO`.
3. Después corré el workflow otra vez **sin** esa opción. La primera corrida exitosa guarda la línea base y no manda mail.
4. Revisá los logs: no tienen que aparecer usuario, contraseña, mail ni notas.

Después de eso, el workflow corre solo con el cron `7,27,47 * * * *`.

## Cosas de GitHub que conviene saber

- **Los crons se atrasan.** GitHub no garantiza el minuto exacto. Con mucha carga puede atrasar mucho las corridas o descartarlas. El cron `7,27,47 * * * *` evita el pico del inicio de cada hora. Las notas no se pierden: la próxima corrida compara contra el último estado guardado. Para un intervalo confiable conviene Docker.
- **A los 60 días sin actividad, GitHub apaga los workflows programados** en repos públicos. Si dejás de entrar, el notificador se detiene.
- **Cómo reactivarlos:** Actions → Revisar notas → **Enable workflow**. También podés hacer un commit, o cambiar la línea `cron` del workflow.
- En un **fork**, los workflows programados empiezan deshabilitados: hay que activarlos a mano.
- **El cache de Actions se borra si no se usa durante 7 días.** Si eso pasa, la próxima corrida vuelve a guardar la línea base y no manda mail. No se usa un artefacto de respaldo: en un repo público cualquier usuario logueado de GitHub puede descargar los artefactos, y eso expondría las notas.
- **Los workflows de un pull request, incluso desde un fork, pueden restaurar el cache de la rama base.** Por eso el estado se guarda cifrado: sin los secrets del repo el archivo no se puede leer. Igual conviene exigir aprobación de workflows para colaboradores externos.

## Sobre los términos de GitHub Actions

Los [términos de GitHub para runners hospedados](https://docs.github.com/en/site-policy/github-terms/github-terms-for-additional-products-and-features#actions) piden no usarlos para actividades ajenas a producir, testear, desplegar o publicar el proyecto de software del repositorio. Correr este notificador por cron puede caer en esa zona gris.

El job es liviano: un login y un par de páginas cada 20 minutos. Cada persona decide si lo usa así y asume ese riesgo. Si GitHub considera que el uso no encaja en esos términos, puede deshabilitar Actions en el repositorio o, en casos graves, tomar medidas sobre la cuenta.

La alternativa recomendada es correrlo con Docker en modo loop en una máquina propia, una Raspberry Pi o una VM gratuita. Ver [Docker](#docker-vm-propia-por-ejemplo-oracle-always-free).

El notificador entra solo a tu propia cuenta de Guaraní, con tus credenciales. Respetá las normas de tu universidad y no bajes el intervalo de consulta de forma agresiva.

## Docker (VM propia, por ejemplo Oracle Always Free)

Si preferís no usar Actions:

```bash
docker run -d --name guarani-notifier \
  --restart unless-stopped \
  -v guarani-notifier-data:/data \
  -e GUARANI_BASE_URL="https://guarani.unicen.edu.ar/autogestion/exactas" \
  -e GUARANI_USER="tu-usuario" \
  -e GUARANI_PASSWORD="tu-clave" \
  -e MAIL_TO="tu@mail.com" \
  -e MAIL_FROM="tu@mail.com" \
  -e MAIL_PROVIDER="smtp" \
  -e SMTP_HOST="smtp.gmail.com" \
  -e SMTP_PORT="587" \
  -e SMTP_USERNAME="tu@mail.com" \
  -e SMTP_PASSWORD="contraseña-de-aplicacion" \
  ghcr.io/lautarogarciap/guarani-notifier:latest
```

El contenedor corre en modo `loop` cada 20 minutos y guarda el estado **cifrado** en el volumen `/data`.

Para una sola corrida:

```bash
docker run --rm -v guarani-notifier-data:/data --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest once
```

Para mandar un mail de prueba sin tocar el estado:

```bash
docker run --rm --env-file .env \
  ghcr.io/lautarogarciap/guarani-notifier:latest test-mail
```

La imagen se publica en GitHub Container Registry cuando hay push a `main` o un tag `v*`. Si hacés fork y publicás tu propia imagen, GHCR la crea como **privada**: hay que pasarla a pública desde la configuración del paquete para poder bajarla sin login.

## Uso local

Requisitos: Java 21 y Maven.

```bash
cp .env.example .env
# editá .env
set -a && source .env && set +a
mvn -q package
java -jar target/guarani-notifier.jar once
```

Mail de prueba, sin consultar Guaraní ni modificar el estado:

```bash
java -jar target/guarani-notifier.jar test-mail
```

Modo loop (como en Docker):

```bash
java -jar target/guarani-notifier.jar loop
```

## Cómo consulta a Guaraní

Guaraní 3 Autogestión no entrega el HTML ya armado: cada bloque (pagelet) viaja en JSON dentro de `kernel.renderer.on_arrival(...)`. El login es un POST con `usuario` y `password` a `acceso?auth=form`. La historia académica se lee de `historia_academica` (vista por materia, con los filtros de la consulta completa).

El cliente:

- usa un User-Agent identificable (`GuaraniNotifier/1.0`);
- hace los pedidos **en serie**, nunca en paralelo;
- si falla el login o la red, aplica **backoff exponencial** (10 min, 20, 40, … hasta 6 h) y guarda ese estado para no insistir en la corrida siguiente;
- puede limitarse a una ventana de días y horas.

No usa la API REST institucional de SIU: esa API no está pensada para el alumno.

## Privacidad y seguridad

- El usuario y la contraseña viven solo en secrets de **tu** repo, en variables de entorno o en tu VM. No hay backend compartido.
- El estado (notas ya vistas y backoff) se guarda **cifrado** (AES-256-GCM) solo en el cache de Actions, o en un volumen Docker si corrés la imagen. **No se commitea** y **no se sube como artefacto**: en un repositorio público los artefactos de Actions los puede descargar cualquier usuario logueado de GitHub, y eso filtraría las notas.
- El cache de Actions **sí** es accesible para los workflows de un pull request, también si el PR viene de un fork: pueden restaurar el cache de la rama base. El archivo cifrado no sirve sin un secreto que esos PR no reciben. La clave se deriva de `GUARANI_USER` y `GUARANI_PASSWORD`, o de `STATE_ENCRYPTION_KEY` si cargaste ese secret opcional.
- Si el archivo no se puede descifrar (formato anterior en texto plano, contraseña cambiada u otra clave), se descarta y la corrida vuelve a guardar la línea base **sin notificar**. Lo mismo pasa si el cache expira (GitHub lo borra a los 7 días sin uso).
- Activá la aprobación obligatoria de workflows para colaboradores externos: **Settings → Actions → General**.
- Los logs no imprimen secretos ni datos personales: solo conteos y el resultado de la corrida.
- El mail sí incluye materia, nota y resultado: llega solo a `MAIL_TO`.
- Usá una contraseña de aplicación de Gmail o una API key de Resend. No uses la contraseña de tu cuenta de correo.
- Si tu facultad exige reCAPTCHA o login SAML/Google (sin formulario de usuario y clave), este notificador no puede entrar solo.
- Activá el perfil **Alumno** como perfil por defecto en Guaraní si tu usuario tiene más de uno.
- Esto no es un sistema oficial de SIU ni de tu universidad. Revisá siempre la nota en Guaraní.

## Limitaciones conocidas

- Solo login por formulario. SAML, Google u otros SSO quedan afuera.
- Algunas instalaciones cambian nombres de operaciones o personalizan el HTML. El parser es tolerante, pero puede hacer falta un ajuste.
- La historia académica muestra actas **cerradas**. La actuación provisoria cubre notas cargadas antes del cierre, si tu facultad publica ese reporte.
- GitHub puede atrasar o saltear corridas programadas.

## Desarrollo

```bash
mvn test
```

Los tests usan fixtures HTML: la pantalla de login real de UNICEN (sin datos personales) y páginas de historia / actuación provisoria armadas con la estructura de Guaraní 3.

## Licencia

MIT. Ver [LICENSE](LICENSE).
