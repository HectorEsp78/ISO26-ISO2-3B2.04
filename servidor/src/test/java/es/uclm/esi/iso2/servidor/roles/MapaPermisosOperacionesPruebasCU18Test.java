package es.uclm.esi.iso2.servidor.roles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticasGlobales;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloPruebas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de {@link MapaPermisosOperaciones}.
 * CP-CU18-82 comprueba que ninguna operación del protocolo queda abierta a todo usuario con sesión por olvido
 * (RN-10): solo las de la lista de excepciones, que se justifica en el propio test.
 */
class MapaPermisosOperacionesPruebasCU18Test {

    /** Clases con las operaciones del protocolo (todas las de {@code comun.protocolo} con operaciones). */
    private static final List<Class<?>> PROTOCOLOS;

    static {
        List<Class<?>> clases = new ArrayList<>();
        for (String nombre : new String[] {"Protocolo", "ProtocoloAcceso", "ProtocoloAgendas", "ProtocoloCitas",
                "ProtocoloCitasPaciente", "ProtocoloConfiguracion", "ProtocoloConsultaSeguimientos",
                "ProtocoloCopiasSeguridad", "ProtocoloEstadisticas", "ProtocoloEstadisticasGlobales",
                "ProtocoloGestionSolicitudes", "ProtocoloHistorial", "ProtocoloInformes",
                "ProtocoloInformesOperativos", "ProtocoloIntegracion", "ProtocoloListasEspera",
                "ProtocoloNotificaciones", "ProtocoloOperaciones", "ProtocoloOpinion", "ProtocoloPruebas",
                "ProtocoloRolesPermisos", "ProtocoloSeguimientos", "ProtocoloSolicitudes"}) {
            try {
                clases.add(Class.forName("es.uclm.esi.iso2.comun.protocolo." + nombre));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Falta la clase de protocolo " + nombre, e);
            }
        }
        PROTOCOLOS = List.copyOf(clases);
    }

    /**
     * Operaciones que no necesitan un permiso concreto: mensajes del protocolo (no son operaciones), las de sesión,
     * los catálogos que usan todas las pantallas y las comprobaciones internas de otros casos de uso.
     */
    private static final Set<String> SIN_PERMISO = Set.of("OK", "ERROR", "PING", "SESION", "INICIAR_SESION",
            "CERRAR_SESION", "LISTAR_RECURSOS", "LISTAR_TIPOS_PRUEBA", "LISTAR_TIPOS_PRUEBA_ACTIVOS",
            "COMPROBAR_PACIENTE", "COMPROBAR_PERMISO");

    private static Set<String> operacionesDelProtocolo() {
        Set<String> operaciones = new TreeSet<>();
        for (Class<?> clase : PROTOCOLOS) {
            for (Field campo : clase.getFields()) {
                if (Modifier.isStatic(campo.getModifiers()) && campo.getType() == String.class) {
                    try {
                        String valor = (String) campo.get(null);
                        if (valor.equals(campo.getName()) && valor.matches("[A-Z_]+")) {
                            operaciones.add(valor);
                        }
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
        }
        return operaciones;
    }

    private static Set<String> codigosDelCatalogoInicial() throws IOException {
        try (InputStream in = MapaPermisosOperacionesPruebasCU18Test.class.getResourceAsStream("/sql/02_datos.sql")) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("^\\s*\\('([A-Z_]+)',\\s*'.*',\\s*'CU\\d+'\\)[,;]\\s*$", Pattern.MULTILINE)
                    .matcher(sql);
            Set<String> codigos = new TreeSet<>();
            while (m.find()) {
                codigos.add(m.group(1));
            }
            return codigos;
        }
    }

    private static void assertPermiso(String esperado, String operacion) {
        assertEquals(Optional.of(esperado), MapaPermisosOperaciones.permisoRequerido(operacion), operacion);
    }

    @Test
    @DisplayName("CP-CU18-26: una operación de cada caso de uso devuelve su permiso")
    void permisoDeCadaCasoDeUso() {
        assertPermiso("GESTIONAR_MIS_CITAS", ProtocoloCitasPaciente.LISTAR_MIS_CITAS);
        assertPermiso("SOLICITAR_PRUEBAS", ProtocoloSolicitudes.CREAR_SOLICITUD);
        assertPermiso("GESTIONAR_PACIENTES", Protocolo.ALTA_PACIENTE);
        assertPermiso("GESTIONAR_CITAS", ProtocoloCitas.ASIGNAR_CITA);
        assertPermiso("ADMINISTRAR_AGENDAS", ProtocoloAgendas.CREAR_AGENDA);
        assertPermiso("REGISTRAR_PRUEBAS", ProtocoloPruebas.REGISTRAR_PRUEBA);
        assertPermiso("CONFIGURAR_PARAMETROS", ProtocoloConfiguracion.CREAR_TIPO_PRUEBA);
        assertPermiso("INTEGRAR_SISTEMAS", ProtocoloIntegracion.CREAR_SISTEMA_EXTERNO);
        assertPermiso("GENERAR_ESTADISTICAS_GLOBALES", ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES);
        assertPermiso("CREAR_COPIA_SEGURIDAD", ProtocoloCopiasSeguridad.CREAR_COPIA_SEGURIDAD);
    }

    @Test
    @DisplayName("CP-CU18-80: las operaciones de gestión de usuarios y permisos exigen GESTIONAR_ROLES_PERMISOS")
    void operacionesDeCU18() {
        for (String operacion : new String[] {ProtocoloRolesPermisos.BUSCAR_USUARIOS,
                ProtocoloRolesPermisos.REGISTRAR_USUARIO, ProtocoloRolesPermisos.MODIFICAR_USUARIO,
                ProtocoloRolesPermisos.CAMBIAR_ESTADO_USUARIO, ProtocoloRolesPermisos.LISTAR_PERMISOS_CATALOGO,
                ProtocoloRolesPermisos.OBTENER_PERMISOS_ROL, ProtocoloRolesPermisos.ACTUALIZAR_PERMISOS_ROL}) {
            assertPermiso("GESTIONAR_ROLES_PERMISOS", operacion);
        }
    }

    @Test
    @DisplayName("CP-CU18-19 (mapa): una operación de catálogo, una desconocida y una nula no piden permiso")
    void sinPermiso() {
        assertEquals(Optional.empty(), MapaPermisosOperaciones.permisoRequerido(ProtocoloSolicitudes.LISTAR_TIPOS_PRUEBA_ACTIVOS));
        assertEquals(Optional.empty(), MapaPermisosOperaciones.permisoRequerido("OPERACION_INEXISTENTE"));
        assertEquals(Optional.empty(), MapaPermisosOperaciones.permisoRequerido(null));
    }

    @Test
    @DisplayName("CP-CU18-81: todo permiso del mapa existe en el catálogo inicial de 02_datos.sql")
    void permisosDelMapaExistenEnElCatalogo() throws IOException {
        Set<String> catalogo = codigosDelCatalogoInicial();
        assertEquals(23, catalogo.size());

        for (String operacion : operacionesDelProtocolo()) {
            Optional<String> permiso = MapaPermisosOperaciones.permisoRequerido(operacion);
            permiso.ifPresent(p -> assertTrue(catalogo.contains(p), operacion + " exige " + p + ", que no está en el catálogo"));
        }
    }

    @Disabled("DEF-CU18-03: operaciones de CU10 sin permiso asignado")
    @Test
    @DisplayName("CP-CU18-82: toda operación del protocolo tiene un permiso asignado o está en la lista de excepciones (RN-10)")
    void ningunaOperacionQuedaAbierta() {
        Set<String> sinPermisoNiExcepcion = new TreeSet<>();
        for (String operacion : operacionesDelProtocolo()) {
            if (MapaPermisosOperaciones.permisoRequerido(operacion).isEmpty() && !SIN_PERMISO.contains(operacion)) {
                sinPermisoNiExcepcion.add(operacion);
            }
        }

        assertEquals(Set.of(), sinPermisoNiExcepcion, "Operaciones abiertas a todo usuario con sesión");
    }
}
