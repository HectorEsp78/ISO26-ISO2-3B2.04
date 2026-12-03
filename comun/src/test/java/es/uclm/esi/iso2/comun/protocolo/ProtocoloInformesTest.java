package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Formato de las peticiones y respuestas de CU09 (DEC-070). */
class ProtocoloInformesTest {

    private static final LocalDateTime CREACION = LocalDateTime.of(2026, 11, 26, 12, 30);
    private static final Informe BORRADOR = new Informe(7, 3, "12345678Z", "MED1", "Sin hallazgos", "Normal",
            EstadoInforme.BORRADOR, CREACION, null);
    private static final ImagenDiagnostica IMAGEN = new ImagenDiagnostica(2, 3, "rx.png", FormatoImagen.PNG, 4,
            CREACION);

    private static List<String> datos(String respuesta) {
        return Respuesta.leer(respuesta).datos();
    }

    @Test
    void peticiones() {
        assertEquals("CREAR_INFORME;MED1;3;h;c", ProtocoloInformes.peticionCrear("MED1", 3, "h", "c"));
        assertEquals("EDITAR_INFORME;MED1;7;h;c", ProtocoloInformes.peticionEditar("MED1", 7, "h", "c"));
        assertEquals("FINALIZAR_INFORME;MED1;7", ProtocoloInformes.peticionFinalizar("MED1", 7));
        assertEquals("OBTENER_INFORME;MED1;7", ProtocoloInformes.peticionObtener("MED1", 7));
        assertEquals("LISTAR_IMAGENES;MED1;3", ProtocoloInformes.peticionListarImagenes("MED1", 3));
        assertEquals("OBTENER_IMAGEN;MED1;2", ProtocoloInformes.peticionObtenerImagen("MED1", 2));
    }

    @Test
    void peticionesConTextoConSeparadoresYSaltosDeLinea() {
        String peticion = ProtocoloInformes.peticionCrear("MED1", 3, "a;b\nc", "d\\e");
        assertEquals(List.of("CREAR_INFORME", "MED1", "3", "a;b\nc", "d\\e"), Protocolo.descomponer(peticion));
    }

    @Test
    void busquedaSinFiltrosYConFiltros() {
        assertEquals("BUSCAR_INFORMES;MED1;;;;;", ProtocoloInformes.peticionBuscar("MED1", null, null, null, null, null));
        assertEquals("BUSCAR_INFORMES;MED1;12345678Z;3;2026-11-01;2026-11-30;FINALIZADO",
                ProtocoloInformes.peticionBuscar("MED1", "12345678Z", 3L, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 30), EstadoInforme.FINALIZADO));
    }

    @Test
    void subirImagenCodificaElContenidoEnBase64() {
        assertEquals("SUBIR_IMAGEN;MED1;3;rx.png;PNG;AQID",
                ProtocoloInformes.peticionSubirImagen("MED1", 3, "rx.png", FormatoImagen.PNG, new byte[] {1, 2, 3}));
    }

    @Test
    void informeIdaYVuelta() {
        String respuesta = ProtocoloInformes.respuestaOk(BORRADOR);
        assertEquals("OK;7;3;12345678Z;MED1;Sin hallazgos;Normal;BORRADOR;2026-11-26T12:30;", respuesta);
        assertEquals(BORRADOR, ProtocoloInformes.informeDesdeCampos(datos(respuesta), 0));
    }

    @Test
    void informeFinalizadoConservaSuFecha() {
        Informe finalizado = BORRADOR.finalizado(CREACION.plusHours(1));
        Informe leido = ProtocoloInformes.informeDesdeCampos(datos(ProtocoloInformes.respuestaOk(finalizado)), 0);
        assertEquals(EstadoInforme.FINALIZADO, leido.estado());
        assertEquals(CREACION.plusHours(1), leido.fechaFinalizacion());
    }

    @Test
    void informeConTextosConPuntoYComaYSaltosDeLinea() {
        Informe raro = BORRADOR.conTextos("a;b\nc", "d\\e");
        assertEquals(raro, ProtocoloInformes.informeDesdeCampos(datos(ProtocoloInformes.respuestaOk(raro)), 0));
    }

    @Test
    void listaDeInformes() {
        Informe otro = BORRADOR.finalizado(CREACION.plusMinutes(5));
        List<Informe> lista = List.of(BORRADOR, otro);
        assertEquals(lista, ProtocoloInformes.informesDesdeCampos(datos(ProtocoloInformes.respuestaOkInformes(lista))));
        assertEquals(List.of(), ProtocoloInformes.informesDesdeCampos(datos(ProtocoloInformes.respuestaOkInformes(List.of()))));
    }

    @Test
    void imagenIdaYVuelta() {
        String respuesta = ProtocoloInformes.respuestaOk(IMAGEN);
        assertEquals("OK;2;3;rx.png;PNG;4;2026-11-26T12:30", respuesta);
        assertEquals(IMAGEN, ProtocoloInformes.imagenDesdeCampos(datos(respuesta), 0));
    }

    @Test
    void listaDeImagenes() {
        List<ImagenDiagnostica> lista = List.of(IMAGEN, IMAGEN);
        assertEquals(lista, ProtocoloInformes.imagenesDesdeCampos(datos(ProtocoloInformes.respuestaOkImagenes(lista))));
    }

    @Test
    void imagenConContenido() {
        byte[] contenido = {0, 1, 2, (byte) 255};
        List<String> campos = datos(ProtocoloInformes.respuestaOk(IMAGEN, contenido));
        assertEquals(IMAGEN, ProtocoloInformes.imagenDesdeCampos(campos, 0));
        assertArrayEquals(contenido, ProtocoloInformes.contenidoDesdeCampos(campos));
    }

    @Test
    void respuestasNoValidas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informeDesdeCampos(List.of("1"), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informeDesdeCampos(
                List.of("x", "3", "d", "m", "h", "c", "BORRADOR", "2026-11-26T12:30", ""), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informeDesdeCampos(
                List.of("1", "3", "d", "m", "h", "c", "BORRADOR", "ayer", ""), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informeDesdeCampos(
                List.of("1", "3", "d", "m", "h", "c", "OTRO", "2026-11-26T12:30", ""), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.imagenDesdeCampos(
                List.of("1", "3", "rx", "PNG", "grande", "2026-11-26T12:30"), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informesDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.informesDesdeCampos(List.of("dos")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.imagenesDesdeCampos(List.of("1", "x")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.contenidoDesdeCampos(
                List.of("1", "3", "rx", "PNG", "4", "2026-11-26T12:30")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.contenidoDesdeCampos(
                List.of("1", "3", "rx", "PNG", "4", "2026-11-26T12:30", "no es base64!")));
    }

    @Test
    void fechaVaciaCuandoNoHayFecha() {
        assertEquals("", ProtocoloInformes.formatoFechaHora(null));
        assertNull(ProtocoloInformes.informeDesdeCampos(datos(ProtocoloInformes.respuestaOk(BORRADOR)), 0)
                .fechaFinalizacion());
    }

    @Test
    void errorConIdentificadorComoDetalle() {
        Respuesta r = Respuesta.leer(Protocolo.respuestaErrorConDetalle(CodigoError.INFORME_YA_EXISTE, "12"));
        assertEquals(CodigoError.INFORME_YA_EXISTE, r.codigo());
        assertEquals("12", r.detalle());
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use (ProtocoloInformes)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-19: Codificación y decodificación ida y vuelta con caracteres especiales y Base64 (CEV-27)")
        void cpCu0919ProtocoloIdaYVueltaConEscapeYBase64() {
            Informe especial = BORRADOR.conTextos("Hallazgos; línea 1\nlínea 2", "Conclusión\\final");
            String respuestaInforme = ProtocoloInformes.respuestaOk(especial);
            assertEquals(especial, ProtocoloInformes.informeDesdeCampos(datos(respuestaInforme), 0));

            byte[] binario = {0, 12, (byte) 200, (byte) 255};
            String respuestaImagen = ProtocoloInformes.respuestaOk(IMAGEN, binario);
            List<String> camposImagen = datos(respuestaImagen);
            assertEquals(IMAGEN, ProtocoloInformes.imagenDesdeCampos(camposImagen, 0));
            assertArrayEquals(binario, ProtocoloInformes.contenidoDesdeCampos(camposImagen));
        }

        @Test
        @DisplayName("CP-CU09-16 / CP-CU09-18: Listas vacías OK;0 en informes e imágenes (AVL-V14)")
        void cpCu0916Y18ListasVacias() {
            assertEquals("OK;0", ProtocoloInformes.respuestaOkInformes(List.of()));
            assertEquals("OK;0", ProtocoloInformes.respuestaOkImagenes(List.of()));
            assertEquals(List.of(), ProtocoloInformes.informesDesdeCampos(datos("OK;0")));
            assertEquals(List.of(), ProtocoloInformes.imagenesDesdeCampos(datos("OK;0")));
        }

        @Test
        @DisplayName("CP-CU09-58: Contenido Base64 corrupto o índice inválido lanza IllegalArgumentException (CEI-25)")
        void cpCu0958ContenidoBase64Corrupto() {
            assertThrows(IllegalArgumentException.class, () -> ProtocoloInformes.contenidoDesdeCampos(
                    List.of("1", "3", "rx.png", "PNG", "4", "2026-11-26T12:30", "###base64-invalido###")));
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloInformes.informeDesdeCampos(List.of("1", "3", "d", "m", "h", "c",
                            "BORRADOR", "2026-11-26T12:30", ""), -1));
        }

        @Test
        @DisplayName("CP-CU09-59: Contador de elementos negativo en respuesta de lista lanza IllegalArgumentException (AVL-I9)")
        void cpCu0959ContadorNegativoEnLista() {
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloInformes.informesDesdeCampos(List.of("-1")));
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloInformes.imagenesDesdeCampos(List.of("-1")));
        }
    }
}
