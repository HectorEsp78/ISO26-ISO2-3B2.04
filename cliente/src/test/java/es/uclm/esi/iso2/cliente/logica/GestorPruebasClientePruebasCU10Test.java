package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioPruebas;
import es.uclm.esi.iso2.cliente.servicio.ServicioPruebas;
import es.uclm.esi.iso2.comun.dominio.EstadoPrueba;
import es.uclm.esi.iso2.comun.dominio.FiltroPruebas;
import es.uclm.esi.iso2.comun.dominio.Incidencia;
import es.uclm.esi.iso2.comun.dominio.NuevaIncidencia;
import es.uclm.esi.iso2.comun.dominio.Prueba;
import es.uclm.esi.iso2.comun.dominio.ResumenPrueba;
import es.uclm.esi.iso2.comun.dominio.SolicitudPendiente;
import es.uclm.esi.iso2.comun.dominio.TipoIncidencia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestorPruebasClientePruebasCU10Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = "medico1";

    private ServicioFalso servicio;
    private GestorPruebasCliente gestor;

    @BeforeEach
    void preparar() {
        servicio = new ServicioFalso();
        gestor = new GestorPruebasCliente(servicio, MEDICO, RELOJ);
    }

    private static void assertError(ResultadoPruebas<?> r, String campo, String mensajeContiene) {
        assertFalse(r.exito());
        assertEquals(campo, r.campoConError());
        assertTrue(r.mensaje().contains(mensajeContiene), r.mensaje());
    }

    // ---- Flujo 6.1: pendientes ----

    @Test
    @DisplayName("CP-CU10-08: Listar pendientes devuelve las solicitudes del servicio")
    void listarPendientes() {
        SolicitudPendiente p = new SolicitudPendiente(1, "12345678Z", "Lucía", "Rx", "NORMAL", 1,
                LocalDateTime.of(2026, 12, 1, 11, 0));
        servicio.pendientes = List.of(p);
        assertEquals(List.of(p), gestor.listarPendientes("").valor());
        assertEquals("", gestor.listarPendientes("").mensaje());
        assertTrue(gestor.listarPendientes("").exito());
    }

    @Test
    @DisplayName("CP-CU10-31: Listar pendientes con servicio caido indica sin conexion")
    void listarPendientesSinConexion() {
        ServicioPruebas caido = new ServicioPruebas() {
            @Override
            public List<SolicitudPendiente> listarPendientes(String idMedico, String dni) {
                throw new ExcepcionServicioPruebas(CodigoError.SIN_CONEXION);
            }

            @Override
            public Prueba registrarRealizacion(String idMedico, long idSolicitud, LocalDateTime fechaHora,
                    String observaciones, List<NuevaIncidencia> incidencias) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Prueba registrarCancelacion(String idMedico, long idSolicitud, String motivo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Incidencia anadirIncidencia(String idMedico, long idPrueba, NuevaIncidencia incidencia) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<ResumenPrueba> buscar(String idMedico, FiltroPruebas filtro) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Prueba obtener(String idMedico, long idPrueba) {
                throw new UnsupportedOperationException();
            }
        };
        ResultadoPruebas<?> r = new GestorPruebasCliente(caido, MEDICO).listarPendientes("");
        assertTrue(r.sinConexion());
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("No hay conexión"));
    }

    // ---- Flujo 6.2: realizacion ----

    @Test
    @DisplayName("CP-CU10-01: Registrar realizacion correcta")
    void registrarRealizacionCorrecta() {
        Prueba p = new Prueba(1, 101, "12345678Z", MEDICO, EstadoPrueba.REALIZADA,
                LocalDateTime.of(2026, 11, 26, 9, 30), "ok", "", AHORA, List.of());
        servicio.realizacion = p;

        ResultadoPruebas<Prueba> r = gestor.registrarRealizacion(101, "26/11/2026 09:30", " ok ",
                List.of(new NuevaIncidencia(TipoIncidencia.TECNICA, "Fallo")));
        assertTrue(r.exito());
        assertEquals("Prueba registrada como realizada.", r.mensaje());
        assertEquals(p, r.valor());
    }

    @Test
    @DisplayName("CP-CU10-17: Fecha vacia en realizacion -> CAMPO_OBLIGATORIO")
    void registrarRealizacionFechaVacia() {
        assertError(gestor.registrarRealizacion(1, "", "", List.of()), "fechaHora", "Falta el campo obligatorio");
    }

    @Test
    @DisplayName("CP-CU10-17b: Fecha nula en realizacion -> CAMPO_OBLIGATORIO")
    void registrarRealizacionFechaNula() {
        assertError(gestor.registrarRealizacion(1, null, "", List.of()), "fechaHora", "Falta el campo obligatorio");
    }

    @Test
    @DisplayName("CP-CU10-16: Fecha futura en realizacion -> mensaje posteriores")
    void registrarRealizacionFechaFutura() {
        assertError(gestor.registrarRealizacion(1, "27/11/2026 09:30", "", List.of()), "fechaHora", "posteriores");
    }

    @Test
    @DisplayName("CP-CU10-18: Observaciones de 1001 caracteres -> mensaje 1000")
    void registrarRealizacionObservacionesDemasiadoLargas() {
        assertError(gestor.registrarRealizacion(1, "26/11/2026 09:30", "x".repeat(1001), List.of()),
                "observaciones", "1000");
    }

    @Test
    @DisplayName("CP-CU10-19: Incidencia con descripcion vacia -> mensaje Descripcion")
    void registrarRealizacionIncidenciaDescripcionVacia() {
        assertError(gestor.registrarRealizacion(1, "26/11/2026 09:30", "",
                List.of(new NuevaIncidencia(TipoIncidencia.OTRA, " "))), "descripcion", "Descripción");
    }

    @Test
    @DisplayName("CP-CU10-27: Error del servicio solicitud no encontrada")
    void erroresDelServicioSolicitudNoEncontrada() {
        servicio.excepcion = new ExcepcionServicioPruebas(CodigoError.SOLICITUD_NO_ENCONTRADA);
        assertError(gestor.registrarRealizacion(99, "26/11/2026 09:30", "", List.of()), null,
                "No existe esa solicitud");
    }

    @Test
    @DisplayName("CP-CU10-14: Error PRUEBA_YA_EXISTE incluye detalle del numero de prueba")
    void errorPruebaYaExisteIncluyeNumero() {
        servicio.excepcion = new ExcepcionServicioPruebas(CodigoError.PRUEBA_YA_EXISTE, "3", null);
        ResultadoPruebas<?> r = gestor.registrarRealizacion(1, "26/11/2026 09:30", "", List.of());
        assertError(r, null, "Es la prueba número 3");
    }

    // ---- Flujo 6.3: cancelacion ----

    @Test
    @DisplayName("CP-CU10-04: Registrar cancelacion correcta")
    void registrarCancelacionCorrecta() {
        Prueba p = new Prueba(1, 101, "12345678Z", MEDICO, EstadoPrueba.CANCELADA, null, "", "Ausente", AHORA,
                List.of());
        servicio.cancelacion = p;

        ResultadoPruebas<Prueba> r = gestor.registrarCancelacion(101, " Ausente ");
        assertTrue(r.exito());
        assertEquals("Prueba registrada como cancelada.", r.mensaje());
        assertEquals("Ausente", r.valor().motivoCancelacion());
    }

    @Test
    @DisplayName("CP-CU10-24: Motivo vacio en cancelacion -> mensaje Motivo")
    void cancelarMotivoVacio() {
        assertError(gestor.registrarCancelacion(1, " "), "motivo", "Motivo");
    }

    @Test
    @DisplayName("CP-CU10-25: Motivo de 256 caracteres en cancelacion -> mensaje 255")
    void cancelarMotivoDemasiadoLargo() {
        assertError(gestor.registrarCancelacion(1, "x".repeat(256)), "motivo", "255");
    }

    // ---- Flujo 6.5: incidencias ----

    @Test
    @DisplayName("CP-CU10-06: Anadir incidencia correcta")
    void anadirIncidenciaCorrecta() {
        Incidencia i = new Incidencia(1, 7, TipoIncidencia.MATERIAL, "Falta placa", AHORA);
        servicio.incidencia = i;

        ResultadoPruebas<Incidencia> r = gestor.anadirIncidencia(7, TipoIncidencia.MATERIAL, " Falta placa ");
        assertTrue(r.exito());
        assertEquals("Incidencia añadida.", r.mensaje());
        assertEquals(i, r.valor());
    }

    @Test
    @DisplayName("CP-CU10-28: Tipo de incidencia nulo -> mensaje Tipo de incidencia")
    void incidenciaTipoNulo() {
        assertError(gestor.anadirIncidencia(7, null, "x"), "tipo", "Tipo de incidencia");
    }

    @Test
    @DisplayName("CP-CU10-29: Descripcion vacia en incidencia -> mensaje Descripcion")
    void incidenciaDescripcionVacia() {
        assertError(gestor.anadirIncidencia(7, TipoIncidencia.OTRA, ""), "descripcion", "Descripción");
    }

    @Test
    @DisplayName("CP-CU10-27b: Incidencia en prueba no encontrada -> mensaje No existe esa prueba")
    void incidenciaPruebaNoEncontrada() {
        servicio.excepcion = new ExcepcionServicioPruebas(CodigoError.PRUEBA_NO_ENCONTRADA);
        assertError(gestor.anadirIncidencia(99, TipoIncidencia.OTRA, "x"), null, "No existe esa prueba");
    }

    // ---- Flujo 6.4: buscar ----

    @Test
    @DisplayName("CP-CU10-09: Buscar pruebas devuelve lista de resumenes")
    void buscarPruebas() {
        ResumenPrueba r = new ResumenPrueba(1, 101, "12345678Z", MEDICO, EstadoPrueba.REALIZADA, null, "ok",
                "", AHORA, 1);
        servicio.busqueda = List.of(r);

        ResultadoPruebas<List<ResumenPrueba>> todas = gestor.buscar("", "", "", "", null);
        assertTrue(todas.exito());
        assertEquals(1, todas.valor().size());
        assertEquals("", todas.mensaje());
    }

    @Test
    @DisplayName("CP-CU10-33: Filtro hasta antes que desde -> mensaje Hasta")
    void buscarFiltroHastaAntesQueDesde() {
        assertError(gestor.buscar("", "", "26/11/2026", "25/11/2026", null), "hasta", "Hasta");
    }

    @Test
    @DisplayName("CP-CU10-31b: DNI invalido en buscar -> mensaje DNI")
    void buscarDniInvalido() {
        assertError(gestor.buscar("123", "", "", "", null), "dni", "DNI");
    }

    // ---- Flujo 6.6: obtener ----

    @Test
    @DisplayName("CP-CU10-27c: Obtener prueba devuelve la prueba completa")
    void obtenerPrueba() {
        Prueba p = new Prueba(1, 101, "12345678Z", MEDICO, EstadoPrueba.CANCELADA, null, "", "Ausente", AHORA,
                List.of());
        servicio.obtenida = p;

        assertEquals(p, gestor.obtener(1).valor());
    }

    @Test
    @DisplayName("CP-CU10-27d: Obtener prueba no encontrada -> mensaje No existe esa prueba")
    void obtenerPruebaNoEncontrada() {
        servicio.excepcion = new ExcepcionServicioPruebas(CodigoError.PRUEBA_NO_ENCONTRADA);
        assertError(gestor.obtener(99), null, "No existe esa prueba");
    }

    // ---- Dobles de prueba ----

    /** Doble propio de ServicioPruebas sin dependencias externas (sin Mockito). */
    static class ServicioFalso implements ServicioPruebas {

        List<SolicitudPendiente> pendientes = List.of();
        Prueba realizacion;
        Prueba cancelacion;
        Incidencia incidencia;
        List<ResumenPrueba> busqueda = List.of();
        Prueba obtenida;
        ExcepcionServicioPruebas excepcion;

        @Override
        public List<SolicitudPendiente> listarPendientes(String idMedico, String dni) {
            if (excepcion != null) {
                throw excepcion;
            }
            return pendientes;
        }

        @Override
        public Prueba registrarRealizacion(String idMedico, long idSolicitud, LocalDateTime fechaHora,
                String observaciones, List<NuevaIncidencia> incidencias) {
            if (excepcion != null) {
                throw excepcion;
            }
            return realizacion;
        }

        @Override
        public Prueba registrarCancelacion(String idMedico, long idSolicitud, String motivo) {
            if (excepcion != null) {
                throw excepcion;
            }
            return cancelacion;
        }

        @Override
        public Incidencia anadirIncidencia(String idMedico, long idPrueba, NuevaIncidencia incidenciaParam) {
            if (excepcion != null) {
                throw excepcion;
            }
            return incidencia;
        }

        @Override
        public List<ResumenPrueba> buscar(String idMedico, FiltroPruebas filtro) {
            if (excepcion != null) {
                throw excepcion;
            }
            return busqueda;
        }

        @Override
        public Prueba obtener(String idMedico, long idPrueba) {
            if (excepcion != null) {
                throw excepcion;
            }
            return obtenida;
        }
    }
}
