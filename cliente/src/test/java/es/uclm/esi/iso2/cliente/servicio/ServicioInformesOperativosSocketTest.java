package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas del servicio por sockets de CU16 con un servidor simulado (DEC-127). */
class ServicioInformesOperativosSocketTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private ServidorSimuladoInformes servidor;

    @AfterEach
    void tearDown() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    private ServicioInformesOperativosSocket servicioQueResponde(String respuesta) throws IOException {
        servidor = new ServidorSimuladoInformes(respuesta);
        return servidor.servicio();
    }

    @Test
    @DisplayName("CP-CU16-32: servidor apagado → SIN_CONEXION")
    void servidorApagado() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = ServidorSimuladoInformes.servicioSinServidor();

        // Ejecutar
        ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(DESDE, HASTA, null));

        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("CP-CU16-32: el número de líneas de la respuesta no cuadra → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;2;1;TAC 1;1;120;30;0");

        // Ejecutar
        ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(DESDE, HASTA, null));

        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU16-72: la ocupación envía INFORME_OCUPACION con el recurso y lee las líneas")
    void ocupacion() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;1;1;TAC 1;1;120;30;2");

        // Ejecutar
        List<LineaOcupacion> lineas = servicio.ocupacion(DESDE, HASTA, 1);

        // Comprobar
        assertEquals("INFORME_OCUPACION;2026-12-01;2026-12-31;1", servidor.peticion());
        assertEquals(List.of(new LineaOcupacion(1, "TAC 1", 1, 120, 30, 2)), lineas);
    }

    @Test
    @DisplayName("CP-CU16-73: las esperas envían INFORME_ESPERAS sin filtro y leen las líneas")
    void esperas() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;1;1;TAC;URGENTE;2;7;5;1;9;9");

        // Ejecutar
        List<LineaEsperas> lineas = servicio.esperas(DESDE, HASTA, null);

        // Comprobar
        assertEquals("INFORME_ESPERAS;2026-12-01;2026-12-31;", servidor.peticion());
        assertEquals(List.of(new LineaEsperas(1, "TAC", Prioridad.URGENTE, new DatosEspera(2, 7, 5),
                new DatosEspera(1, 9, 9))), lineas);
    }

    @Test
    @DisplayName("CP-CU16-74: las cancelaciones envían INFORME_CANCELACIONES con el tipo y leen las líneas")
    void cancelaciones() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;1;2;Ecografía;20;4;3;2;1");

        // Ejecutar
        List<LineaCancelaciones> lineas = servicio.cancelaciones(DESDE, HASTA, 2);

        // Comprobar
        assertEquals("INFORME_CANCELACIONES;2026-12-01;2026-12-31;2", servidor.peticion());
        assertEquals(List.of(new LineaCancelaciones(2, "Ecografía", 20, Map.of(GrupoMotivo.PACIENTE, 4,
                GrupoMotivo.MEDICO, 3, GrupoMotivo.BAJA_PACIENTE, 2, GrupoMotivo.OTROS, 1))), lineas);
    }

    @Test
    @DisplayName("CP-CU16-75: los recursos del filtro se piden con LISTAR_RECURSOS")
    void recursos() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;1;1;TAC 1");

        // Ejecutar
        List<Recurso> recursos = servicio.listarRecursos();

        // Comprobar
        assertEquals("LISTAR_RECURSOS", servidor.peticion());
        assertEquals(List.of(new Recurso(1, "TAC 1")), recursos);
    }

    @Test
    @DisplayName("CP-CU16-75: los tipos de prueba del filtro se piden con LISTAR_TIPOS_PRUEBA")
    void tiposPrueba() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("OK;1;1;TAC de abdomen;30");

        // Ejecutar
        List<TipoPrueba> tipos = servicio.listarTiposPrueba();

        // Comprobar
        assertEquals("LISTAR_TIPOS_PRUEBA", servidor.peticion());
        assertEquals(List.of(new TipoPrueba(1, "TAC de abdomen", 30)), tipos);
    }

    @Test
    @DisplayName("CP-CU16-76: el servidor rechaza la petición → excepción con su código y su campo")
    void errorDelServidor() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;idRecurso");

        // Ejecutar
        ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(DESDE, HASTA, 99));

        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("idRecurso", e.detalle());
    }

    @Test
    @DisplayName("CP-CU16-77: línea que no es OK ni ERROR → RESPUESTA_NO_VALIDA")
    void lineaDesconocida() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde("HOLA");

        // Ejecutar
        ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.esperas(DESDE, HASTA, null));

        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU16-78: el servidor cierra sin responder → SIN_CONEXION")
    void servidorQueNoResponde() throws IOException {
        // Preparar
        ServicioInformesOperativosSocket servicio = servicioQueResponde(null);

        // Ejecutar
        ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.esperas(DESDE, HASTA, null));

        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }
}
