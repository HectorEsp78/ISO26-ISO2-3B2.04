package es.uclm.esi.iso2.comun.dominio;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Catálogo de operaciones auditadas (CU19, apartado 3.1). La red usa esta tabla para saber qué
 * operaciones auditar y con qué entidad, módulo y acceso clínico.
 */
public final class CatalogoAuditoria {

    private static final Map<String, DescriptorAuditoria> DESCRIPTORES = crear();

    private CatalogoAuditoria() {
    }

    public static Optional<DescriptorAuditoria> descriptor(String operacion) {
        return Optional.ofNullable(DESCRIPTORES.get(operacion));
    }

    public static boolean esAuditada(String operacion) {
        return DESCRIPTORES.containsKey(operacion);
    }

    public static Map<String, DescriptorAuditoria> todos() {
        return Collections.unmodifiableMap(DESCRIPTORES);
    }

    private static Map<String, DescriptorAuditoria> crear() {
        Map<String, DescriptorAuditoria> m = new LinkedHashMap<>();

        // CU12
        m.put("ALTA_PACIENTE", new DescriptorAuditoria("ALTA_PACIENTE", "Alta de paciente", "CU12", "PACIENTE",
                false, -2, 0));
        m.put("MODIFICAR_PACIENTE", new DescriptorAuditoria("MODIFICAR_PACIENTE", "Modificación de paciente", "CU12",
                "PACIENTE", false, -1, 0));
        m.put("BAJA_PACIENTE", new DescriptorAuditoria("BAJA_PACIENTE", "Baja de paciente", "CU12", "PACIENTE",
                false, -1, 0));

        // CU13
        m.put("ASIGNAR_CITA", new DescriptorAuditoria("ASIGNAR_CITA", "Asignación de cita", "CU13", "CITA", true,
                -2, 0));
        m.put("REPROGRAMAR_CITA", new DescriptorAuditoria("REPROGRAMAR_CITA", "Reprogramación de cita", "CU13",
                "CITA", true, 0, -1));
        m.put("CANCELAR_CITA", new DescriptorAuditoria("CANCELAR_CITA", "Cancelación de cita", "CU13", "CITA", true,
                0, -1));

        // CU01
        m.put("CONFIRMAR_CITA", new DescriptorAuditoria("CONFIRMAR_CITA", "Confirmación de cita por el paciente",
                "CU01", "CITA", true, 0, 1));
        m.put("SOLICITAR_CAMBIO_CITA", new DescriptorAuditoria("SOLICITAR_CAMBIO_CITA",
                "Solicitud de cambio de cita", "CU01", "CITA", true, 0, 1));
        m.put("CANCELAR_CITA_PACIENTE", new DescriptorAuditoria("CANCELAR_CITA_PACIENTE",
                "Cancelación de cita por el paciente", "CU01", "CITA", true, 0, 1));

        // CU02
        m.put("ABRIR_NOTIFICACION", new DescriptorAuditoria("ABRIR_NOTIFICACION", "Apertura de notificación", "CU02",
                "NOTIFICACION", false, 1, -1));

        // CU06
        m.put("CREAR_SOLICITUD", new DescriptorAuditoria("CREAR_SOLICITUD", "Creación de solicitud", "CU06",
                "SOLICITUD", true, -2, 1));
        m.put("OBTENER_SOLICITUD", new DescriptorAuditoria("OBTENER_SOLICITUD", "Consulta de solicitud", "CU06",
                "SOLICITUD", true, 1, -1));
        m.put("BUSCAR_SOLICITUDES", new DescriptorAuditoria("BUSCAR_SOLICITUDES", "Búsqueda de solicitudes", "CU06",
                "SOLICITUD", true, -1, 1));

        // CU07
        m.put("PRESCRIBIR_SEGUIMIENTO", new DescriptorAuditoria("PRESCRIBIR_SEGUIMIENTO",
                "Prescripción de seguimiento", "CU07", "SEGUIMIENTO", true, -2, 1));
        m.put("FINALIZAR_SEGUIMIENTO", new DescriptorAuditoria("FINALIZAR_SEGUIMIENTO",
                "Finalización de seguimiento", "CU07", "SEGUIMIENTO", true, 1, -1));
        m.put("OBTENER_SEGUIMIENTO", new DescriptorAuditoria("OBTENER_SEGUIMIENTO", "Consulta de seguimiento", "CU07",
                "SEGUIMIENTO", true, 1, -1));
        m.put("BUSCAR_SEGUIMIENTOS", new DescriptorAuditoria("BUSCAR_SEGUIMIENTOS", "Búsqueda de seguimientos", "CU07",
                "SEGUIMIENTO", true, -1, 1));

        // CU08
        m.put("CANCELAR_SOLICITUD", new DescriptorAuditoria("CANCELAR_SOLICITUD", "Cancelación de solicitud", "CU08",
                "SOLICITUD", true, 1, -1));
        m.put("OBTENER_DETALLE_SOLICITUD", new DescriptorAuditoria("OBTENER_DETALLE_SOLICITUD",
                "Detalle de solicitud", "CU08", "SOLICITUD", true, 1, -1));

        // CU04
        m.put("REGISTRAR_INCIDENCIA", new DescriptorAuditoria("REGISTRAR_INCIDENCIA", "Registro de incidencia",
                "CU04", "INCIDENCIA", true, -2, 0));
        m.put("REGISTRAR_ENCUESTA", new DescriptorAuditoria("REGISTRAR_ENCUESTA", "Registro de encuesta", "CU04",
                "ENCUESTA", false, -2, 0));

        // CU09
        m.put("CREAR_INFORME", new DescriptorAuditoria("CREAR_INFORME", "Creación de informe", "CU09", "INFORME",
                true, -2, -1));
        m.put("EDITAR_INFORME", new DescriptorAuditoria("EDITAR_INFORME", "Edición de informe", "CU09", "INFORME",
                true, 1, -1));
        m.put("FINALIZAR_INFORME", new DescriptorAuditoria("FINALIZAR_INFORME", "Finalización de informe", "CU09",
                "INFORME", true, 1, -1));
        m.put("SUBIR_IMAGEN", new DescriptorAuditoria("SUBIR_IMAGEN", "Subida de imagen", "CU09", "IMAGEN", true,
                -2, -1));
        m.put("BUSCAR_INFORMES", new DescriptorAuditoria("BUSCAR_INFORMES", "Búsqueda de informes", "CU09",
                "INFORME", true, -1, 1));
        m.put("OBTENER_INFORME", new DescriptorAuditoria("OBTENER_INFORME", "Consulta de informe", "CU09",
                "INFORME", true, 1, -1));
        m.put("LISTAR_IMAGENES", new DescriptorAuditoria("LISTAR_IMAGENES", "Listado de imágenes", "CU09",
                "IMAGEN", true, 1, -1));
        m.put("OBTENER_IMAGEN", new DescriptorAuditoria("OBTENER_IMAGEN", "Consulta de imagen", "CU09", "IMAGEN",
                true, 1, -1));

        // CU10
        m.put("REGISTRAR_PRUEBA", new DescriptorAuditoria("REGISTRAR_PRUEBA", "Registro de prueba", "CU10",
                "PRUEBA", true, -2, -1));
        m.put("CANCELAR_PRUEBA", new DescriptorAuditoria("CANCELAR_PRUEBA", "Cancelación de prueba", "CU10",
                "PRUEBA", true, 1, -1));
        m.put("ANADIR_INCIDENCIA", new DescriptorAuditoria("ANADIR_INCIDENCIA", "Incidencia de prueba", "CU10",
                "PRUEBA", true, 1, -1));
        m.put("LISTAR_SOLICITUDES_PENDIENTES", new DescriptorAuditoria("LISTAR_SOLICITUDES_PENDIENTES",
                "Listado de solicitudes pendientes", "CU10", "SOLICITUD", true, -1, 1));
        m.put("BUSCAR_PRUEBAS", new DescriptorAuditoria("BUSCAR_PRUEBAS", "Búsqueda de pruebas", "CU10", "PRUEBA",
                true, -1, 1));
        m.put("OBTENER_PRUEBA", new DescriptorAuditoria("OBTENER_PRUEBA", "Consulta de prueba", "CU10", "PRUEBA",
                true, 1, -1));

        // CU14
        m.put("CREAR_AGENDA", new DescriptorAuditoria("CREAR_AGENDA", "Creación de agenda", "CU14", "AGENDA", false,
                -2, -1));
        m.put("CERRAR_AGENDA", new DescriptorAuditoria("CERRAR_AGENDA", "Cierre de agenda", "CU14", "AGENDA", false,
                0, -1));
        m.put("ELIMINAR_AGENDA", new DescriptorAuditoria("ELIMINAR_AGENDA", "Eliminación de agenda", "CU14",
                "AGENDA", false, 0, -1));
        m.put("ANADIR_FRANJA", new DescriptorAuditoria("ANADIR_FRANJA", "Alta de franja", "CU14", "FRANJA", false,
                -2, -1));
        m.put("MODIFICAR_FRANJA", new DescriptorAuditoria("MODIFICAR_FRANJA", "Modificación de franja", "CU14",
                "FRANJA", false, 1, -1));
        m.put("BLOQUEAR_FRANJA", new DescriptorAuditoria("BLOQUEAR_FRANJA", "Bloqueo de franja", "CU14", "FRANJA",
                false, 1, -1));
        m.put("DESBLOQUEAR_FRANJA", new DescriptorAuditoria("DESBLOQUEAR_FRANJA", "Desbloqueo de franja", "CU14",
                "FRANJA", false, 1, -1));

        // CU15
        m.put("REGISTRAR_ESPERA", new DescriptorAuditoria("REGISTRAR_ESPERA", "Alta en lista de espera", "CU15",
                "LISTA_ESPERA", true, -2, -1));
        m.put("CAMBIAR_PRIORIDAD_ESPERA", new DescriptorAuditoria("CAMBIAR_PRIORIDAD_ESPERA",
                "Cambio de prioridad en lista de espera", "CU15", "LISTA_ESPERA", true, 0, -1));
        m.put("ASIGNAR_HUECO_ESPERA", new DescriptorAuditoria("ASIGNAR_HUECO_ESPERA",
                "Asignación de hueco a lista de espera", "CU15", "LISTA_ESPERA", true, 0, -1));
        m.put("RETIRAR_ESPERA", new DescriptorAuditoria("RETIRAR_ESPERA", "Retirada de lista de espera", "CU15",
                "LISTA_ESPERA", true, 0, -1));
        m.put("LISTAR_ESPERA", new DescriptorAuditoria("LISTAR_ESPERA", "Listado de lista de espera", "CU15",
                "LISTA_ESPERA", true, -1, 3));

        // CU17
        m.put("CREAR_TIPO_PRUEBA", new DescriptorAuditoria("CREAR_TIPO_PRUEBA", "Alta de tipo de prueba", "CU17",
                "TIPO_PRUEBA", false, -2, -1));
        m.put("MODIFICAR_TIPO_PRUEBA", new DescriptorAuditoria("MODIFICAR_TIPO_PRUEBA",
                "Modificación de tipo de prueba", "CU17", "TIPO_PRUEBA", false, 0, -1));
        m.put("CAMBIAR_ESTADO_TIPO_PRUEBA", new DescriptorAuditoria("CAMBIAR_ESTADO_TIPO_PRUEBA",
                "Cambio de estado de tipo de prueba", "CU17", "TIPO_PRUEBA", false, 0, -1));
        m.put("GUARDAR_HORARIO_DIA", new DescriptorAuditoria("GUARDAR_HORARIO_DIA", "Guardado de horario", "CU17",
                "HORARIO", false, -1, -1));

        // CU20
        m.put("CREAR_SISTEMA_EXTERNO", new DescriptorAuditoria("CREAR_SISTEMA_EXTERNO",
                "Alta de sistema externo", "CU20", "SISTEMA_EXTERNO", false, -2, -1));
        m.put("MODIFICAR_SISTEMA_EXTERNO", new DescriptorAuditoria("MODIFICAR_SISTEMA_EXTERNO",
                "Modificación de sistema externo", "CU20", "SISTEMA_EXTERNO", false, 0, -1));
        m.put("CAMBIAR_ESTADO_SISTEMA_EXTERNO", new DescriptorAuditoria("CAMBIAR_ESTADO_SISTEMA_EXTERNO",
                "Cambio de estado de sistema externo", "CU20", "SISTEMA_EXTERNO", false, 0, -1));
        m.put("PROBAR_CONEXION_SISTEMA_EXTERNO", new DescriptorAuditoria("PROBAR_CONEXION_SISTEMA_EXTERNO",
                "Prueba de conexión de sistema externo", "CU20", "SISTEMA_EXTERNO", false, 0, -1));

        // CU22
        m.put("GUARDAR_OPERACION", new DescriptorAuditoria("GUARDAR_OPERACION", "Guardado de operación en curso",
                "CU22", "OPERACION", false, 1, -1));
        m.put("CONFIRMAR_OPERACION", new DescriptorAuditoria("CONFIRMAR_OPERACION", "Confirmación de operación",
                "CU22", "OPERACION", false, 1, -1));
        m.put("DESCARTAR_OPERACION", new DescriptorAuditoria("DESCARTAR_OPERACION", "Descarte de operación", "CU22",
                "OPERACION", false, 1, -1));

        // CU18
        m.put("REGISTRAR_USUARIO", new DescriptorAuditoria("REGISTRAR_USUARIO", "Alta de usuario", "CU18",
                "USUARIO", false, 0, -1));
        m.put("MODIFICAR_USUARIO", new DescriptorAuditoria("MODIFICAR_USUARIO", "Modificación de usuario", "CU18",
                "USUARIO", false, 0, -1));
        m.put("CAMBIAR_ESTADO_USUARIO", new DescriptorAuditoria("CAMBIAR_ESTADO_USUARIO",
                "Cambio de estado de usuario", "CU18", "USUARIO", false, 0, -1));
        m.put("ACTUALIZAR_PERMISOS_ROL", new DescriptorAuditoria("ACTUALIZAR_PERMISOS_ROL",
                "Actualización de permisos de un rol", "CU18", "ROL", false, 0, -1));

        // CU24
        m.put("CREAR_COPIA_SEGURIDAD", new DescriptorAuditoria("CREAR_COPIA_SEGURIDAD", "Copia de seguridad",
                "CU24", "COPIA_SEGURIDAD", false, -1, -1));

        // CU23
        m.put("INICIAR_SESION", new DescriptorAuditoria("INICIAR_SESION", "Inicio de sesión fallido", "CU23",
                "SESION", false, -1, -1));

        // CU03
        m.put("CONSULTAR_HISTORIAL", new DescriptorAuditoria("CONSULTAR_HISTORIAL", "Consulta de historial", "CU03",
                "HISTORIAL", true, -1, 0));
        m.put("OBTENER_PRUEBA_HISTORIAL", new DescriptorAuditoria("OBTENER_PRUEBA_HISTORIAL",
                "Detalle de prueba del historial", "CU03", "PRUEBA", true, 1, 0));

        // CU05
        m.put("CONSULTAR_SEGUIMIENTOS_PACIENTE", new DescriptorAuditoria("CONSULTAR_SEGUIMIENTOS_PACIENTE",
                "Consulta de seguimientos del paciente", "CU05", "SEGUIMIENTO", true, -1, 0));
        m.put("OBTENER_SEGUIMIENTO_PACIENTE", new DescriptorAuditoria("OBTENER_SEGUIMIENTO_PACIENTE",
                "Detalle de seguimiento del paciente", "CU05", "SEGUIMIENTO", true, 1, 0));

        return m;
    }
}
