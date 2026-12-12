package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y serialización del protocolo TCP para CU07 «Prescribir prueba de seguimiento»
 * (DEC-039 y DEC-057).
 */
public final class ProtocoloSeguimientos {

    public static final String PRESCRIBIR_SEGUIMIENTO = "PRESCRIBIR_SEGUIMIENTO";
    public static final String BUSCAR_SEGUIMIENTOS = "BUSCAR_SEGUIMIENTOS";
    public static final String OBTENER_SEGUIMIENTO = "OBTENER_SEGUIMIENTO";
    public static final String FINALIZAR_SEGUIMIENTO = "FINALIZAR_SEGUIMIENTO";

    public static final int CAMPOS_SEGUIMIENTO = 18;
    public static final int CAMPOS_CICLO = 5;

    public static final String CAMPO_ID = "idSeguimiento";
    public static final String CAMPO_MEDICO = ProtocoloSolicitudes.CAMPO_MEDICO;
    public static final String CAMPO_DNI = ProtocoloSolicitudes.CAMPO_DNI;
    public static final String CAMPO_TIPO_PRUEBA = ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA;
    public static final String CAMPO_INDICACION = ProtocoloSolicitudes.CAMPO_INDICACION;
    public static final String CAMPO_JUSTIFICACION = ProtocoloSolicitudes.CAMPO_JUSTIFICACION;
    public static final String CAMPO_PRIORIDAD = ProtocoloSolicitudes.CAMPO_PRIORIDAD;
    public static final String CAMPO_INTERVALO = "intervaloPeriodicidad";
    public static final String CAMPO_UNIDAD = "unidadPeriodicidad";
    public static final String CAMPO_PRIMERA_REVISION = "fechaPrimeraRevision";
    public static final String CAMPO_FECHA_FIN = "fechaFin";
    public static final String CAMPO_MAX_REVISIONES = "maxRevisiones";
    public static final String CAMPO_MOTIVO = "motivo";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloSeguimientos() {
    }

    // ---- Peticiones (cliente -> servidor) ----

    public static String peticionPrescribir(PrescribirSeguimientoRequestDTO req) {
        return Protocolo.componer(
                PRESCRIBIR_SEGUIMIENTO,
                texto(req.idMedico()),
                texto(req.dniPaciente()),
                String.valueOf(req.idTipoPrueba()),
                texto(req.indicacionClinica()),
                texto(req.justificacion()),
                req.prioridad() == null ? "" : req.prioridad().name(),
                String.valueOf(req.intervaloPeriodicidad()),
                req.unidadPeriodicidad() == null ? "" : req.unidadPeriodicidad().name(),
                fecha(req.fechaPrimeraRevision()),
                fecha(req.fechaFin()),
                req.maxRevisiones() == null ? "" : req.maxRevisiones().toString());
    }

    public static String peticionBuscar(String idMedico, FiltroSeguimientosDTO filtro) {
        FiltroSeguimientosDTO f = filtro == null ? FiltroSeguimientosDTO.SIN_FILTROS : filtro;
        return Protocolo.componer(
                BUSCAR_SEGUIMIENTOS,
                texto(idMedico),
                texto(f.dniPaciente()),
                f.idTipoPrueba() == null ? "" : f.idTipoPrueba().toString(),
                f.estado() == null ? "" : f.estado().name());
    }

    public static String peticionObtener(String idMedico, long idSeguimiento) {
        return Protocolo.componer(OBTENER_SEGUIMIENTO, texto(idMedico), String.valueOf(idSeguimiento));
    }

    public static String peticionFinalizar(FinalizarSeguimientoRequestDTO req) {
        return Protocolo.componer(
                FINALIZAR_SEGUIMIENTO,
                texto(req.idMedico()),
                String.valueOf(req.idSeguimiento()),
                texto(req.motivo()));
    }

    // ---- Respuestas (servidor -> cliente) ----

    public static String respuestaSeguimiento(PrescripcionSeguimiento s) {
        List<String> campos = new ArrayList<>(1 + CAMPOS_SEGUIMIENTO);
        campos.add(Protocolo.OK);
        campos.addAll(camposSeguimiento(s));
        return Protocolo.componer(campos);
    }

    public static String respuestaSeguimientos(List<PrescripcionSeguimiento> lista) {
        List<String> campos = new ArrayList<>(2 + lista.size() * CAMPOS_SEGUIMIENTO);
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(lista.size()));
        for (PrescripcionSeguimiento s : lista) {
            campos.addAll(camposSeguimiento(s));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaDetalle(DetalleSeguimientoDTO detalle) {
        List<String> campos = new ArrayList<>(2 + CAMPOS_SEGUIMIENTO + detalle.ciclos().size() * CAMPOS_CICLO);
        campos.add(Protocolo.OK);
        campos.addAll(camposSeguimiento(detalle.prescripcion()));
        campos.add(String.valueOf(detalle.ciclos().size()));
        for (CicloSeguimiento c : detalle.ciclos()) {
            campos.addAll(camposCiclo(c));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    // ---- Deserialización (cliente) ----

    public static PrescripcionSeguimiento seguimientoUnicoDesdeCampos(List<String> datos) {
        if (datos.size() != CAMPOS_SEGUIMIENTO) {
            throw new IllegalArgumentException("Número de campos de seguimiento no válido");
        }
        return seguimientoDesdeCampos(datos, 0);
    }

    public static List<PrescripcionSeguimiento> seguimientosDesdeCampos(List<String> datos) {
        int n = cantidad(datos, 0, CAMPOS_SEGUIMIENTO);
        List<PrescripcionSeguimiento> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(seguimientoDesdeCampos(datos, 1 + i * CAMPOS_SEGUIMIENTO));
        }
        return lista;
    }

    public static DetalleSeguimientoDTO detalleDesdeCampos(List<String> datos) {
        if (datos.size() < CAMPOS_SEGUIMIENTO + 1) {
            throw new IllegalArgumentException("Faltan campos en el detalle del seguimiento");
        }
        PrescripcionSeguimiento prescripcion = seguimientoDesdeCampos(datos, 0);
        int nCiclos = cantidad(datos, CAMPOS_SEGUIMIENTO, CAMPOS_CICLO);
        List<CicloSeguimiento> ciclos = new ArrayList<>(nCiclos);
        int base = CAMPOS_SEGUIMIENTO + 1;
        for (int i = 0; i < nCiclos; i++) {
            ciclos.add(cicloDesdeCampos(datos, base + i * CAMPOS_CICLO));
        }
        return new DetalleSeguimientoDTO(prescripcion, ciclos);
    }

    // ---- Conversión de registros ----

    public static List<String> camposSeguimiento(PrescripcionSeguimiento s) {
        return List.of(
                String.valueOf(s.id()),
                s.dniPaciente(),
                s.idMedico(),
                String.valueOf(s.idTipoPrueba()),
                s.indicacionClinica(),
                s.justificacion(),
                s.prioridad().name(),
                String.valueOf(s.intervaloPeriodicidad()),
                s.unidadPeriodicidad().name(),
                fecha(s.fechaPrimeraRevision()),
                fecha(s.fechaProximaRevision()),
                fecha(s.fechaFin()),
                s.maxRevisiones() == null ? "" : s.maxRevisiones().toString(),
                String.valueOf(s.revisionesGeneradas()),
                fechaHora(s.fechaPrescripcion()),
                s.estado().name(),
                texto(s.motivoFinalizacion()),
                fechaHora(s.fechaFinalizacion()));
    }

    public static List<String> camposCiclo(CicloSeguimiento c) {
        return List.of(
                String.valueOf(c.idSeguimiento()),
                String.valueOf(c.numeroCiclo()),
                fecha(c.fechaPrevista()),
                String.valueOf(c.idSolicitud()),
                fechaHora(c.fechaGeneracion()));
    }

    private static PrescripcionSeguimiento seguimientoDesdeCampos(List<String> c, int d) {
        try {
            return new PrescripcionSeguimiento(
                    Long.parseLong(c.get(d)),
                    c.get(d + 1),
                    c.get(d + 2),
                    Integer.parseInt(c.get(d + 3)),
                    c.get(d + 4),
                    c.get(d + 5),
                    Prioridad.valueOf(c.get(d + 6)),
                    Integer.parseInt(c.get(d + 7)),
                    UnidadPeriodicidad.valueOf(c.get(d + 8)),
                    LocalDate.parse(c.get(d + 9)),
                    leerFechaOpcional(c.get(d + 10)),
                    leerFechaOpcional(c.get(d + 11)),
                    leerEnteroOpcional(c.get(d + 12)),
                    Integer.parseInt(c.get(d + 13)),
                    LocalDateTime.parse(c.get(d + 14), FECHA_HORA),
                    EstadoSeguimiento.valueOf(c.get(d + 15)),
                    c.get(d + 16).isEmpty() ? null : c.get(d + 16),
                    leerFechaHoraOpcional(c.get(d + 17)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Prescripción de seguimiento no válida en la respuesta", e);
        }
    }

    private static CicloSeguimiento cicloDesdeCampos(List<String> c, int d) {
        try {
            return new CicloSeguimiento(
                    Long.parseLong(c.get(d)),
                    Integer.parseInt(c.get(d + 1)),
                    LocalDate.parse(c.get(d + 2)),
                    Long.parseLong(c.get(d + 3)),
                    LocalDateTime.parse(c.get(d + 4), FECHA_HORA));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Ciclo de seguimiento no válido en la respuesta", e);
        }
    }

    private static int cantidad(List<String> datos, int pos, int camposPorElemento) {
        if (pos >= datos.size()) {
            throw new IllegalArgumentException("Falta el número de elementos");
        }
        int n;
        try {
            n = Integer.parseInt(datos.get(pos));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de elementos no válido", e);
        }
        if (n < 0 || datos.size() != pos + 1 + n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no coincide con el de elementos");
        }
        return n;
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String fecha(LocalDate f) {
        return f == null ? "" : f.toString();
    }

    private static String fechaHora(LocalDateTime fh) {
        return fh == null ? "" : fh.format(FECHA_HORA);
    }

    private static LocalDate leerFechaOpcional(String s) {
        return s.isEmpty() ? null : LocalDate.parse(s);
    }

    private static LocalDateTime leerFechaHoraOpcional(String s) {
        return s.isEmpty() ? null : LocalDateTime.parse(s, FECHA_HORA);
    }

    private static Integer leerEnteroOpcional(String s) {
        return s.isEmpty() ? null : Integer.valueOf(s);
    }
}
