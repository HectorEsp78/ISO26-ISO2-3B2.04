package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Conversión entre lo que ve el administrador en la pantalla de sistemas externos y los valores del protocolo. */
public final class FormatosIntegracion {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatosIntegracion() {
    }

    /** Tipo para mostrar, con su estándar: «RIS/PACS (DICOM)». */
    public static String tipo(TipoSistemaExterno tipo) {
        return tipo == null ? "" : tipo.descripcion() + " (" + tipo.estandar() + ")";
    }

    public static String estado(SistemaExterno sistema) {
        return sistema.activo() ? "Activo" : "Inactivo";
    }

    /** Texto de la acción que se ofrece: «Desactivar» si está activo y «Activar» si no. */
    public static String accionEstado(SistemaExterno sistema) {
        return sistema.activo() ? "Desactivar" : "Activar";
    }

    public static String conexion(EstadoConexion estado) {
        return switch (estado) {
            case SIN_PROBAR -> "Sin probar";
            case CORRECTA -> "Correcta";
            case FALLIDA -> "Fallida";
        };
    }

    /** Fecha de la última prueba como {@code dd/MM/yyyy HH:mm}, o un guion si no se ha probado. */
    public static String ultimaPrueba(LocalDateTime fecha) {
        return fecha == null ? "—" : fecha.format(FECHA_HORA);
    }

    /** Ejemplo de dirección para el tipo elegido, para la ayuda del campo. */
    public static String ejemploDireccion(TipoSistemaExterno tipo) {
        if (tipo == null) {
            return "https://servidor/ruta";
        }
        return switch (tipo) {
            case HCE -> "https://hce.hospital.example/fhir";
            case ADMISION -> "mllp://admision.hospital.example:2575";
            case RIS_PACS -> "dicom://pacs.hospital.example:104";
        };
    }
}
