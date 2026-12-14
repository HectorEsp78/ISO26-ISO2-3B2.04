package es.uclm.esi.iso2.servidor.autenticacion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Hash de contraseñas de CU23 (DEC-161). Se usan pocas iteraciones para que las pruebas sean rápidas. */
class HasheadorContrasenasTest {

    private final HasheadorContrasenas hasheador = new HasheadorContrasenas(10);

    @Test
    @DisplayName("La sal tiene 16 bytes y es distinta cada vez; el hash tiene 32 bytes")
    void tamanos() {
        byte[] sal = hasheador.nuevaSal();
        assertEquals(16, sal.length);
        assertFalse(java.util.Arrays.equals(sal, hasheador.nuevaSal()));
        assertEquals(32, hasheador.hash("clave", sal).length);
    }

    @Test
    @DisplayName("Mismos datos, mismo hash; otra sal u otra contraseña, otro hash")
    void determinista() {
        byte[] sal = hasheador.nuevaSal();
        assertArrayEquals(hasheador.hash("clave", sal), hasheador.hash("clave", sal));
        assertFalse(java.util.Arrays.equals(hasheador.hash("clave", sal), hasheador.hash("Clave", sal)));
        assertFalse(java.util.Arrays.equals(hasheador.hash("clave", sal), hasheador.hash("clave", hasheador.nuevaSal())));
    }

    @Test
    @DisplayName("coincide acepta la contraseña correcta y rechaza las demás")
    void coincide() {
        byte[] sal = hasheador.nuevaSal();
        byte[] guardado = hasheador.hash("clave", sal);
        assertTrue(hasheador.coincide("clave", sal, guardado));
        assertFalse(hasheador.coincide("otra", sal, guardado));
    }

    @Test
    @DisplayName("Las contraseñas con tildes y símbolos se tratan en UTF-8")
    void utf8() {
        byte[] sal = hasheador.nuevaSal();
        assertTrue(hasheador.coincide("contraseña-ñ€", sal, hasheador.hash("contraseña-ñ€", sal)));
        assertNotEquals(HasheadorContrasenas.aBase64(hasheador.hash("ñ", sal)),
                HasheadorContrasenas.aBase64(hasheador.hash("n", sal)));
    }

    @Test
    @DisplayName("Base64 de ida y vuelta, y el hash y la sal caben en las columnas (64 y 32)")
    void base64() {
        byte[] sal = hasheador.nuevaSal();
        assertArrayEquals(sal, HasheadorContrasenas.deBase64(HasheadorContrasenas.aBase64(sal)));
        assertTrue(HasheadorContrasenas.aBase64(hasheador.hash("x", sal)).length() <= 64);
        assertTrue(HasheadorContrasenas.aBase64(sal).length() <= 32);
    }

    @Test
    @DisplayName("Menos de una iteración no es válido y las de por defecto son 600 000")
    void iteraciones() {
        assertThrows(IllegalArgumentException.class, () -> new HasheadorContrasenas(0));
        assertEquals(600_000, HasheadorContrasenas.ITERACIONES_POR_DEFECTO);
    }
}
