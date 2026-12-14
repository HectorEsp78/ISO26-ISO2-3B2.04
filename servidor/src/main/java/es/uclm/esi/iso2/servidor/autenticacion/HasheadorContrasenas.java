package es.uclm.esi.iso2.servidor.autenticacion;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Calcula y compara los hashes de las contraseñas (DEC-161): PBKDF2-HMAC-SHA256 de {@code javax.crypto},
 * sal de 16 bytes y hash de 256 bits. El número de iteraciones es un parámetro para que las pruebas
 * usen uno pequeño.
 */
public class HasheadorContrasenas {

    public static final int ITERACIONES_POR_DEFECTO = 600_000;
    public static final int BYTES_SAL = 16;
    public static final int BITS_HASH = 256;

    private final int iteraciones;
    private final SecureRandom azar = new SecureRandom();

    public HasheadorContrasenas() {
        this(ITERACIONES_POR_DEFECTO);
    }

    public HasheadorContrasenas(int iteraciones) {
        if (iteraciones < 1) {
            throw new IllegalArgumentException("Las iteraciones deben ser al menos 1");
        }
        this.iteraciones = iteraciones;
    }

    /** Sal nueva de 16 bytes aleatorios. */
    public byte[] nuevaSal() {
        byte[] sal = new byte[BYTES_SAL];
        azar.nextBytes(sal);
        return sal;
    }

    /** Hash de 32 bytes de la contraseña con esa sal; es el mismo cada vez para los mismos datos. */
    public byte[] hash(String contrasena, byte[] sal) {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena.toCharArray(), sal, iteraciones, BITS_HASH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 no está disponible", e);
        } finally {
            especificacion.clearPassword();
        }
    }

    /** Compara en tiempo constante el hash de la contraseña con el guardado. */
    public boolean coincide(String contrasena, byte[] sal, byte[] hashGuardado) {
        return MessageDigest.isEqual(hash(contrasena, sal), hashGuardado);
    }

    /** Base64 de la sal o del hash, tal como se guardan en la tabla {@code credencial}. */
    public static String aBase64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static byte[] deBase64(String texto) {
        return Base64.getDecoder().decode(texto);
    }
}
