package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.CitaProximaRevision;
import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y serialización del protocolo de CU05 «Consultar pruebas de seguimiento»
 * (DEC-144). Usa el mismo formato y escape que {@link Protocolo} (DEC-057).
 *
 * <ul>
 *   <li>{@code CONSULTAR_SEGUIMIENTOS_PACIENTE;dni} → {@code OK;n;<seguimiento>…}</li>
 *   <li>{@code OBTENER_SEGUIMIENTO_PACIENTE;dni;idSeguimiento} →
 *       {@code OK;<seguimiento>;n;<revision>…}</li>
 * </ul>
 *
 * <p>El seguimiento tiene 21 campos y cada revisión 9. Las fechas son {@code aaaa-mm-dd} y las
 * fechas con hora {@code aaaa-mm-ddThh:mm}. Los campos opcionales van vacíos.</p>
 */
public final class ProtocoloConsultaSeguimientos {

    public static final String CONSULTAR_SEGUIMIENTOS_PACIENTE = "CONSULTAR_SEGUIMIENTOS_PACIENTE";
    public static final String OBTENER_SEGUIMIENTO_PACIENTE = "OBTENER_SEGUIMIENTO_PACIENTE";

    public static final int CAMPOS_SEGUIMIENTO = 21;
    public static final int CAMPOS_REVISION = 9;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_DNI = "dni";
    public static final String CAMPO_ID_SEGUIMIENTO = "idSeguimiento";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloConsultaSeguimientos() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListar(String dni) {
        return Protocolo.componer(CONSULTAR_SEGUIMIENTOS_PACIENTE, texto(dni));
    }

    public static String peticionDetalle(String dni, long idSeguimiento) {
        return Protocolo.componer(OBTENER_SEGUIMIENTO_PACIENTE, texto(dni), String.valueOf(idSeguimiento));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;n;<seguimiento>…}. */
    public static String respuestaListado(List<SeguimientoPaciente> seguimientos) {
        List<String> campos = new ArrayList<>(2 + seguimientos.size() * CAMPOS_SEGUIMIENTO);
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(seguimientos.size()));
        for (SeguimientoPaciente s : seguimientos) {
            campos.addAll(camposSeguimiento(s));
        }
        return Protocolo.componer(campos);
    }

    /** {@code OK;<seguimiento>;n;<revision>…}. */
    public static String respuestaDetalle(DetalleSeguimientoPaciente detalle) {
        List<String> campos = new ArrayList<>(3 + detalle.revisiones().size() * CAMPOS_REVISION);
        campos.add(Protocolo.OK);
        campos.addAll(camposSeguimiento(detalle.seguimiento()));
        campos.add(String.valueOf(detalle.revisiones().size()));
        for (RevisionSeguimiento r : detalle.revisiones()) {
            campos.addAll(camposRevision(r));
        }
        return Protocolo.componer(campos);
    }

    // ---- Serialización de elementos ----

    public static List<String> camposSeguimiento(SeguimientoPaciente s) {
        PrescripcionSeguimiento p = s.prescripcion();
        CitaProximaRevision c = s.citaProximaRevision();
        return List.of(
                String.valueOf(p.id()),
                s.tipoPrueba(),
                p.prioridad().name(),
                String.valueOf(p.intervaloPeriodicidad()),
                p.unidadPeriodicidad().name(),
                fecha(p.fechaPrimeraRevision()),
                fecha(s.fechaProximaRevisionMostrada()),
                fecha(p.fechaFin()),
                p.maxRevisiones() == null ? "" : p.maxRevisiones().toString(),
                String.valueOf(p.revisionesGeneradas()),
                p.estado().name(),
                texto(p.motivoFinalizacion()),
                fechaHora(p.fechaFinalizacion()),
                fecha(s.fechaUltimaRealizacion()),
                s.estadoRevision().name(),
                c == null ? "" : String.valueOf(c.idCita()),
                c == null ? "" : fechaHora(c.inicio()),
                c == null ? "" : String.valueOf(c.idRecurso()),
                c == null ? "" : c.recurso(),
                texto(p.indicacionClinica()),
                texto(p.justificacion()));
    }

    public static List<String> camposRevision(RevisionSeguimiento r) {
        CicloSeguimiento ciclo = r.ciclo();
        Cita cita = r.cita();
        return List.of(
                String.valueOf(ciclo.numeroCiclo()),
                fecha(ciclo.fechaPrevista()),
                String.valueOf(ciclo.idSolicitud()),
                r.estadoSolicitud() == null ? "" : r.estadoSolicitud().name(),
                cita == null ? "" : String.valueOf(cita.id()),
                cita == null ? "" : fechaHora(cita.inicio()),
                cita == null ? "" : cita.estado().name(),
                cita == null ? "" : String.valueOf(cita.idRecurso()),
                r.recurso());
    }

    // ---- Deserialización (la usa el cliente) ----

    /**
     * Lista de seguimientos de una respuesta {@code OK;n;…} (campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<SeguimientoPaciente> seguimientosDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de seguimientos");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de seguimientos no válido", e);
        }
        if (n < 0 || campos.size() != 1 + n * CAMPOS_SEGUIMIENTO) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " seguimientos");
        }
        List<SeguimientoPaciente> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(seguimientoDesdeCampos(campos.subList(1 + i * CAMPOS_SEGUIMIENTO,
                    1 + (i + 1) * CAMPOS_SEGUIMIENTO)));
        }
        return lista;
    }

    /**
     * Detalle de una respuesta {@code OK;<seguimiento>;n;…} (campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static DetalleSeguimientoPaciente detalleDesdeCampos(List<String> campos) {
        if (campos.size() < CAMPOS_SEGUIMIENTO + 1) {
            throw new IllegalArgumentException("Faltan campos en el detalle del seguimiento");
        }
        SeguimientoPaciente seguimiento = seguimientoDesdeCampos(campos.subList(0, CAMPOS_SEGUIMIENTO));
        int n;
        try {
            n = Integer.parseInt(campos.get(CAMPOS_SEGUIMIENTO));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de revisiones no válido", e);
        }
        if (n < 0 || campos.size() != CAMPOS_SEGUIMIENTO + 1 + n * CAMPOS_REVISION) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " revisiones");
        }
        List<RevisionSeguimiento> revisiones = new ArrayList<>(n);
        int base = CAMPOS_SEGUIMIENTO + 1;
        for (int i = 0; i < n; i++) {
            revisiones.add(revisionDesdeCampos(campos.subList(base + i * CAMPOS_REVISION,
                    base + (i + 1) * CAMPOS_REVISION)));
        }
        return new DetalleSeguimientoPaciente(seguimiento, revisiones);
    }

    public static SeguimientoPaciente seguimientoDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_SEGUIMIENTO) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_SEGUIMIENTO + " campos y hay " + c.size());
        }
        try {
            PrescripcionSeguimiento prescripcion = new PrescripcionSeguimiento(
                    Long.parseLong(c.get(0)),
                    "",
                    "",
                    0,
                    c.get(19),
                    c.get(20),
                    Prioridad.valueOf(c.get(2)),
                    Integer.parseInt(c.get(3)),
                    UnidadPeriodicidad.valueOf(c.get(4)),
                    LocalDate.parse(c.get(5)),
                    fechaOpcional(c.get(6)),
                    fechaOpcional(c.get(7)),
                    enteroOpcional(c.get(8)),
                    Integer.parseInt(c.get(9)),
                    null,
                    EstadoSeguimiento.valueOf(c.get(10)),
                    vacio(c.get(11)) ? null : c.get(11),
                    fechaHoraOpcional(c.get(12)));
            CitaProximaRevision cita = vacio(c.get(15)) ? null : new CitaProximaRevision(
                    Long.parseLong(c.get(15)),
                    fechaHoraOpcional(c.get(16)),
                    vacio(c.get(17)) ? 0 : Integer.parseInt(c.get(17)),
                    c.get(18));
            return new SeguimientoPaciente(prescripcion, c.get(1), fechaOpcional(c.get(6)),
                    fechaOpcional(c.get(13)), EstadoRevisionSeguimiento.valueOf(c.get(14)), cita);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Seguimiento del paciente no válido", e);
        }
    }

    public static RevisionSeguimiento revisionDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_REVISION) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_REVISION + " campos y hay " + c.size());
        }
        try {
            CicloSeguimiento ciclo = new CicloSeguimiento(
                    0L,
                    Integer.parseInt(c.get(0)),
                    LocalDate.parse(c.get(1)),
                    Long.parseLong(c.get(2)),
                    null);
            EstadoSolicitud estado = vacio(c.get(3)) ? null : EstadoSolicitud.valueOf(c.get(3));
            Cita cita = null;
            if (!vacio(c.get(4))) {
                cita = new Cita(
                        Long.parseLong(c.get(4)),
                        "",
                        0,
                        vacio(c.get(7)) ? 0 : Integer.parseInt(c.get(7)),
                        fechaHoraOpcional(c.get(5)),
                        0,
                        vacio(c.get(6)) ? null : EstadoCita.valueOf(c.get(6)),
                        "");
            }
            return new RevisionSeguimiento(ciclo, estado, cita, c.get(8));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Revisión de seguimiento no válida", e);
        }
    }

    // ---- Auxiliares ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isEmpty();
    }

    private static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }

    private static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    private static LocalDate fechaOpcional(String texto) {
        return vacio(texto) ? null : LocalDate.parse(texto);
    }

    private static LocalDateTime fechaHoraOpcional(String texto) {
        return vacio(texto) ? null : LocalDateTime.parse(texto, FECHA_HORA);
    }

    private static Integer enteroOpcional(String texto) {
        return vacio(texto) ? null : Integer.valueOf(texto);
    }
}
