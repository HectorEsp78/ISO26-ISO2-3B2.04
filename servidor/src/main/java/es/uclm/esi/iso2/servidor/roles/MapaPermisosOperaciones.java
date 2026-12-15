package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticasGlobales;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloPruebas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Mapeo centralizado entre las operaciones del protocolo TCP y el permiso requerido en CU18.
 * Las operaciones no listadas (como catálogos compartidos o operaciones públicas de sesión) no
 * requieren un permiso específico adicional tras la autenticación.
 */
public final class MapaPermisosOperaciones {

    private static final Map<String, String> PERMISO_POR_OPERACION = construir();

    private MapaPermisosOperaciones() {
    }

    public static Optional<String> permisoRequerido(String operacion) {
        if (operacion == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(PERMISO_POR_OPERACION.get(operacion));
    }

    private static Map<String, String> construir() {
        Map<String, String> m = new HashMap<>();
        // CU01
        m.put(ProtocoloCitasPaciente.LISTAR_MIS_CITAS, "GESTIONAR_MIS_CITAS");
        m.put(ProtocoloCitasPaciente.CONFIRMAR_CITA, "GESTIONAR_MIS_CITAS");
        m.put(ProtocoloCitasPaciente.SOLICITAR_CAMBIO_CITA, "GESTIONAR_MIS_CITAS");
        m.put(ProtocoloCitasPaciente.CANCELAR_CITA_PACIENTE, "GESTIONAR_MIS_CITAS");
        // CU02
        m.put(ProtocoloNotificaciones.LISTAR_NOTIFICACIONES, "CONSULTAR_NOTIFICACIONES");
        m.put(ProtocoloNotificaciones.ABRIR_NOTIFICACION, "CONSULTAR_NOTIFICACIONES");
        // CU03
        m.put(ProtocoloHistorial.CONSULTAR_HISTORIAL, "CONSULTAR_HISTORIAL");
        m.put(ProtocoloHistorial.OBTENER_PRUEBA_HISTORIAL, "CONSULTAR_HISTORIAL");
        // CU04
        m.put(ProtocoloOpinion.LISTAR_PRUEBAS_VALORABLES, "REGISTRAR_OPINION");
        m.put(ProtocoloOpinion.REGISTRAR_INCIDENCIA, "REGISTRAR_OPINION");
        m.put(ProtocoloOpinion.REGISTRAR_ENCUESTA, "REGISTRAR_OPINION");
        // CU05
        m.put(ProtocoloConsultaSeguimientos.CONSULTAR_SEGUIMIENTOS_PACIENTE, "CONSULTAR_MIS_SEGUIMIENTOS");
        m.put(ProtocoloConsultaSeguimientos.OBTENER_SEGUIMIENTO_PACIENTE, "CONSULTAR_MIS_SEGUIMIENTOS");
        // CU06
        m.put(ProtocoloSolicitudes.CREAR_SOLICITUD, "SOLICITAR_PRUEBAS");
        m.put(ProtocoloSolicitudes.OBTENER_SOLICITUD, "SOLICITAR_PRUEBAS");
        m.put(ProtocoloSolicitudes.BUSCAR_SOLICITUDES, "SOLICITAR_PRUEBAS");
        // CU07
        m.put(ProtocoloSeguimientos.PRESCRIBIR_SEGUIMIENTO, "PRESCRIBIR_SEGUIMIENTOS");
        m.put(ProtocoloSeguimientos.BUSCAR_SEGUIMIENTOS, "PRESCRIBIR_SEGUIMIENTOS");
        m.put(ProtocoloSeguimientos.OBTENER_SEGUIMIENTO, "PRESCRIBIR_SEGUIMIENTOS");
        m.put(ProtocoloSeguimientos.FINALIZAR_SEGUIMIENTO, "PRESCRIBIR_SEGUIMIENTOS");
        // CU08
        m.put(ProtocoloGestionSolicitudes.OBTENER_DETALLE_SOLICITUD, "GESTIONAR_SOLICITUDES");
        m.put(ProtocoloGestionSolicitudes.CANCELAR_SOLICITUD, "GESTIONAR_SOLICITUDES");
        // CU09
        m.put(ProtocoloInformes.CREAR_INFORME, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.EDITAR_INFORME, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.FINALIZAR_INFORME, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.BUSCAR_INFORMES, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.OBTENER_INFORME, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.SUBIR_IMAGEN, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.LISTAR_IMAGENES, "GESTIONAR_INFORMES");
        m.put(ProtocoloInformes.OBTENER_IMAGEN, "GESTIONAR_INFORMES");
        // CU10
        m.put(ProtocoloPruebas.REGISTRAR_PRUEBA, "REGISTRAR_PRUEBAS");
        m.put(ProtocoloPruebas.OBTENER_PRUEBA, "REGISTRAR_PRUEBAS");
        m.put(ProtocoloPruebas.BUSCAR_PRUEBAS, "REGISTRAR_PRUEBAS");
        m.put(ProtocoloPruebas.LISTAR_SOLICITUDES_PENDIENTES, "REGISTRAR_PRUEBAS");
        m.put(ProtocoloPruebas.CANCELAR_PRUEBA, "REGISTRAR_PRUEBAS");
        m.put(ProtocoloPruebas.ANADIR_INCIDENCIA, "REGISTRAR_PRUEBAS");
        // CU11
        m.put(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, "CONSULTAR_ESTADISTICAS");
        m.put(ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, "CONSULTAR_ESTADISTICAS");
        m.put(ProtocoloEstadisticas.ESTADISTICAS_RECURSOS, "CONSULTAR_ESTADISTICAS");
        // CU12
        m.put(Protocolo.ALTA_PACIENTE, "GESTIONAR_PACIENTES");
        m.put(Protocolo.BUSCAR_PACIENTE, "GESTIONAR_PACIENTES");
        m.put(Protocolo.MODIFICAR_PACIENTE, "GESTIONAR_PACIENTES");
        m.put(Protocolo.BAJA_PACIENTE, "GESTIONAR_PACIENTES");
        // CU13
        m.put(ProtocoloCitas.ASIGNAR_CITA, "GESTIONAR_CITAS");
        m.put(ProtocoloCitas.REPROGRAMAR_CITA, "GESTIONAR_CITAS");
        m.put(ProtocoloCitas.CANCELAR_CITA, "GESTIONAR_CITAS");
        m.put(ProtocoloCitas.BUSCAR_CITAS, "GESTIONAR_CITAS");
        // CU14
        m.put(ProtocoloAgendas.CREAR_AGENDA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.BUSCAR_AGENDA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.BUSCAR_AGENDAS, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.CONSULTAR_DISPONIBILIDAD, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.CERRAR_AGENDA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.ELIMINAR_AGENDA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.ANADIR_FRANJA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.MODIFICAR_FRANJA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.BLOQUEAR_FRANJA, "ADMINISTRAR_AGENDAS");
        m.put(ProtocoloAgendas.DESBLOQUEAR_FRANJA, "ADMINISTRAR_AGENDAS");
        // CU15
        m.put(ProtocoloListasEspera.LISTAR_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        m.put(ProtocoloListasEspera.REGISTRAR_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        m.put(ProtocoloListasEspera.CAMBIAR_PRIORIDAD_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        m.put(ProtocoloListasEspera.CONSULTAR_HUECOS_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        m.put(ProtocoloListasEspera.ASIGNAR_HUECO_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        m.put(ProtocoloListasEspera.RETIRAR_ESPERA, "ADMINISTRAR_LISTAS_ESPERA");
        // CU16
        m.put(ProtocoloInformesOperativos.INFORME_OCUPACION, "GENERAR_INFORMES_OPERATIVOS");
        m.put(ProtocoloInformesOperativos.INFORME_ESPERAS, "GENERAR_INFORMES_OPERATIVOS");
        m.put(ProtocoloInformesOperativos.INFORME_CANCELACIONES, "GENERAR_INFORMES_OPERATIVOS");
        // CU22
        m.put(ProtocoloOperaciones.GUARDAR_OPERACION, "GUARDAR_OPERACIONES_EN_CURSO");
        m.put(ProtocoloOperaciones.RECUPERAR_OPERACION, "GUARDAR_OPERACIONES_EN_CURSO");
        m.put(ProtocoloOperaciones.LISTAR_OPERACIONES, "GUARDAR_OPERACIONES_EN_CURSO");
        m.put(ProtocoloOperaciones.CONFIRMAR_OPERACION, "GUARDAR_OPERACIONES_EN_CURSO");
        m.put(ProtocoloOperaciones.DESCARTAR_OPERACION, "GUARDAR_OPERACIONES_EN_CURSO");
        // CU17
        m.put(ProtocoloConfiguracion.LISTAR_TODOS_TIPOS_PRUEBA, "CONFIGURAR_PARAMETROS");
        m.put(ProtocoloConfiguracion.CREAR_TIPO_PRUEBA, "CONFIGURAR_PARAMETROS");
        m.put(ProtocoloConfiguracion.MODIFICAR_TIPO_PRUEBA, "CONFIGURAR_PARAMETROS");
        m.put(ProtocoloConfiguracion.CAMBIAR_ESTADO_TIPO_PRUEBA, "CONFIGURAR_PARAMETROS");
        m.put(ProtocoloConfiguracion.OBTENER_HORARIO, "CONFIGURAR_PARAMETROS");
        m.put(ProtocoloConfiguracion.GUARDAR_HORARIO_DIA, "CONFIGURAR_PARAMETROS");
        // CU18
        m.put(ProtocoloRolesPermisos.BUSCAR_USUARIOS, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.REGISTRAR_USUARIO, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.MODIFICAR_USUARIO, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.CAMBIAR_ESTADO_USUARIO, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.LISTAR_PERMISOS_CATALOGO, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.OBTENER_PERMISOS_ROL, "GESTIONAR_ROLES_PERMISOS");
        m.put(ProtocoloRolesPermisos.ACTUALIZAR_PERMISOS_ROL, "GESTIONAR_ROLES_PERMISOS");
        // CU20
        m.put(ProtocoloIntegracion.LISTAR_SISTEMAS_EXTERNOS, "INTEGRAR_SISTEMAS");
        m.put(ProtocoloIntegracion.CREAR_SISTEMA_EXTERNO, "INTEGRAR_SISTEMAS");
        m.put(ProtocoloIntegracion.MODIFICAR_SISTEMA_EXTERNO, "INTEGRAR_SISTEMAS");
        m.put(ProtocoloIntegracion.CAMBIAR_ESTADO_SISTEMA_EXTERNO, "INTEGRAR_SISTEMAS");
        m.put(ProtocoloIntegracion.PROBAR_CONEXION_SISTEMA_EXTERNO, "INTEGRAR_SISTEMAS");
        // CU21
        m.put(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES, "GENERAR_ESTADISTICAS_GLOBALES");
        m.put(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_ESPERAS, "GENERAR_ESTADISTICAS_GLOBALES");
        m.put(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_RECURSOS, "GENERAR_ESTADISTICAS_GLOBALES");
        m.put(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_MEDICOS, "GENERAR_ESTADISTICAS_GLOBALES");
        // CU24
        m.put(ProtocoloCopiasSeguridad.CREAR_COPIA_SEGURIDAD, "CREAR_COPIA_SEGURIDAD");
        m.put(ProtocoloCopiasSeguridad.LISTAR_COPIAS_SEGURIDAD, "CREAR_COPIA_SEGURIDAD");
        return Map.copyOf(m);
    }
}
