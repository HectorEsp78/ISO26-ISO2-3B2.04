package es.uclm.esi.iso2.servidor.informes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pruebas de los dos almacenes de imágenes (DEC-071), de la excepción y del aviso simulado. */
class AlmacenImagenesTest {

    private static final byte[] CONTENIDO = {9, 8, 7};

    @TempDir
    Path temporal;

    @Test
    void enDiscoGuardaUnFicheroConElIdYLaExtension() throws IOException {
        Path carpeta = temporal.resolve("imagenes");
        AlmacenImagenesEnDisco almacen = new AlmacenImagenesEnDisco(carpeta);

        almacen.guardar(7, FormatoImagen.JPG, CONTENIDO);

        assertTrue(Files.exists(carpeta.resolve("7.jpg")));
        assertArrayEquals(CONTENIDO, almacen.leer(7, FormatoImagen.JPG));
    }

    @Test
    void enDiscoFicheroInexistenteEsImagenNoDisponible() {
        AlmacenImagenesEnDisco almacen = new AlmacenImagenesEnDisco(temporal);

        InformeException e = assertThrows(InformeException.class, () -> almacen.leer(1, FormatoImagen.PNG));

        assertEquals(CodigoError.IMAGEN_NO_DISPONIBLE, e.codigo());
    }

    @Test
    void enDiscoUnFalloDeEntradaSalidaSePropaga() throws IOException {
        Path fichero = Files.createFile(temporal.resolve("noEsCarpeta"));
        AlmacenImagenesEnDisco almacen = new AlmacenImagenesEnDisco(fichero);

        assertThrows(UncheckedIOException.class, () -> almacen.guardar(1, FormatoImagen.PNG, CONTENIDO));
    }

    @Test
    void enMemoriaGuardaCopiasYPermiteBorrar() {
        AlmacenImagenesEnMemoria almacen = new AlmacenImagenesEnMemoria();
        byte[] original = CONTENIDO.clone();

        almacen.guardar(1, FormatoImagen.PNG, original);
        original[0] = 0;
        byte[] leido = almacen.leer(1, FormatoImagen.PNG);
        assertArrayEquals(CONTENIDO, leido);
        leido[0] = 0;
        assertArrayEquals(CONTENIDO, almacen.leer(1, FormatoImagen.PNG));

        almacen.borrar(1, FormatoImagen.PNG);
        InformeException e = assertThrows(InformeException.class, () -> almacen.leer(1, FormatoImagen.PNG));
        assertEquals(CodigoError.IMAGEN_NO_DISPONIBLE, e.codigo());
    }

    @Test
    void laExcepcionIncluyeElDetalleEnElMensaje() {
        assertEquals("INFORME_YA_EXISTE (5)", new InformeException(CodigoError.INFORME_YA_EXISTE, "5").getMessage());
        assertEquals("INFORME_NO_EDITABLE", new InformeException(CodigoError.INFORME_NO_EDITABLE).getMessage());
    }

    @Test
    void elNotificadorSimuladoNoLanzaNada() {
        new NotificadorSimulado().avisarInformeDisponible("12345678Z", 1);
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use (AlmacenImagenes)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-17: AlmacenImagenesEnDisco guarda y recupera <idImagen>.<ext> (CEV-26, DEC-071)")
        void cpCu0917AlmacenEnDiscoGuardaYLee() {
            Path carpeta = temporal.resolve("cu09_disco");
            AlmacenImagenesEnDisco almacen = new AlmacenImagenesEnDisco(carpeta);
            almacen.guardar(42, FormatoImagen.PNG, CONTENIDO);

            assertTrue(Files.exists(carpeta.resolve("42.png")));
            assertArrayEquals(CONTENIDO, almacen.leer(42, FormatoImagen.PNG));
        }

        @Test
        @DisplayName("CP-CU09-56: AlmacenImagenesEnDisco lanza IMAGEN_NO_DISPONIBLE si el fichero falta (CEI-23, FA-09)")
        void cpCu0956AlmacenEnDiscoFicheroAusente() throws IOException {
            Path carpeta = temporal.resolve("cu09_ausente");
            AlmacenImagenesEnDisco almacen = new AlmacenImagenesEnDisco(carpeta);
            almacen.guardar(10, FormatoImagen.JPG, CONTENIDO);
            Files.delete(carpeta.resolve("10.jpg"));

            InformeException e = assertThrows(InformeException.class, () -> almacen.leer(10, FormatoImagen.JPG));
            assertEquals(CodigoError.IMAGEN_NO_DISPONIBLE, e.codigo());
        }
    }
}
