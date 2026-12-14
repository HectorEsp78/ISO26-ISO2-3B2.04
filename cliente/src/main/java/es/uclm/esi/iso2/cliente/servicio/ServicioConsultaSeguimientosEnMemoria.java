package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.dominio.ValidadorConsultaSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consulta de seguimientos simulada en memoria, para probar el cliente sin servidor (modo
 * {@code memoria}, DEC-059). Aplica las mismas reglas que el servidor: DNI válido, paciente
 * registrado y activo y seguimiento del propio paciente.
 */
public class ServicioConsultaSeguimientosEnMemoria implements IServicioConsultaSeguimientos {

    /** Paciente de ejemplo con dos seguimientos. */
    public static final String PACIENTE_EJEMPLO = "12345678Z";
    /** Paciente de ejemplo sin seguimientos. */
    public static final String PACIENTE_SIN_SEGUIMIENTOS = "X1234567L";
    /** Paciente de ejemplo dado de baja. */
    public static final String PACIENTE_DE_BAJA = "87654321X";

    private final Map<String, List<SeguimientoPaciente>> seguimientos = new HashMap<>();
    private final Map<Long, List<RevisionSeguimiento>> revisiones = new HashMap<>();
    private final Set<String> deBaja;

    public ServicioConsultaSeguimientosEnMemoria(Map<String, List<SeguimientoPaciente>> seguimientos,
            Map<Long, List<RevisionSeguimiento>> revisiones, Set<String> deBaja) {
        seguimientos.forEach((dni, lista) -> this.seguimientos.put(dni, List.copyOf(lista)));
        revisiones.forEach((id, lista) -> this.revisiones.put(id, List.copyOf(lista)));
        this.deBaja = Set.copyOf(deBaja);
    }

    /** Datos de ejemplo para el modo sin servidor. */
    public static ServicioConsultaSeguimientosEnMemoria conDatosDeEjemplo() {
        SeguimientoPaciente tac = seguimiento(1, "TAC craneal", LocalDate.of(2027, 5, 15),
                LocalDate.of(2026, 11, 15), EstadoRevisionSeguimiento.SIN_CITA,
                LocalDate.of(2026, 5, 15), LocalDate.of(2027, 5, 15), EstadoSeguimiento.ACTIVO, null, null);
        SeguimientoPaciente eco = seguimiento(2, "Ecografía abdominal", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 9, 1), EstadoRevisionSeguimiento.PENDIENTE_DE_CITA,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 1), EstadoSeguimiento.ACTIVO, null, null);
        SeguimientoPaciente rx = seguimiento(3, "Radiografía de tórax", LocalDate.of(2026, 12, 20),
                null, EstadoRevisionSeguimiento.CON_CITA,
                LocalDate.of(2025, 12, 20), LocalDate.of(2026, 12, 20), EstadoSeguimiento.ACTIVO,
                new es.uclm.esi.iso2.comun.dominio.CitaProximaRevision(20,
                        LocalDateTime.of(2026, 12, 20, 9, 30), 2, "Sala 1"), null);
        SeguimientoPaciente fin = seguimiento(4, "Resonancia lumbar", null, LocalDate.of(2026, 6, 20),
                EstadoRevisionSeguimiento.FINALIZADO, LocalDate.of(2025, 12, 20),
                LocalDate.of(2026, 6, 20), EstadoSeguimiento.FINALIZADO, null,
                LocalDateTime.of(2026, 7, 1, 10, 0));

        Map<Long, List<RevisionSeguimiento>> revisiones = new HashMap<>();
        revisiones.put(1L, List.of(
                revision(1, LocalDate.of(2026, 5, 15), 45, EstadoSolicitud.REALIZADA,
                        cita(11, LocalDateTime.of(2026, 5, 15, 9, 0), EstadoCita.REALIZADA), "Sala 1"),
                revision(2, LocalDate.of(2026, 11, 15), 67, EstadoSolicitud.REALIZADA,
                        cita(12, LocalDateTime.of(2026, 11, 15, 10, 30), EstadoCita.REALIZADA), "Sala 1"),
                revision(3, LocalDate.of(2027, 5, 15), 89, EstadoSolicitud.PENDIENTE_DE_CITAR, null, "")));
        revisiones.put(2L, List.of(
                revision(1, LocalDate.of(2026, 12, 1), 90, EstadoSolicitud.PENDIENTE_DE_CITAR, null, "")));
        revisiones.put(3L, List.of(
                revision(1, LocalDate.of(2026, 12, 20), 91, EstadoSolicitud.CITADA,
                        cita(20, LocalDateTime.of(2026, 12, 20, 9, 30), EstadoCita.PROGRAMADA), "Sala 1")));
        revisiones.put(4L, List.of(
                revision(1, LocalDate.of(2026, 6, 20), 92, EstadoSolicitud.REALIZADA, null, "")));

        return new ServicioConsultaSeguimientosEnMemoria(
                Map.of(PACIENTE_EJEMPLO, List.of(tac, eco, rx, fin),
                        PACIENTE_SIN_SEGUIMIENTOS, List.of(),
                        PACIENTE_DE_BAJA, List.of()),
                revisiones, Set.of(PACIENTE_DE_BAJA));
    }

    @Override
    public List<SeguimientoPaciente> listar(String dni) {
        return seguimientosDe(dni);
    }

    @Override
    public DetalleSeguimientoPaciente obtener(String dni, long idSeguimiento) {
        SeguimientoPaciente seguimiento = seguimientosDe(dni).stream()
                .filter(s -> s.id() == idSeguimiento)
                .findFirst()
                .orElseThrow(() -> new ExcepcionServicioConsultaSeguimientos(
                        CodigoError.SEGUIMIENTO_NO_ENCONTRADO));
        return new DetalleSeguimientoPaciente(seguimiento,
                revisiones.getOrDefault(idSeguimiento, List.of()));
    }

    private List<SeguimientoPaciente> seguimientosDe(String dni) {
        ValidadorConsultaSeguimientos.validarDni(dni).ifPresent(e -> {
            throw new ExcepcionServicioConsultaSeguimientos(e.codigo(), e.campo(), null);
        });
        String normalizado = Paciente.normalizarDni(dni);
        List<SeguimientoPaciente> lista = seguimientos.get(normalizado);
        if (lista == null) {
            throw new ExcepcionServicioConsultaSeguimientos(CodigoError.PACIENTE_NO_ENCONTRADO);
        }
        if (deBaja.contains(normalizado)) {
            throw new ExcepcionServicioConsultaSeguimientos(CodigoError.PACIENTE_DE_BAJA);
        }
        return lista;
    }

    private static SeguimientoPaciente seguimiento(long id, String tipo, LocalDate proxima,
            LocalDate ultima, EstadoRevisionSeguimiento estadoRevision, LocalDate primera,
            LocalDate proximaCiclo, EstadoSeguimiento estado,
            es.uclm.esi.iso2.comun.dominio.CitaProximaRevision cita, LocalDateTime fechaFin) {
        PrescripcionSeguimiento p = new PrescripcionSeguimiento(id, PACIENTE_EJEMPLO, "medico1", 1,
                "Indicación clínica", "Justificación", Prioridad.PREFERENTE, 6,
                UnidadPeriodicidad.MESES, primera, proximaCiclo, null, 4, 3,
                LocalDateTime.of(2026, 1, 1, 10, 0), estado, null, fechaFin);
        return new SeguimientoPaciente(p, tipo, proxima, ultima, estadoRevision, cita);
    }

    private static RevisionSeguimiento revision(int numero, LocalDate fecha, long idSolicitud,
            EstadoSolicitud estado, Cita cita, String recurso) {
        return new RevisionSeguimiento(new CicloSeguimiento(0L, numero, fecha, idSolicitud,
                LocalDateTime.of(2026, 1, 1, 10, 0)), estado, cita, recurso);
    }

    private static Cita cita(long id, LocalDateTime inicio, EstadoCita estado) {
        return new Cita(id, PACIENTE_EJEMPLO, 1, 2, inicio, 30, estado, "");
    }
}
