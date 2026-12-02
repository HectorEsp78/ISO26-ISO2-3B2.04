package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorSolicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de solicitudes sin red ni base de datos (DEC-059 y DEC-081).
 *
 * <p>Aplica las mismas reglas y devuelve los mismos errores que el servidor (DEC-083), de modo que
 * sirve para las pruebas y para usar la interfaz sin servidor. Usa el catálogo de ejemplo de
 * DEC-047 y los mismos pacientes que {@code 02_datos.sql}; los datos se pierden al cerrar el
 * cliente.</p>
 */
public class ServicioSolicitudesEnMemoria implements ServicioSolicitudes {

    private final Clock reloj;
    private final ValidadorSolicitud validador = new ValidadorSolicitud();
    private final Map<Integer, TipoPrueba> catalogo = new LinkedHashMap<>();
    private final Map<String, EstadoPaciente> pacientes = new LinkedHashMap<>();
    private final Map<Long, Solicitud> solicitudes = new LinkedHashMap<>();
    private long siguienteSolicitud = 1;

    public ServicioSolicitudesEnMemoria() {
        this(Clock.systemDefaultZone());
    }

    public ServicioSolicitudesEnMemoria(Clock reloj) {
        this.reloj = reloj;
        catalogo.put(1, new TipoPrueba(1, "Radiografía de tórax", 15, "No requiere preparación", false, false, true));
        catalogo.put(2, new TipoPrueba(2, "Ecografía abdominal", 30, "Ayuno de 6 horas", false, false, true));
        catalogo.put(3, new TipoPrueba(3, "Mamografía", 20, "No usar desodorante el día de la prueba", false, false,
                true));
        catalogo.put(4, new TipoPrueba(4, "TAC craneal", 30, "Retirar objetos metálicos", true, true, true));
        catalogo.put(5, new TipoPrueba(5, "Resonancia magnética de rodilla", 45, "Retirar objetos metálicos", false,
                true, true));
        pacientes.put("12345678Z", EstadoPaciente.ACTIVO);
        pacientes.put("X1234567L", EstadoPaciente.ACTIVO);
        pacientes.put("87654321X", EstadoPaciente.BAJA);
    }

    /** Servicio con dos solicitudes de ejemplo del médico indicado, para probar la interfaz. */
    public static ServicioSolicitudesEnMemoria conDatosDeEjemplo(String idMedico) {
        ServicioSolicitudesEnMemoria servicio = new ServicioSolicitudesEnMemoria();
        servicio.crear(idMedico, new DatosSolicitud("12345678Z", 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE));
        servicio.crear(idMedico, new DatosSolicitud("X1234567L", 2, "Dolor abdominal", "Estudio del dolor",
                Prioridad.PREFERENTE));
        return servicio;
    }

    /** Añade o sustituye un tipo de prueba del catálogo (útil para preparar las pruebas). */
    public synchronized void anadirTipo(TipoPrueba tipo) {
        catalogo.put(tipo.id(), tipo);
    }

    /** Añade o sustituye el estado de un paciente (útil para preparar las pruebas). */
    public synchronized void anadirPaciente(String dni, EstadoPaciente estado) {
        pacientes.put(Paciente.normalizarDni(dni), estado);
    }

    @Override
    public synchronized List<TipoPrueba> listarTiposPruebaActivos() {
        return catalogo.values().stream()
                .filter(TipoPrueba::activo)
                .sorted(Comparator.comparingInt(TipoPrueba::id))
                .toList();
    }

    @Override
    public synchronized Solicitud crear(String idMedico, DatosSolicitud datos) {
        lanzarSiHayError(validador.validar(idMedico, datos));
        DatosSolicitud d = validador.normalizar(datos);
        String medico = validador.normalizar(idMedico);
        comprobarPaciente(d.dniPaciente());
        TipoPrueba tipo = catalogo.get(d.idTipoPrueba());
        if (tipo == null) {
            throw new ExcepcionServicioSolicitudes(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
        }
        if (!tipo.activo()) {
            throw new ExcepcionServicioSolicitudes(CodigoError.TIPO_PRUEBA_INACTIVO,
                    ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, null);
        }
        Solicitud nueva = new Solicitud(siguienteSolicitud++, d.dniPaciente(), medico, d.idTipoPrueba(),
                d.indicacionClinica(), d.justificacion(), d.prioridad(), ahora(),
                EstadoSolicitud.PENDIENTE_DE_CITAR, null);
        solicitudes.put(nueva.id(), nueva);
        return nueva;
    }

    @Override
    public synchronized Solicitud obtener(String idMedico, long idSolicitud) {
        Solicitud solicitud = solicitudes.get(idSolicitud);
        if (solicitud == null) {
            throw new ExcepcionServicioSolicitudes(CodigoError.SOLICITUD_NO_ENCONTRADA);
        }
        return solicitud;
    }

    @Override
    public synchronized List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
        lanzarSiHayError(validador.validarMedico(idMedico));
        String medico = validador.normalizar(idMedico);
        FiltroSolicitudes f = filtro == null ? FiltroSolicitudes.SIN_FILTROS : filtro;
        if (f.desde() != null && f.hasta() != null && f.hasta().isBefore(f.desde())) {
            throw new ExcepcionServicioSolicitudes(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloSolicitudes.CAMPO_HASTA, null);
        }
        String dni = f.dniPaciente() == null ? "" : Paciente.normalizarDni(f.dniPaciente());
        return solicitudes.values().stream()
                .filter(s -> s.idMedico().equals(medico))
                .filter(s -> dni.isEmpty() || s.dniPaciente().equals(dni))
                .filter(s -> f.estado() == null || s.estado() == f.estado())
                .filter(s -> f.desde() == null || !s.fechaSolicitud().toLocalDate().isBefore(f.desde()))
                .filter(s -> f.hasta() == null || !s.fechaSolicitud().toLocalDate().isAfter(f.hasta()))
                .sorted(Comparator.comparing(Solicitud::fechaSolicitud).thenComparingLong(Solicitud::id))
                .toList();
    }

    // ---- Auxiliares ----

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
    }

    private void comprobarPaciente(String dni) {
        EstadoPaciente estado = pacientes.get(dni);
        if (estado == null) {
            throw new ExcepcionServicioSolicitudes(CodigoError.PACIENTE_NO_ENCONTRADO,
                    ProtocoloSolicitudes.CAMPO_DNI, null);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new ExcepcionServicioSolicitudes(CodigoError.PACIENTE_DE_BAJA,
                    ProtocoloSolicitudes.CAMPO_DNI, null);
        }
    }

    private static void lanzarSiHayError(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ExcepcionServicioSolicitudes(e.codigo(), e.campo(), null);
        });
    }
}
