package ar.guaraninotifier.state;

import ar.guaraninotifier.config.AppConfig;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

/**
 * Cifrado autenticado del estado en disco.
 *
 * <p>AES-256-GCM con nonce aleatorio. La clave de 256 bits se deriva con
 * PBKDF2-HMAC-SHA256: si existe {@code STATE_ENCRYPTION_KEY}, esa es la
 * entrada; si no, se usa {@code GUARANI_USER} y {@code GUARANI_PASSWORD}.
 * La sal también es aleatoria y viaja en el archivo, así que no hace falta
 * configurar nada nuevo para que el cache deje de ser legible.
 */
public final class StateEncryptor {

    static final byte[] MAGIC = {'G', 'E', 'N', 'C', '1'};
    static final int SALT_LENGTH = 16;
    static final int IV_LENGTH = 12;
    static final int TAG_BITS = 128;
    static final int KEY_BITS = 256;
    static final int PBKDF2_ITERATIONS = 600_000;
    static final int HEADER_LENGTH = MAGIC.length + SALT_LENGTH + IV_LENGTH;

    private final char[] secret;
    private final SecureRandom random = new SecureRandom();

    private StateEncryptor(char[] secret) {
        this.secret = secret;
    }

    public static StateEncryptor from(AppConfig config) {
        String dedicated = config.stateEncryptionKey();
        if (dedicated != null && !dedicated.isBlank()) {
            return fromSecret(dedicated);
        }
        return fromGuaraniCredentials(config.guaraniUser(), config.guaraniPassword());
    }

    public static StateEncryptor fromGuaraniCredentials(String user, String password) {
        String safeUser = user == null ? "" : user;
        String safePassword = password == null ? "" : password;
        return fromSecret(safeUser + "\0" + safePassword);
    }

    public static StateEncryptor fromSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Falta material para derivar la clave del estado.");
        }
        return new StateEncryptor(secret.toCharArray());
    }

    public boolean looksEncrypted(byte[] blob) {
        if (blob == null || blob.length < MAGIC.length) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (blob[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    public byte[] encrypt(byte[] plaintext) {
        byte[] salt = new byte[SALT_LENGTH];
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(salt);
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(salt), new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(MAGIC);
            byte[] ciphertext = cipher.doFinal(plaintext);
            byte[] out = new byte[HEADER_LENGTH + ciphertext.length];
            System.arraycopy(MAGIC, 0, out, 0, MAGIC.length);
            System.arraycopy(salt, 0, out, MAGIC.length, SALT_LENGTH);
            System.arraycopy(iv, 0, out, MAGIC.length + SALT_LENGTH, IV_LENGTH);
            System.arraycopy(ciphertext, 0, out, HEADER_LENGTH, ciphertext.length);
            return out;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo cifrar el estado.", ex);
        }
    }

    public byte[] decrypt(byte[] blob) throws GeneralSecurityException {
        if (!looksEncrypted(blob) || blob.length < HEADER_LENGTH + (TAG_BITS / 8)) {
            throw new GeneralSecurityException("El estado no tiene el formato cifrado esperado.");
        }
        byte[] salt = Arrays.copyOfRange(blob, MAGIC.length, MAGIC.length + SALT_LENGTH);
        byte[] iv = Arrays.copyOfRange(blob, MAGIC.length + SALT_LENGTH, HEADER_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(blob, HEADER_LENGTH, blob.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(salt), new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(MAGIC);
        return cipher.doFinal(ciphertext);
    }

    private SecretKeySpec deriveKey(byte[] salt) throws GeneralSecurityException {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(secret, salt, PBKDF2_ITERATIONS, KEY_BITS);
        byte[] encoded = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(encoded, "AES");
    }
}
