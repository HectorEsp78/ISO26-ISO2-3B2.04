package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
import es.uclm.esi.iso2.servidor.informes.AlmacenImagenesEnMemoria;
import es.uclm.esi.iso2.servidor.informes.BaseDatosInformes;
import es.uclm.esi.iso2.servidor.informes.PruebasSimuladas;
import es.uclm.esi.iso2.servidor.informes.InformeDAO;
import es.uclm.esi.iso2.servidor.informes.InformeService;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de las operaciones de CU09 a nivel de protocolo (DEC-070): de la línea recibida a la
 * línea de respuesta, con H2, las pruebas de ejemplo y un almacén en memoria.
 */
class OperacionesInformesTest {

    private static final byte[] PNG = {1, 2, 3, 4};

    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        InformeService servicio = new InformeService(new InformeDAO(BaseDatosInformes.nueva()),
                new PruebasSimuladas(), (dni, id) -> { }, new AlmacenImagenesEnMemoria());
        manejador = new ManejadorPeticiones();
        OperacionesInformes.registrar(manejador, servicio);
    }

    private String atender(String peticion) {
        return manejador.atender(peticion);
    }

    private static Informe informe(String respuesta) {
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals("OK", campos.get(0), respuesta);
        return ProtocoloInformes.informeDesdeCampos(campos, 1);
    }

    @Test
    void creaEditaYFinalizaUnInforme() {
        Informe creado = informe(atender(ProtocoloInformes.peticionCrear("MEDICO1", 1, "Hallazgos; con punto y coma",
                "Línea 1\nLínea 2")));
        assertEquals(EstadoInforme.BORRADOR, creado.estado());
        assertEquals("Hallazgos; con punto y coma", creado.hallazgos());
        assertEquals("Línea 1\nLínea 2", creado.conclusion());

        Informe editado = informe(atender(ProtocoloInformes.peticionEditar("MEDICO1", creado.id(), "Otro", "Otra")));
        assertEquals("Otro", editado.hallazgos());

        Informe finalizado = informe(atender(ProtocoloInformes.peticionFinalizar("MEDICO1", creado.id())));
        assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());

        assertEquals(finalizado, informe(atender(ProtocoloInformes.peticionObtener("MEDICO1", creado.id()))));
        assertEquals("ERROR;INFORME_NO_EDITABLE",
                atender(ProtocoloInformes.peticionEditar("MEDICO1", creado.id(), "x", "y")));
    }

    @Test
    void erroresDeNegocioConSuCodigoYDetalle() {
        assertEquals("ERROR;PRUEBA_NO_ENCONTRADA", atender(ProtocoloInformes.peticionCrear("MEDICO1", 99, "a", "b")));
        assertEquals("ERROR;PRUEBA_NO_REALIZADA", atender(ProtocoloInformes.peticionCrear("MEDICO1", 3, "a", "b")));
        assertEquals("ERROR;PRUEBA_NO_PERMITIDA", atender(ProtocoloInformes.peticionCrear("MEDICO1", 4, "a", "b")));
        Informe creado = informe(atender(ProtocoloInformes.peticionCrear("MEDICO1", 1, "a", "b")));
        assertEquals("ERROR;INFORME_YA_EXISTE;" + creado.id(),
                atender(ProtocoloInformes.peticionCrear("MEDICO1", 1, "a", "b")));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;hallazgos", atender(ProtocoloInformes.peticionCrear("MEDICO1", 2, "", "b")));
        assertEquals("ERROR;INFORME_NO_ENCONTRADO", atender(ProtocoloInformes.peticionObtener("MEDICO1", 99)));
    }

    @Test
    void camposConFormatoIncorrecto() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba", atender("CREAR_INFORME;MEDICO1;abc;a;b"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idPrueba", atender("CREAR_INFORME;MEDICO1;;a;b"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idInforme", atender("OBTENER_INFORME;MEDICO1;uno"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde", atender("BUSCAR_INFORMES;MEDICO1;;;ayer;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta", atender("BUSCAR_INFORMES;MEDICO1;;;2026-11-02;2026-11-01;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;estado", atender("BUSCAR_INFORMES;MEDICO1;;;;;PENDIENTE"));
        assertEquals("ERROR;IMAGEN_FORMATO_NO_VALIDO", atender("SUBIR_IMAGEN;MEDICO1;1;x.gif;GIF;AQID"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;contenido", atender("SUBIR_IMAGEN;MEDICO1;1;x.png;PNG;###"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREAR_INFORME;MEDICO1;1;a",
            "EDITAR_INFORME;MEDICO1;1;a",
            "FINALIZAR_INFORME;MEDICO1",
            "BUSCAR_INFORMES;MEDICO1;;;;",
            "OBTENER_INFORME;MEDICO1",
            "SUBIR_IMAGEN;MEDICO1;1;x.png;PNG",
            "LISTAR_IMAGENES;MEDICO1",
            "OBTENER_IMAGEN;MEDICO1"
    })
    void numeroDeCamposIncorrecto(String peticion) {
        assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null), atender(peticion));
    }

    @Test
    void buscaInformes() {
        Informe uno = informe(atender(ProtocoloInformes.peticionCrear("MEDICO1", 1, "a", "b")));
        Informe dos = informe(atender(ProtocoloInformes.peticionCrear("MEDICO1", 2, "c", "d")));
        atender(ProtocoloInformes.peticionFinalizar("MEDICO1", dos.id()));

        List<String> todos = Protocolo.descomponer(atender(
                ProtocoloInformes.peticionBuscar("MEDICO1", null, null, null, null, null)));
        assertEquals("OK", todos.get(0));
        assertEquals(2, ProtocoloInformes.informesDesdeCampos(todos.subList(1, todos.size())).size());

        List<String> finalizados = Protocolo.descomponer(atender(ProtocoloInformes.peticionBuscar(
                "MEDICO1", "X1234567L", 2L, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1),
                EstadoInforme.FINALIZADO)));
        List<Informe> encontrados = ProtocoloInformes.informesDesdeCampos(finalizados.subList(1, finalizados.size()));
        assertEquals(1, encontrados.size());
        assertEquals(dos.id(), encontrados.get(0).id());
        assertTrue(uno.id() != dos.id());

        assertEquals("OK;0", atender(ProtocoloInformes.peticionBuscar("NADIE", null, null, null, null, null)));
    }

    @Test
    void subeListaYObtieneImagenes() {
        List<String> subida = Protocolo.descomponer(atender(
                ProtocoloInformes.peticionSubirImagen("MEDICO1", 1, "torax.png", FormatoImagen.PNG, PNG)));
        assertEquals("OK", subida.get(0));
        ImagenDiagnostica imagen = ProtocoloInformes.imagenDesdeCampos(subida, 1);
        assertEquals("torax.png", imagen.nombre());

        List<String> lista = Protocolo.descomponer(atender(ProtocoloInformes.peticionListarImagenes("MEDICO1", 1)));
        assertEquals(List.of(imagen), ProtocoloInformes.imagenesDesdeCampos(lista.subList(1, lista.size())));

        List<String> leida = Protocolo.descomponer(atender(ProtocoloInformes.peticionObtenerImagen("MEDICO1", imagen.id())));
        assertEquals(imagen, ProtocoloInformes.imagenDesdeCampos(leida, 1));
        assertArrayEquals(PNG, ProtocoloInformes.contenidoDesdeCampos(leida.subList(1, leida.size())));

        // El formato se acepta también en minúsculas
        assertTrue(atender("SUBIR_IMAGEN;MEDICO1;1;otra.jpg;jpg;AQID").startsWith("OK;"));
        assertEquals("ERROR;IMAGEN_NO_DISPONIBLE", atender(ProtocoloInformes.peticionObtenerImagen("MEDICO1", 99)));
        assertEquals("ERROR;PRUEBA_NO_PERMITIDA", atender(ProtocoloInformes.peticionListarImagenes("MEDICO1", 4)));
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use en protocolo servidor (OperacionesInformes)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-19: Operaciones de protocolo con escape de caracteres y Base64 (CEV-27)")
        void cpCu0919ProtocoloCompletoConEscape() {
            Informe creado = informe(atender(ProtocoloInformes.peticionCrear("MEDICO1", 1,
                    "Hallazgos; línea 1\nlínea 2", "Conclusión\\final")));
            assertEquals("Hallazgos; línea 1\nlínea 2", creado.hallazgos());
            assertEquals("Conclusión\\final", creado.conclusion());

            List<String> subida = Protocolo.descomponer(atender(
                    ProtocoloInformes.peticionSubirImagen("MEDICO1", 1, "torax.jpg", FormatoImagen.JPG, PNG)));
            assertEquals("OK", subida.get(0));
            ImagenDiagnostica img = ProtocoloInformes.imagenDesdeCampos(subida, 1);
            List<String> leida = Protocolo.descomponer(atender(
                    ProtocoloInformes.peticionObtenerImagen("MEDICO1", img.id())));
            assertArrayEquals(PNG, ProtocoloInformes.contenidoDesdeCampos(leida.subList(1, leida.size())));
        }

        @Test
        @DisplayName("CP-CU09-47: BUSCAR_INFORMES con idPrueba no numérico devuelve CAMPO_NO_VALIDO (idPrueba) (CEI-18)")
        void cpCu0947BuscarIdPruebaNoNumerico() {
            assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba", atender("BUSCAR_INFORMES;MEDICO1;;abc;;;"));
        }

        @Test
        @DisplayName("CP-CU09-48: BUSCAR_INFORMES con fecha desde mal formada devuelve CAMPO_NO_VALIDO (desde) (CEI-19)")
        void cpCu0948BuscarFechaDesdeMalFormada() {
            assertEquals("ERROR;CAMPO_NO_VALIDO;desde", atender("BUSCAR_INFORMES;MEDICO1;;;ayer;;"));
        }

        @Test
        @DisplayName("CP-CU09-50: BUSCAR_INFORMES con estado desconocido devuelve CAMPO_NO_VALIDO (estado) (CEI-20)")
        void cpCu0950BuscarEstadoDesconocido() {
            assertEquals("ERROR;CAMPO_NO_VALIDO;estado", atender("BUSCAR_INFORMES;MEDICO1;;;;;PENDIENTE"));
        }

        @ParameterizedTest(name = "CP-CU09-57: Petición con argumentos incorrectos -> {0}")
        @ValueSource(strings = {
                "CREAR_INFORME;MEDICO1;1;a",
                "EDITAR_INFORME;MEDICO1;1;a",
                "FINALIZAR_INFORME;MEDICO1",
                "BUSCAR_INFORMES;MEDICO1;;;;",
                "OBTENER_INFORME;MEDICO1",
                "SUBIR_IMAGEN;MEDICO1;1;x.png;PNG",
                "LISTAR_IMAGENES;MEDICO1",
                "OBTENER_IMAGEN;MEDICO1"
        })
        @DisplayName("CP-CU09-57: Las 8 operaciones con número de argumentos incorrecto devuelven PETICION_NO_VALIDA (CEI-24)")
        void cpCu0957NumeroCamposIncorrecto(String peticion) {
            assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null), atender(peticion));
        }

        @Test
        @DisplayName("CP-CU09-58: SUBIR_IMAGEN con contenido Base64 corrupto devuelve CAMPO_NO_VALIDO (contenido) (CEI-25)")
        void cpCu0958SubirImagenBase64Corrupto() {
            assertEquals("ERROR;CAMPO_NO_VALIDO;contenido", atender("SUBIR_IMAGEN;MEDICO1;1;rx.png;PNG;###"));
        }
    }
}
