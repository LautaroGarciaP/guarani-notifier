package ar.guaraninotifier.config;

import java.net.URI;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class AppConfig {

    private final URI guaraniBaseUrl;
    private final String guaraniUser;
    private final String guaraniPassword;
    private final String mailTo;
    private final String mailFrom;
    private final MailProvider mailProvider;
    private final String smtpHost;
    private final int smtpPort;
    private final String smtpUsername;
    private final String smtpPassword;
    private final boolean smtpStartTls;
    private final String resendApiKey;
    private final Path statePath;
    private final String stateEncryptionKey;
    private final boolean checkWindowEnabled;
    private final Set<DayOfWeek> checkWindowDays;
    private final LocalTime checkWindowStart;
    private final LocalTime checkWindowEnd;
    private final ZoneId checkWindowZone;
    private final boolean includeProvisional;
    private final int loopIntervalMinutes;

    private AppConfig(Builder builder) {
        this.guaraniBaseUrl = builder.guaraniBaseUrl;
        this.guaraniUser = builder.guaraniUser;
        this.guaraniPassword = builder.guaraniPassword;
        this.mailTo = builder.mailTo;
        this.mailFrom = builder.mailFrom;
        this.mailProvider = builder.mailProvider;
        this.smtpHost = builder.smtpHost;
        this.smtpPort = builder.smtpPort;
        this.smtpUsername = builder.smtpUsername;
        this.smtpPassword = builder.smtpPassword;
        this.smtpStartTls = builder.smtpStartTls;
        this.resendApiKey = builder.resendApiKey;
        this.statePath = builder.statePath;
        this.stateEncryptionKey = builder.stateEncryptionKey;
        this.checkWindowEnabled = builder.checkWindowEnabled;
        this.checkWindowDays = builder.checkWindowDays;
        this.checkWindowStart = builder.checkWindowStart;
        this.checkWindowEnd = builder.checkWindowEnd;
        this.checkWindowZone = builder.checkWindowZone;
        this.includeProvisional = builder.includeProvisional;
        this.loopIntervalMinutes = builder.loopIntervalMinutes;
    }

    public static AppConfig fromEnvironment() {
        return from(System::getenv);
    }

    public static AppConfig from(Function<String, String> env) {
        return from(env, true);
    }

    /**
     * Carga solo la configuración de mail. Sirve para {@code test-mail},
     * que no consulta Guaraní ni toca el estado.
     */
    public static AppConfig fromMailEnvironment() {
        return from(System::getenv, false);
    }

    public static AppConfig fromMail(Function<String, String> env) {
        return from(env, false);
    }

    private static AppConfig from(Function<String, String> env, boolean requireGuarani) {
        Builder builder = new Builder();
        if (requireGuarani) {
            builder.guaraniBaseUrl = URI.create(required(env, "GUARANI_BASE_URL"));
            builder.guaraniUser = required(env, "GUARANI_USER");
            builder.guaraniPassword = required(env, "GUARANI_PASSWORD");
        } else {
            builder.guaraniBaseUrl = URI.create("https://example.invalid");
            builder.guaraniUser = "";
            builder.guaraniPassword = "";
        }
        builder.mailTo = required(env, "MAIL_TO");
        builder.mailFrom = firstNonBlank(env.apply("MAIL_FROM"), builder.mailTo);
        builder.mailProvider = parseProvider(value(env, "MAIL_PROVIDER", "smtp"));
        builder.smtpHost = value(env, "SMTP_HOST", "smtp.gmail.com");
        builder.smtpPort = Integer.parseInt(value(env, "SMTP_PORT", "587"));
        builder.smtpUsername = value(env, "SMTP_USERNAME", "");
        builder.smtpPassword = value(env, "SMTP_PASSWORD", "");
        builder.smtpStartTls = Boolean.parseBoolean(value(env, "SMTP_STARTTLS", "true"));
        builder.resendApiKey = value(env, "RESEND_API_KEY", "");
        builder.statePath = Path.of(value(env, "STATE_PATH", ".guarani-notifier/state.json"));
        builder.stateEncryptionKey = value(env, "STATE_ENCRYPTION_KEY", "");
        builder.checkWindowEnabled = Boolean.parseBoolean(value(env, "CHECK_WINDOW_ENABLED", "false"));
        builder.checkWindowDays = parseDays(value(env, "CHECK_WINDOW_DAYS", "MON,TUE,WED,THU,FRI"));
        builder.checkWindowStart = LocalTime.parse(value(env, "CHECK_WINDOW_START", "08:00"));
        builder.checkWindowEnd = LocalTime.parse(value(env, "CHECK_WINDOW_END", "22:00"));
        builder.checkWindowZone = ZoneId.of(value(env, "CHECK_WINDOW_ZONE", "America/Argentina/Buenos_Aires"));
        builder.includeProvisional = Boolean.parseBoolean(value(env, "INCLUDE_PROVISIONAL", "true"));
        builder.loopIntervalMinutes = Integer.parseInt(value(env, "LOOP_INTERVAL_MINUTES", "10"));
        builder.validate();
        return new AppConfig(builder);
    }

    public static AppConfig fromMap(Map<String, String> values) {
        return from(values::get);
    }

    public static AppConfig fromMailMap(Map<String, String> values) {
        return fromMail(values::get);
    }

    public URI guaraniBaseUrl() {
        return guaraniBaseUrl;
    }

    public String guaraniUser() {
        return guaraniUser;
    }

    public String guaraniPassword() {
        return guaraniPassword;
    }

    public String mailTo() {
        return mailTo;
    }

    public String mailFrom() {
        return mailFrom;
    }

    public MailProvider mailProvider() {
        return mailProvider;
    }

    public String smtpHost() {
        return smtpHost;
    }

    public int smtpPort() {
        return smtpPort;
    }

    public String smtpUsername() {
        return smtpUsername;
    }

    public String smtpPassword() {
        return smtpPassword;
    }

    public boolean smtpStartTls() {
        return smtpStartTls;
    }

    public String resendApiKey() {
        return resendApiKey;
    }

    public Path statePath() {
        return statePath;
    }

    public String stateEncryptionKey() {
        return stateEncryptionKey;
    }

    public boolean checkWindowEnabled() {
        return checkWindowEnabled;
    }

    public Set<DayOfWeek> checkWindowDays() {
        return checkWindowDays;
    }

    public LocalTime checkWindowStart() {
        return checkWindowStart;
    }

    public LocalTime checkWindowEnd() {
        return checkWindowEnd;
    }

    public ZoneId checkWindowZone() {
        return checkWindowZone;
    }

    public boolean includeProvisional() {
        return includeProvisional;
    }

    public int loopIntervalMinutes() {
        return loopIntervalMinutes;
    }

    private static MailProvider parseProvider(String raw) {
        return MailProvider.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    }

    private static Set<DayOfWeek> parseDays(String raw) {
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .map(AppConfig::parseDay)
                .forEach(days::add);
        return days;
    }

    private static DayOfWeek parseDay(String token) {
        String normalized = token.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "MON", "LUN", "LUNES", "1" -> DayOfWeek.MONDAY;
            case "TUE", "MAR", "MARTES", "2" -> DayOfWeek.TUESDAY;
            case "WED", "MIE", "MIÉ", "MIERCOLES", "MIÉRCOLES", "3" -> DayOfWeek.WEDNESDAY;
            case "THU", "JUE", "JUEVES", "4" -> DayOfWeek.THURSDAY;
            case "FRI", "VIE", "VIERNES", "5" -> DayOfWeek.FRIDAY;
            case "SAT", "SAB", "SÁB", "SABADO", "SÁBADO", "6" -> DayOfWeek.SATURDAY;
            case "SUN", "DOM", "DOMINGO", "7" -> DayOfWeek.SUNDAY;
            default -> DayOfWeek.valueOf(normalized);
        };
    }

    private static String required(Function<String, String> env, String key) {
        String value = env.apply(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Falta la variable " + key + ".");
        }
        return value.trim();
    }

    private static String value(Function<String, String> env, String key, String defaultValue) {
        String value = env.apply(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static final class Builder {
        private URI guaraniBaseUrl;
        private String guaraniUser;
        private String guaraniPassword;
        private String mailTo;
        private String mailFrom;
        private MailProvider mailProvider;
        private String smtpHost;
        private int smtpPort;
        private String smtpUsername;
        private String smtpPassword;
        private boolean smtpStartTls;
        private String resendApiKey;
        private Path statePath;
        private String stateEncryptionKey;
        private boolean checkWindowEnabled;
        private Set<DayOfWeek> checkWindowDays;
        private LocalTime checkWindowStart;
        private LocalTime checkWindowEnd;
        private ZoneId checkWindowZone;
        private boolean includeProvisional;
        private int loopIntervalMinutes;

        private void validate() {
            if (mailProvider == MailProvider.SMTP) {
                if (smtpUsername.isBlank() || smtpPassword.isBlank()) {
                    throw new IllegalArgumentException("SMTP requiere SMTP_USERNAME y SMTP_PASSWORD.");
                }
            } else if (resendApiKey.isBlank()) {
                throw new IllegalArgumentException("Resend requiere RESEND_API_KEY.");
            }
            if (loopIntervalMinutes < 5) {
                throw new IllegalArgumentException("LOOP_INTERVAL_MINUTES no puede ser menor a 5.");
            }
        }
    }
}
