package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioListasEspera;
import es.uclm.esi.iso2.cliente.servicio.IServicioListasEspera;
import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre {@link GestorListasEsperaCliente} (lógica del cliente sin
 * JavaFX, DEC-060) con un servicio doble escrito a mano: validación previa de campos, mensajes de
 * éxito y de error, y campos que se señalan. Casos CP-CU15-02..08, 13..14, 19, 22..25, 31..33,
 * 36, 43..45 y 49.
 */
class GestorListasEsperaClientePruebasCU15Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final EntradaListaEspera ENTRADA = new EntradaListaEspera(101, 45, "12345678Z", 5,
            Prioridad.URGENTE, FECHA, EstadoListaEspera.EN_ESPERA, "", "", null, null, "");

    private ServicioDoble servicio;
    private GestorListasEsperaCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioDoble();
        gestor = new GestorListasEsperaCliente(servicio);
    }

    // ---- Catálogos ----

    @Test
    @DisplayName("CP-CU15-02: tras cargar los catálogos se resuelven los nombres y la duración del tipo de prueba y los nombres de recurso; si no existen, texto por defecto y 30 minutos")
    void catalogos() {
        assertTrue(gestor.cargarCatalogos().exito());
        assertEquals("Resonancia", gestor.nombreTipoPrueba(5));
        assertEquals(45, gestor.duracionTipoPrueba(5));
        assertEquals("Prueba nº 99", gestor.nombreTipoPrueba(99));
        assertEquals(30, gestor.duracionTipoPrueba(99));
        assertEquals("Sala 1", gestor.nombreRecurso(1));
        assertEquals(1, gestor.tiposPrueba().size());
        assertEquals(1, gestor.recursos().size());
    }

    @Test
    @DisplayName("CP-CU15-49: si el servidor falla al cargar los catálogos se devuelve un error con su mensaje y no se rompe")
    void catalogosConError() {
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.SIN_CONEXION);
        var r = gestor.cargarCatalogos();
        assertFalse(r.exito());
        assertEquals(MensajesListasEspera.mensaje(CodigoError.SIN_CONEXION, null), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU15-27: solo se puede gestionar una entrada EN_ESPERA (RN-09); una entrada nula no")
    void puedeGestionar() {
        assertTrue(gestor.puedeGestionar(ENTRADA));
        assertFalse(gestor.puedeGestionar(ENTRADA.asignada(1, FECHA)));
        assertFalse(gestor.puedeGestionar(ENTRADA.retirada("Motivo", FECHA)));
        assertFalse(gestor.puedeGestionar(null));
    }

    // ---- 6.1 Consultar ----

    @Test
    @DisplayName("CP-CU15-02..06: buscar entrega los filtros al servicio con el DNI normalizado y el mensaje cuenta 0, 1 o N entradas (FA-04)")
    void buscar() {
        servicio.entradas = List.of();
        var vacia = gestor.buscar(new FiltroListaEsperaDTO(5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, " 12345678z "));
        assertEquals(new FiltroListaEsperaDTO(5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, "12345678Z"), servicio.filtro);
        assertTrue(vacia.exito());
        assertEquals("No se han encontrado entradas para los criterios indicados.", vacia.mensaje());
        servicio.entradas = List.of(ENTRADA);
        assertEquals("Se ha encontrado 1 entrada en la lista de espera.", gestor.buscar(null).mensaje());
        servicio.entradas = List.of(ENTRADA, ENTRADA);
        assertEquals("Se han encontrado 2 entradas en la lista de espera.",
                gestor.buscar(FiltroListaEsperaDTO.SIN_FILTROS).mensaje());
        assertNull(servicio.filtro.dniPaciente());
    }

    @Test
    @DisplayName("CP-CU15-08: un DNI con formato no válido se rechaza antes de llamar al servidor y se señala el campo dniPaciente (FA-01)")
    void buscarDniNoValido() {
        var r = gestor.buscar(new FiltroListaEsperaDTO(null, null, null, "1234"));
        assertFalse(r.exito());
        assertEquals(List.of("dniPaciente"), r.camposConError());
        assertEquals(0, servicio.llamadas);
    }

    // ---- 6.2 Registrar ----

    @Test
    @DisplayName("CP-CU15-09: registrar envía la solicitud, la prioridad y las observaciones recortadas y el mensaje confirma la entrada y la solicitud")
    void registrar() {
        servicio.entrada = ENTRADA;
        var r = gestor.registrar(" 45 ", Prioridad.URGENTE, "  Dolor  ");
        assertTrue(r.exito());
        assertEquals(new AltaListaEsperaRequestDTO(45L, Prioridad.URGENTE, "Dolor"), servicio.alta);
        assertEquals("Entrada nº 101 registrada en lista de espera para SOL-45.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU15-12: registrar sin prioridad la envía como null y 500 caracteres de observaciones son válidos")
    void registrarSinPrioridadYObservacionesLimite() {
        servicio.entrada = ENTRADA;
        assertTrue(gestor.registrar("45", null, "x".repeat(500)).exito());
        assertNull(servicio.alta.prioridad());
        assertTrue(gestor.registrar("45", null, null).exito());
        assertEquals("", servicio.alta.observaciones());
    }

    @Test
    @DisplayName("CP-CU15-13: registrar sin solicitud (vacía o solo espacios) se rechaza con CAMPO_OBLIGATORIO en idSolicitud sin llamar al servidor")
    void registrarSinSolicitud() {
        for (String vacio : new String[] {null, "", "   "}) {
            var r = gestor.registrar(vacio, null, "");
            assertFalse(r.exito());
            assertEquals(List.of("idSolicitud"), r.camposConError());
            assertEquals("Falta el campo obligatorio «ID de solicitud».", r.mensaje());
        }
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-14: registrar con una solicitud que no es un entero positivo (0, negativo, texto, decimal) se rechaza con CAMPO_NO_VALIDO")
    void registrarSolicitudNoValida() {
        for (String malo : new String[] {"0", "-1", "abc", "4.5", "SOL-45"}) {
            var r = gestor.registrar(malo, null, "");
            assertFalse(r.exito(), malo);
            assertEquals(List.of("idSolicitud"), r.camposConError(), malo);
        }
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-19: registrar con 501 caracteres de observaciones se rechaza y con varios campos mal el mensaje avisa de revisar los demás")
    void registrarObservacionesDemasiadoLargasYVariosErrores() {
        var r = gestor.registrar("45", null, "x".repeat(501));
        assertEquals(List.of("observaciones"), r.camposConError());
        var varios = gestor.registrar("abc", null, "x".repeat(501));
        assertEquals(List.of("idSolicitud", "observaciones"), varios.camposConError());
        assertTrue(varios.mensaje().endsWith("Revisa también los demás campos marcados."));
    }

    @Test
    @DisplayName("CP-CU15-15..18: los errores del servidor al registrar se traducen a su mensaje y señalan el campo idSolicitud o dniPaciente según el código")
    void registrarErroresDelServidor() {
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45");
        var duplicada = gestor.registrar("45", null, "");
        assertEquals(MensajesListasEspera.mensaje(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45"), duplicada.mensaje());
        assertEquals(List.of("idSolicitud"), duplicada.camposConError());
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.SOLICITUD_NO_ENCONTRADA);
        assertEquals(List.of("idSolicitud"), gestor.registrar("45", null, "").camposConError());
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.SOLICITUD_NO_MODIFICABLE);
        assertEquals(List.of("idSolicitud"), gestor.registrar("45", null, "").camposConError());
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.PACIENTE_DE_BAJA, "dniPaciente");
        var baja = gestor.registrar("45", null, "");
        assertEquals(MensajesListasEspera.mensaje(CodigoError.PACIENTE_DE_BAJA, "dniPaciente"), baja.mensaje());
    }

    // ---- 6.3 Cambiar prioridad ----

    @Test
    @DisplayName("CP-CU15-20/21: cambiar la prioridad envía el motivo recortado (1 y 255 caracteres válidos) y el mensaje muestra la prioridad nueva")
    void cambiarPrioridad() {
        servicio.entrada = ENTRADA.conPrioridad(Prioridad.PREFERENTE, "m");
        var r = gestor.cambiarPrioridad(101, Prioridad.PREFERENTE, " m ");
        assertTrue(r.exito());
        assertEquals(new CambiarPrioridadRequestDTO(101, Prioridad.PREFERENTE, "m"), servicio.cambio);
        assertEquals("Prioridad de la entrada nº 101 actualizada a Preferente.", r.mensaje());
        assertTrue(gestor.cambiarPrioridad(101, Prioridad.PREFERENTE, "m".repeat(255)).exito());
    }

    @Test
    @DisplayName("CP-CU15-22/23/25: cambiar la prioridad sin motivo, con 256 caracteres o sin prioridad se rechaza sin llamar al servidor")
    void cambiarPrioridadCamposNoValidos() {
        assertEquals(List.of("motivo"), gestor.cambiarPrioridad(101, Prioridad.URGENTE, "  ").camposConError());
        assertEquals(List.of("motivo"), gestor.cambiarPrioridad(101, Prioridad.URGENTE, null).camposConError());
        var largo = gestor.cambiarPrioridad(101, Prioridad.URGENTE, "m".repeat(256));
        assertEquals(List.of("motivo"), largo.camposConError());
        assertEquals(MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "motivo"), largo.mensaje());
        assertEquals(List.of("prioridad"), gestor.cambiarPrioridad(101, null, "Motivo").camposConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-24/26/27: PRIORIDAD_SIN_CAMBIO señala la prioridad y los errores de entrada inexistente o no modificable llegan con su mensaje (FA-05, FA-06)")
    void cambiarPrioridadErroresDelServidor() {
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.PRIORIDAD_SIN_CAMBIO);
        var igual = gestor.cambiarPrioridad(101, Prioridad.URGENTE, "Motivo");
        assertEquals(List.of("prioridad"), igual.camposConError());
        assertEquals("La nueva prioridad debe ser distinta a la actual.", igual.mensaje());
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA);
        assertEquals("No existe esa entrada en la lista de espera.",
                gestor.cambiarPrioridad(101, Prioridad.URGENTE, "Motivo").mensaje());
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        assertEquals("La entrada ya está asignada o retirada y es de solo lectura.",
                gestor.cambiarPrioridad(101, Prioridad.URGENTE, "Motivo").mensaje());
    }

    // ---- 6.4 Huecos y asignación ----

    @Test
    @DisplayName("CP-CU15-28/29: consultar huecos convierte las fechas dd/mm/aaaa y el mensaje cuenta 0 (FA-07), 1 o N huecos; desde = hasta es válido")
    void consultarHuecos() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        servicio.huecos = List.of();
        var vacio = gestor.consultarHuecos(101, 1, "15/12/2026", "15/12/2026");
        assertTrue(vacio.exito());
        assertEquals("No hay huecos disponibles para el recurso y rango de fechas indicados.", vacio.mensaje());
        assertEquals(List.of("101", "1", "2026-12-15", "2026-12-15"), servicio.argumentosHuecos);
        servicio.huecos = List.of(new HuecoDisponibleDTO(1, inicio, inicio.plusMinutes(45), 45));
        assertEquals("Hay 1 hueco disponible.", gestor.consultarHuecos(101, 1, "15/12/2026", "20/12/2026").mensaje());
        servicio.huecos = List.of(servicio.huecos.get(0), servicio.huecos.get(0));
        assertEquals("Hay 2 huecos disponibles.", gestor.consultarHuecos(101, 1, " 15/12/2026 ", "20/12/2026").mensaje());
    }

    @Test
    @DisplayName("CP-CU15-31/32/33: consultar huecos sin recurso o sin fechas, con fechas mal escritas o con hasta anterior a desde se rechaza señalando los campos")
    void consultarHuecosCamposNoValidos() {
        assertEquals(List.of("idRecurso"), gestor.consultarHuecos(101, null, "15/12/2026", "15/12/2026").camposConError());
        assertEquals(List.of("desde"), gestor.consultarHuecos(101, 1, "", "15/12/2026").camposConError());
        assertEquals(List.of("hasta"), gestor.consultarHuecos(101, 1, "15/12/2026", null).camposConError());
        assertEquals(List.of("desde", "hasta"), gestor.consultarHuecos(101, 1, "", " ").camposConError());
        assertEquals(List.of("desde"), gestor.consultarHuecos(101, 1, "2026-12-15", "15/12/2026").camposConError());
        assertEquals(List.of("desde"), gestor.consultarHuecos(101, 1, "31/02/2026", "15/12/2026").camposConError());
        var invertido = gestor.consultarHuecos(101, 1, "15/12/2026", "14/12/2026");
        assertEquals(List.of("hasta"), invertido.camposConError());
        assertEquals(MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "hasta"), invertido.mensaje());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-34: asignar un hueco envía recurso, inicio y duración y el mensaje indica la cita, la fecha y el recurso")
    void asignarHueco() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        gestor.cargarCatalogos();
        servicio.asignacion = new AsignacionHuecoResponseDTO(ENTRADA.asignada(300, inicio),
                new Cita(300, "12345678Z", 5, 1, inicio, 45, EstadoCita.PROGRAMADA, ""));
        var r = gestor.asignarHueco(101, 1, inicio, " 45 ");
        assertTrue(r.exito());
        assertEquals(new AsignarHuecoRequestDTO(101, 1, inicio, 45), servicio.asignar);
        assertEquals("Cita nº 300 asignada para el 15/12/2026 10:00 en Sala 1.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU15-35/36: asignar sin duración la envía como null y una duración 0, negativa o no numérica se rechaza (límite 1 válido)")
    void asignarHuecoDuracion() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        servicio.asignacion = new AsignacionHuecoResponseDTO(ENTRADA.asignada(300, inicio),
                new Cita(300, "12345678Z", 5, 1, inicio, 45, EstadoCita.PROGRAMADA, ""));
        assertTrue(gestor.asignarHueco(101, 1, inicio, "").exito());
        assertNull(servicio.asignar.duracionMinutos());
        assertTrue(gestor.asignarHueco(101, 1, inicio, "1").exito());
        int llamadasValidas = servicio.llamadas;
        for (String malo : new String[] {"0", "-5", "abc", "4.5"}) {
            var r = gestor.asignarHueco(101, 1, inicio, malo);
            assertFalse(r.exito(), malo);
            assertEquals(List.of("duracionMinutos"), r.camposConError(), malo);
        }
        assertEquals(llamadasValidas, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-34: asignar sin recurso o sin hueco elegido se rechaza señalando idRecurso e inicio")
    void asignarHuecoCamposObligatorios() {
        assertEquals(List.of("idRecurso", "inicio"), gestor.asignarHueco(101, null, null, "").camposConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-37..42: los errores al asignar (fuera de agenda, solapes, fuera de horario, fecha pasada, paciente de baja) llegan con su mensaje y señalan el campo inicio cuando procede (FA-08, FA-09)")
    void asignarHuecoErroresDelServidor() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        for (CodigoError c : List.of(CodigoError.FUERA_DE_AGENDA, CodigoError.FUERA_DE_HORARIO, CodigoError.FECHA_PASADA,
                CodigoError.SOLAPE_RECURSO, CodigoError.SOLAPE_PACIENTE)) {
            servicio.error = new ExcepcionServicioListasEspera(c, "12");
            var r = gestor.asignarHueco(101, 1, inicio, "");
            assertFalse(r.exito(), c.name());
            assertEquals(List.of("inicio"), r.camposConError(), c.name());
            assertEquals(MensajesListasEspera.mensaje(c, "12"), r.mensaje(), c.name());
        }
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.PACIENTE_DE_BAJA, "dniPaciente");
        var baja = gestor.asignarHueco(101, 1, inicio, "");
        assertEquals(List.of(), baja.camposConError());
        assertEquals(MensajesListasEspera.mensaje(CodigoError.PACIENTE_DE_BAJA, "dniPaciente"), baja.mensaje());
    }

    // ---- 6.5 Retirar ----

    @Test
    @DisplayName("CP-CU15-43: retirar envía el motivo recortado (255 caracteres válidos) y el mensaje confirma la retirada")
    void retirar() {
        servicio.entrada = ENTRADA.retirada("No acude", FECHA);
        var r = gestor.retirar(101, "  No acude ");
        assertTrue(r.exito());
        assertEquals(new RetirarEntradaRequestDTO(101, "No acude"), servicio.retirada);
        assertEquals("Entrada nº 101 retirada de la lista de espera.", r.mensaje());
        assertTrue(gestor.retirar(101, "m".repeat(255)).exito());
    }

    @Test
    @DisplayName("CP-CU15-44: retirar sin motivo o con 256 caracteres se rechaza sin llamar al servidor (FA-10)")
    void retirarMotivoNoValido() {
        assertEquals(List.of("motivo"), gestor.retirar(101, "").camposConError());
        assertEquals(List.of("motivo"), gestor.retirar(101, null).camposConError());
        assertEquals(List.of("motivo"), gestor.retirar(101, "m".repeat(256)).camposConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-45: retirar una entrada que ya no está en espera muestra el mensaje de solo lectura")
    void retirarNoModificable() {
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        assertEquals("La entrada ya está asignada o retirada y es de solo lectura.", gestor.retirar(101, "Motivo").mensaje());
    }

    @Test
    @DisplayName("CP-CU15-48: sin conexión (FA-11) cualquier operación devuelve el mensaje de falta de conexión, sin lanzar excepción")
    void sinConexion() {
        servicio.error = new ExcepcionServicioListasEspera(CodigoError.SIN_CONEXION);
        String esperado = MensajesListasEspera.mensaje(CodigoError.SIN_CONEXION, null);
        assertEquals(esperado, gestor.buscar(null).mensaje());
        assertEquals(esperado, gestor.registrar("45", null, "").mensaje());
        assertEquals(esperado, gestor.cambiarPrioridad(101, Prioridad.URGENTE, "Motivo").mensaje());
        assertEquals(esperado, gestor.consultarHuecos(101, 1, "15/12/2026", "15/12/2026").mensaje());
        assertEquals(esperado, gestor.asignarHueco(101, 1, LocalDateTime.of(2026, 12, 15, 10, 0), "").mensaje());
        assertEquals(esperado, gestor.retirar(101, "Motivo").mensaje());
    }

    // ---- Doble ----

    private static final class ServicioDoble implements IServicioListasEspera {
        List<EntradaListaEspera> entradas = List.of();
        List<HuecoDisponibleDTO> huecos = List.of();
        EntradaListaEspera entrada = ENTRADA;
        AsignacionHuecoResponseDTO asignacion;
        ExcepcionServicioListasEspera error;
        int llamadas;

        FiltroListaEsperaDTO filtro;
        AltaListaEsperaRequestDTO alta;
        CambiarPrioridadRequestDTO cambio;
        List<String> argumentosHuecos;
        AsignarHuecoRequestDTO asignar;
        RetirarEntradaRequestDTO retirada;

        private void entrar() {
            llamadas++;
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            entrar();
            return List.of(new TipoPrueba(5, "Resonancia", 45));
        }

        @Override
        public List<Recurso> listarRecursos() {
            return List.of(new Recurso(1, "Sala 1"));
        }

        @Override
        public List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO f) {
            filtro = f;
            entrar();
            return entradas;
        }

        @Override
        public EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req) {
            alta = req;
            entrar();
            return entrada;
        }

        @Override
        public EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req) {
            cambio = req;
            entrar();
            return entrada;
        }

        @Override
        public List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta) {
            argumentosHuecos = List.of(String.valueOf(idEntrada), String.valueOf(idRecurso), desde.toString(), hasta.toString());
            entrar();
            return huecos;
        }

        @Override
        public AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req) {
            asignar = req;
            entrar();
            return asignacion;
        }

        @Override
        public EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req) {
            retirada = req;
            entrar();
            return entrada;
        }
    }
}
