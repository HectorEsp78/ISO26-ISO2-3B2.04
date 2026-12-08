package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;

/** Confirma un {@link TipoOperacion#PROGRAMAR_CITA} asignando la cita con CU13 (DEC-112). */
public class EjecutorProgramarCita implements EjecutorOperacion {

    private final ICitaService citas;

    public EjecutorProgramarCita(ICitaService citas) {
        this.citas = citas;
    }

    @Override
    public TipoOperacion tipo() {
        return TipoOperacion.PROGRAMAR_CITA;
    }

    @Override
    public String ejecutar(Map<String, String> datos) {
        DatosCita cita = new DatosCita(
                datos.get("dni"),
                entero(datos, "idTipoPrueba"),
                entero(datos, "idRecurso"),
                fechaHora(datos, "inicio"),
                entero(datos, "duracion"));
        try {
            Cita creada = citas.asignarCita(cita);
            return "Cita " + creada.id() + " programada";
        } catch (CitaException e) {
            throw new OperacionEnCursoException(e.codigo(), e.detalle());
        }
    }

    /** Número guardado como texto; {@code null} si falta. Un texto que no es número es {@code CAMPO_NO_VALIDO}. */
    static Integer entero(Map<String, String> datos, String campo) {
        String texto = datos.get(campo);
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    /** Fecha y hora {@code aaaa-mm-ddThh:mm[:ss]}; {@code null} si falta. */
    static LocalDateTime fechaHora(Map<String, String> datos, String campo) {
        String texto = datos.get(campo);
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
