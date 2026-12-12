package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Confirma un {@link TipoOperacion#REPROGRAMAR_CITAS}: reprograma con CU13 las citas del lote, todas
 * o ninguna (DEC-112 y DEC-113). CU13 solo reprograma de una en una, así que, si una falla, se
 * devuelven a su estado anterior las que ya se habían cambiado.
 *
 * <p>Cada línea del dato {@code citas} es {@code idCita,idRecurso,inicio,duración}; lo que se deja
 * vacío no cambia. Un error en una línea se indica con su número en el detalle ({@code citas:2}).</p>
 */
public class EjecutorReprogramarCitas implements EjecutorOperacion {

    private final ICitaService citas;

    public EjecutorReprogramarCitas(ICitaService citas) {
        this.citas = citas;
    }

    @Override
    public TipoOperacion tipo() {
        return TipoOperacion.REPROGRAMAR_CITAS;
    }

    @Override
    public String ejecutar(Map<String, String> datos) {
        List<Linea> lineas = leerLineas(datos.getOrDefault(ProtocoloOperaciones.CAMPO_CITAS, ""));
        if (lineas.isEmpty()) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOperaciones.CAMPO_CITAS);
        }
        List<Cita> originales = new ArrayList<>();
        try {
            for (Linea linea : lineas) {
                Cita antes = obtener(linea);
                try {
                    citas.reprogramarCita(linea.id, linea.idRecurso, linea.inicio, linea.duracion);
                } catch (CitaException e) {
                    throw new OperacionEnCursoException(e.codigo(), detalle(linea.numero));
                }
                originales.add(antes);
            }
        } catch (OperacionEnCursoException e) {
            deshacer(originales);
            throw e;
        }
        return lineas.size() + (lineas.size() == 1 ? " cita reprogramada" : " citas reprogramadas");
    }

    /** La cita tal como estaba, para poder devolverla; su error se asocia a la línea. */
    private Cita obtener(Linea linea) {
        try {
            return citas.obtenerCita(linea.id);
        } catch (CitaException e) {
            throw new OperacionEnCursoException(e.codigo(), detalle(linea.numero));
        }
    }

    /**
     * Devuelve las citas ya reprogramadas a su recurso, inicio y duración anteriores, de la última a
     * la primera. Si alguna no se puede devolver se sigue con las demás.
     */
    private void deshacer(List<Cita> originales) {
        for (int i = originales.size() - 1; i >= 0; i--) {
            Cita c = originales.get(i);
            try {
                citas.reprogramarCita(c.id(), c.idRecurso(), c.inicio(), c.duracionMinutos());
            } catch (RuntimeException e) {
                // Mejor intento: no se oculta el error original que provocó el deshacer.
            }
        }
    }

    private List<Linea> leerLineas(String texto) {
        List<Linea> lineas = new ArrayList<>();
        int numero = 0;
        for (String linea : texto.split("\\R")) {
            numero++;
            if (!linea.isBlank()) {
                lineas.add(leerLinea(numero, linea));
            }
        }
        return lineas;
    }

    private Linea leerLinea(int numero, String texto) {
        String[] partes = texto.split(",", -1);
        if (partes.length != 4) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, detalle(numero));
        }
        try {
            if (partes[0].isBlank()) {
                throw new OperacionEnCursoException(CodigoError.CAMPO_OBLIGATORIO, detalle(numero));
            }
            long id = Long.parseLong(partes[0].strip());
            Integer recurso = partes[1].isBlank() ? null : Integer.valueOf(partes[1].strip());
            LocalDateTime inicio = partes[2].isBlank() ? null : LocalDateTime.parse(partes[2].strip());
            Integer duracion = partes[3].isBlank() ? null : Integer.valueOf(partes[3].strip());
            if (recurso == null && inicio == null && duracion == null) {
                throw new OperacionEnCursoException(CodigoError.CAMPO_OBLIGATORIO, detalle(numero));
            }
            return new Linea(numero, id, recurso, inicio, duracion);
        } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, detalle(numero));
        }
    }

    private static String detalle(int linea) {
        return ProtocoloOperaciones.detalleConLinea(ProtocoloOperaciones.CAMPO_CITAS, linea);
    }

    private record Linea(int numero, long id, Integer idRecurso, LocalDateTime inicio, Integer duracion) {
    }
}
