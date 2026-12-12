package es.uclm.esi.iso2.comun.dominio;

import java.util.List;
import java.util.Map;

/**
 * Tipos de operación compleja cuyo estado en curso se puede guardar (DEC-110). Cada tipo define
 * los datos que se guardan; qué significan y cómo se validan al confirmar lo decide la operación
 * real del otro caso de uso (CU12 o CU13), no CU22.
 *
 * <p>Para admitir un tipo nuevo basta con añadir aquí su constante y registrar su ejecutor en el
 * servidor (DEC-112).</p>
 */
public enum TipoOperacion {

    /** Alta de un paciente (CU12, flujo 6.1). Los datos son los de {@link CampoPaciente}. */
    ALTA_PACIENTE("Alta de paciente (CU12)", List.of(
            new CampoOperacion("dni", "DNI/NIE", "8 números y letra, o NIE"),
            new CampoOperacion("tarjetaSanitaria", "Tarjeta sanitaria", "16 letras mayúsculas o números"),
            new CampoOperacion("nombre", "Nombre", "hasta 50 caracteres"),
            new CampoOperacion("apellidos", "Apellidos", "hasta 100 caracteres"),
            new CampoOperacion("fechaNacimiento", "Fecha de nacimiento", "aaaa-mm-dd (opcional)"),
            new CampoOperacion("sexo", "Sexo", "HOMBRE o MUJER (opcional)"),
            new CampoOperacion("telefono", "Teléfono", "9 números que empiecen por 6, 7, 8 o 9"),
            new CampoOperacion("correo", "Correo electrónico", "usuario@dominio.ext (opcional)"),
            new CampoOperacion("direccion", "Dirección", "hasta 200 caracteres (opcional)"))),

    /** Asignar una cita (CU13, flujo 6.1). */
    PROGRAMAR_CITA("Programar cita (CU13)", List.of(
            new CampoOperacion("dni", "DNI/NIE del paciente", "8 números y letra, o NIE"),
            new CampoOperacion("idTipoPrueba", "Tipo de prueba", "número del tipo de prueba"),
            new CampoOperacion("idRecurso", "Recurso", "número de la sala o equipo"),
            new CampoOperacion("inicio", "Inicio", "aaaa-mm-ddThh:mm, por ejemplo 2026-12-10T09:30"),
            new CampoOperacion("duracion", "Duración (minutos)", "opcional; si se deja vacío, la del tipo de prueba"))),

    /** Reprogramar varias citas a la vez, todas o ninguna (CU13, flujo 6.3). */
    REPROGRAMAR_CITAS("Reprogramar varias citas (CU13)", List.of(
            new CampoOperacion("citas", "Citas a reprogramar",
                    "una por línea: idCita,idRecurso,inicio,duración. Lo que se deje vacío no cambia. "
                            + "Ejemplo: 15,2,2026-12-10T09:30,20",
                    true)));

    private final String descripcion;
    private final List<CampoOperacion> campos;

    TipoOperacion(String descripcion, List<CampoOperacion> campos) {
        this.descripcion = descripcion;
        this.campos = campos;
    }

    /** Nombre del tipo para mostrar al usuario. */
    public String descripcion() {
        return descripcion;
    }

    /** Datos que se guardan en este tipo, en el orden en que se muestran. */
    public List<CampoOperacion> campos() {
        return campos;
    }

    /** Indica si {@code nombre} es un dato de este tipo. */
    public boolean admiteCampo(String nombre) {
        return campos.stream().anyMatch(c -> c.nombre().equals(nombre));
    }

    /**
     * Texto corto que identifica una operación de este tipo en las listas: el DNI y el nombre en un
     * alta, el DNI en una cita y el número de citas en un lote. Es cadena vacía si todavía no hay
     * nada con que identificarla.
     */
    public String resumir(Map<String, String> datos) {
        return switch (this) {
            case ALTA_PACIENTE -> unir(datos.get("dni"), datos.get("nombre"), datos.get("apellidos"));
            case PROGRAMAR_CITA -> unir(datos.get("dni"), datos.get("inicio"));
            case REPROGRAMAR_CITAS -> {
                long lineas = datos.getOrDefault("citas", "").lines().filter(l -> !l.isBlank()).count();
                yield lineas == 0 ? "" : lineas + (lineas == 1 ? " cita" : " citas");
            }
        };
    }

    private static String unir(String... partes) {
        StringBuilder sb = new StringBuilder();
        for (String parte : partes) {
            if (parte != null && !parte.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(parte.strip());
            }
        }
        return sb.toString();
    }
}
