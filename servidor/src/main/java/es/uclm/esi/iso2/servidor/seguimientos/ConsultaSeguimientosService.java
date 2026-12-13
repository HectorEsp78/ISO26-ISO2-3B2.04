package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.CitaProximaRevision;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorConsultaSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU05 «Consultar pruebas de seguimiento» (DEC-143 a DEC-146).
 *
 * <p>Reutiliza sin modificar el listado de seguimientos del paciente de CU07
 * ({@link ISeguimientoService#listarSeguimientosPaciente(String)}), la comprobación de paciente
 * de CU12 ({@link IPacienteService#comprobar(String)}) y los recursos de CU13
 * ({@link ICitaService#listarRecursos()}).</p>
 */
public class ConsultaSeguimientosService implements IConsultaSeguimientosService {

    private final ISeguimientoService seguimientos;
    private final IPacienteService pacientes;
    private final ICitaService citas;
    private final IConsultaSeguimientosDAO dao;
    private final Clock reloj;

    public ConsultaSeguimientosService(ISeguimientoService seguimientos, IPacienteService pacientes,
            ICitaService citas, IConsultaSeguimientosDAO dao, Clock reloj) {
        this.seguimientos = seguimientos;
        this.pacientes = pacientes;
        this.citas = citas;
        this.dao = dao;
        this.reloj = reloj;
    }

    @Override
    public List<SeguimientoPaciente> listar(String dniPaciente) {
        String paciente = pacienteActivo(dniPaciente);
        LocalDate hoy = LocalDate.now(reloj);
        List<Recurso> recursos = citas.listarRecursos();
        List<SeguimientoPaciente> resultado = new ArrayList<>();
        for (PrescripcionSeguimiento p : seguimientos.listarSeguimientosPaciente(paciente)) {
            DatosConsultaSeguimiento datos = dao.datosSeguimiento(p.id());
            resultado.add(construir(p, datos, conRecursos(datos.revisiones(), recursos), hoy));
        }
        resultado.sort(ConsultaSeguimientosService::comparar);
        return resultado;
    }

    @Override
    public DetalleSeguimientoPaciente obtener(String dniPaciente, long idSeguimiento) {
        String paciente = pacienteActivo(dniPaciente);
        comprobar(ValidadorConsultaSeguimientos.validarId(idSeguimiento));
        LocalDate hoy = LocalDate.now(reloj);
        PrescripcionSeguimiento encontrado = seguimientos.listarSeguimientosPaciente(paciente).stream()
                .filter(p -> p.id() == idSeguimiento)
                .findFirst()
                .orElseThrow(() -> new ConsultaSeguimientosException(CodigoError.SEGUIMIENTO_NO_ENCONTRADO));
        DatosConsultaSeguimiento datos = dao.datosSeguimiento(idSeguimiento);
        List<RevisionSeguimiento> revisiones = conRecursos(datos.revisiones(), citas.listarRecursos());
        return new DetalleSeguimientoPaciente(construir(encontrado, datos, revisiones, hoy), revisiones);
    }

    /**
     * Valida el DNI, comprueba que el paciente existe y no está de baja y devuelve el DNI
     * normalizado (misma comprobación que CU03 y CU13).
     */
    private String pacienteActivo(String dni) {
        comprobar(ValidadorConsultaSeguimientos.validarDni(dni));
        String normalizado = Paciente.normalizarDni(dni);
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(normalizado);
        } catch (PacienteException e) {
            throw new ConsultaSeguimientosException(e.codigo());
        }
        if (estado == EstadoPaciente.BAJA) {
            throw new ConsultaSeguimientosException(CodigoError.PACIENTE_DE_BAJA);
        }
        return normalizado;
    }

    private static SeguimientoPaciente construir(PrescripcionSeguimiento p, DatosConsultaSeguimiento datos,
            List<RevisionSeguimiento> revisiones, LocalDate hoy) {
        Optional<RevisionSeguimiento> vigente = revisionVigente(revisiones);
        EstadoRevisionSeguimiento estado = estadoRevision(p, vigente, hoy);
        LocalDate proxima = vigente.map(r -> r.ciclo().fechaPrevista()).orElse(p.fechaProximaRevision());
        CitaProximaRevision cita = vigente.filter(RevisionSeguimiento::tieneCitaProgramada)
                .map(r -> new CitaProximaRevision(r.cita().id(), r.cita().inicio(), r.cita().idRecurso(), r.recurso()))
                .orElse(null);
        return new SeguimientoPaciente(p, datos.tipoPrueba(), proxima, datos.ultimaRealizacion(), estado, cita);
    }

    /**
     * Revisión vigente: la del ciclo de mayor {@code numeroCiclo} cuya solicitud no esté
     * {@code REALIZADA} ni {@code CANCELADA} (DEC-145).
     */
    private static Optional<RevisionSeguimiento> revisionVigente(List<RevisionSeguimiento> revisiones) {
        return revisiones.stream()
                .filter(r -> r.estadoSolicitud() != EstadoSolicitud.REALIZADA
                        && r.estadoSolicitud() != EstadoSolicitud.CANCELADA)
                .max(Comparator.comparingInt(r -> r.ciclo().numeroCiclo()));
    }

    private static EstadoRevisionSeguimiento estadoRevision(PrescripcionSeguimiento p,
            Optional<RevisionSeguimiento> vigente, LocalDate hoy) {
        if (p.estado() == EstadoSeguimiento.FINALIZADO) {
            return EstadoRevisionSeguimiento.FINALIZADO;
        }
        if (vigente.isEmpty()) {
            return p.estaActivo() ? EstadoRevisionSeguimiento.NO_GENERADA
                    : EstadoRevisionSeguimiento.FINALIZADO;
        }
        RevisionSeguimiento r = vigente.get();
        if (r.tieneCitaProgramada()) {
            return EstadoRevisionSeguimiento.CON_CITA;
        }
        return r.ciclo().fechaPrevista().isAfter(hoy)
                ? EstadoRevisionSeguimiento.SIN_CITA
                : EstadoRevisionSeguimiento.PENDIENTE_DE_CITA;
    }

    private static List<RevisionSeguimiento> conRecursos(List<RevisionSeguimiento> revisiones,
            List<Recurso> recursos) {
        List<RevisionSeguimiento> resultado = new ArrayList<>(revisiones.size());
        for (RevisionSeguimiento r : revisiones) {
            resultado.add(new RevisionSeguimiento(r.ciclo(), r.estadoSolicitud(), r.cita(),
                    nombreRecurso(recursos, r.cita())));
        }
        return resultado;
    }

    private static String nombreRecurso(List<Recurso> recursos, Cita cita) {
        if (cita == null) {
            return "";
        }
        for (Recurso r : recursos) {
            if (r.id() == cita.idRecurso()) {
                return r.nombre();
            }
        }
        return "";
    }

    /**
     * ACTIVO primero por próxima revisión ascendente; FINALIZADO después por fecha de
     * finalización descendente (DEC-145).
     */
    private static int comparar(SeguimientoPaciente a, SeguimientoPaciente b) {
        boolean aActivo = a.prescripcion().estaActivo();
        boolean bActivo = b.prescripcion().estaActivo();
        if (aActivo != bActivo) {
            return aActivo ? -1 : 1;
        }
        if (aActivo) {
            return Comparator.nullsLast(LocalDate::compareTo)
                    .compare(a.fechaProximaRevisionMostrada(), b.fechaProximaRevisionMostrada());
        }
        return Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())
                .compare(a.prescripcion().fechaFinalizacion(), b.prescripcion().fechaFinalizacion());
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ConsultaSeguimientosException(e.codigo(), e.campo());
        });
    }
}
