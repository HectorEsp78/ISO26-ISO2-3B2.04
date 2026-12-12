package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.dominio.ValidadorSeguimiento;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Implementación en memoria de {@link IServicioSeguimientos} para modo sin servidor y pruebas.
 */
public class ServicioSeguimientosEnMemoria implements IServicioSeguimientos {

    public static final int ANTELACION_DEFECTO_DIAS = 15;

    private final List<TipoPrueba> tiposPrueba;
    private final Set<String> pacientesActivos;
    private final Map<Long, PrescripcionSeguimiento> seguimientos = new LinkedHashMap<>();
    private final Map<Long, List<CicloSeguimiento>> ciclosPorSeguimiento = new LinkedHashMap<>();
    private final ValidadorSeguimiento validador = new ValidadorSeguimiento();
    private final Clock reloj;
    private long siguienteId = 201L;
    private long siguienteSolicitudId = 500L;

    public ServicioSeguimientosEnMemoria() {
        this(Clock.systemDefaultZone());
    }

    public ServicioSeguimientosEnMemoria(Clock reloj) {
        this.reloj = reloj;
        this.tiposPrueba = List.of(
                new TipoPrueba(1, "Radiografía de tórax", 15, "Sin preparación especial", false, false, true),
                new TipoPrueba(2, "TAC tórax", 20, "Ayuno de 4 horas", true, true, true),
                new TipoPrueba(3, "Ecografía abdominal", 15, "Ayuno de 6 horas", false, false, true),
                new TipoPrueba(4, "RMN craneal", 30, "Retirar objetos metálicos", true, true, true));
        this.pacientesActivos = Set.of("12345678Z", "87654321X", "44556677L", "11223344M");
    }

    public static ServicioSeguimientosEnMemoria conDatosDeEjemplo() {
        ServicioSeguimientosEnMemoria s = new ServicioSeguimientosEnMemoria();
        LocalDate hoy = LocalDate.now(s.reloj);
        LocalDateTime ahora = LocalDateTime.now(s.reloj).withSecond(0).withNano(0);

        PrescripcionSeguimiento s1 = new PrescripcionSeguimiento(
                s.siguienteId++, "12345678Z", "MED-001", 2,
                "Control evolutivo de nódulo pulmonar solitario",
                "Seguimiento semestral según protocolo clínico",
                Prioridad.PREFERENTE, 6, UnidadPeriodicidad.MESES,
                hoy.plusDays(3), hoy.plusMonths(6), hoy.plusYears(2), 4, 1,
                ahora.minusDays(2), EstadoSeguimiento.ACTIVO, null, null);
        s.seguimientos.put(s1.id(), s1);
        s.ciclosPorSeguimiento.put(s1.id(), new ArrayList<>(List.of(
                new CicloSeguimiento(s1.id(), 1, hoy.plusDays(3), s.siguienteSolicitudId++, ahora.minusDays(2)))));

        PrescripcionSeguimiento s2 = new PrescripcionSeguimiento(
                s.siguienteId++, "87654321X", "MED-001", 3,
                "Revisión ecográfica hepática",
                "Control trimestral",
                Prioridad.ORDINARIO, 3, UnidadPeriodicidad.MESES,
                hoy.plusDays(25), hoy.plusDays(25), null, null, 0,
                ahora.minusDays(1), EstadoSeguimiento.ACTIVO, null, null);
        s.seguimientos.put(s2.id(), s2);
        s.ciclosPorSeguimiento.put(s2.id(), new ArrayList<>());

        return s;
    }

    @Override
    public List<TipoPrueba> listarTiposPruebaActivos() {
        return tiposPrueba.stream().filter(TipoPrueba::activo).toList();
    }

    @Override
    public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
        LocalDate hoy = LocalDate.now(reloj);
        Optional<ErrorCampo> error = validador.validarPrescripcion(req, hoy);
        if (error.isPresent()) {
            throw new ExcepcionServicioSeguimientos(error.get().codigo(), error.get().campo());
        }
        String dni = Paciente.normalizarDni(req.dniPaciente());
        if (!pacientesActivos.contains(dni)) {
            throw new ExcepcionServicioSeguimientos(CodigoError.PACIENTE_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_DNI);
        }
        boolean tipoActivo = tiposPrueba.stream().anyMatch(t -> t.id() == req.idTipoPrueba() && t.activo());
        if (!tipoActivo) {
            throw new ExcepcionServicioSeguimientos(
                    CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA);
        }

        long id = siguienteId++;
        LocalDateTime ahora = LocalDateTime.now(reloj).withSecond(0).withNano(0);
        int revGen = 0;
        LocalDate proxima = req.fechaPrimeraRevision();
        EstadoSeguimiento estado = EstadoSeguimiento.ACTIVO;
        String motivoFin = null;
        LocalDateTime fechaFinEstado = null;
        List<CicloSeguimiento> ciclos = new ArrayList<>();

        if (!proxima.isAfter(hoy.plusDays(ANTELACION_DEFECTO_DIAS))) {
            revGen = 1;
            ciclos.add(new CicloSeguimiento(id, 1, proxima, siguienteSolicitudId++, ahora));
            LocalDate siguiente = validador.calcularSiguienteFecha(
                    proxima, req.intervaloPeriodicidad(), req.unidadPeriodicidad());
            boolean limiteRev = req.maxRevisiones() != null && revGen >= req.maxRevisiones();
            boolean limiteFecha = req.fechaFin() != null && siguiente.isAfter(req.fechaFin());
            if (limiteRev || limiteFecha) {
                estado = EstadoSeguimiento.FINALIZADO;
                proxima = null;
                motivoFin = "Límite de seguimiento alcanzado";
                fechaFinEstado = ahora;
            } else {
                proxima = siguiente;
            }
        }

        PrescripcionSeguimiento creada = new PrescripcionSeguimiento(
                id, dni, req.idMedico().strip(), req.idTipoPrueba(),
                req.indicacionClinica().strip(), req.justificacion().strip(),
                req.prioridad(), req.intervaloPeriodicidad(), req.unidadPeriodicidad(),
                req.fechaPrimeraRevision(), proxima, req.fechaFin(), req.maxRevisiones(),
                revGen, ahora, estado, motivoFin, fechaFinEstado);
        seguimientos.put(id, creada);
        ciclosPorSeguimiento.put(id, ciclos);
        return creada;
    }

    @Override
    public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
        Optional<ErrorCampo> errMed = validador.validarMedico(idMedico);
        if (errMed.isPresent()) {
            throw new ExcepcionServicioSeguimientos(errMed.get().codigo(), errMed.get().campo());
        }
        String medico = idMedico.strip();
        FiltroSeguimientosDTO f = filtro == null ? FiltroSeguimientosDTO.SIN_FILTROS : filtro;
        String dniFiltro = f.dniPaciente() == null || f.dniPaciente().isBlank()
                ? null : Paciente.normalizarDni(f.dniPaciente());

        return seguimientos.values().stream()
                .filter(s -> s.idMedico().equals(medico))
                .filter(s -> dniFiltro == null || s.dniPaciente().equals(dniFiltro))
                .filter(s -> f.idTipoPrueba() == null || s.idTipoPrueba() == f.idTipoPrueba())
                .filter(s -> f.estado() == null || s.estado() == f.estado())
                .sorted(Comparator
                        .comparing((PrescripcionSeguimiento s) -> s.estado() == EstadoSeguimiento.ACTIVO ? 0 : 1)
                        .thenComparing(PrescripcionSeguimiento::fechaProximaRevision,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(PrescripcionSeguimiento::fechaFinalizacion,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
        PrescripcionSeguimiento s = obtenerPropio(idMedico, idSeguimiento);
        return new DetalleSeguimientoDTO(s, ciclosPorSeguimiento.getOrDefault(idSeguimiento, List.of()));
    }

    @Override
    public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioSeguimientos(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_ID);
        }
        PrescripcionSeguimiento actual = obtenerPropio(req.idMedico(), req.idSeguimiento());
        if (!actual.estaActivo()) {
            throw new ExcepcionServicioSeguimientos(
                    CodigoError.SEGUIMIENTO_NO_MODIFICABLE, ProtocoloSeguimientos.CAMPO_ID);
        }
        Optional<ErrorCampo> errMotivo = validador.validarMotivoFinalizacion(req.motivo());
        if (errMotivo.isPresent()) {
            throw new ExcepcionServicioSeguimientos(errMotivo.get().codigo(), errMotivo.get().campo());
        }
        LocalDateTime ahora = LocalDateTime.now(reloj).withSecond(0).withNano(0);
        PrescripcionSeguimiento actualizada = new PrescripcionSeguimiento(
                actual.id(), actual.dniPaciente(), actual.idMedico(), actual.idTipoPrueba(),
                actual.indicacionClinica(), actual.justificacion(), actual.prioridad(),
                actual.intervaloPeriodicidad(), actual.unidadPeriodicidad(),
                actual.fechaPrimeraRevision(), null, actual.fechaFin(), actual.maxRevisiones(),
                actual.revisionesGeneradas(), actual.fechaPrescripcion(), EstadoSeguimiento.FINALIZADO,
                req.motivo().strip(), ahora);
        seguimientos.put(actual.id(), actualizada);
        return actualizada;
    }

    private PrescripcionSeguimiento obtenerPropio(String idMedico, long idSeguimiento) {
        Optional<ErrorCampo> errMed = validador.validarMedico(idMedico);
        if (errMed.isPresent()) {
            throw new ExcepcionServicioSeguimientos(errMed.get().codigo(), errMed.get().campo());
        }
        PrescripcionSeguimiento s = seguimientos.get(idSeguimiento);
        if (s == null || !s.idMedico().equals(idMedico.strip())) {
            throw new ExcepcionServicioSeguimientos(
                    CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID);
        }
        return s;
    }
}
