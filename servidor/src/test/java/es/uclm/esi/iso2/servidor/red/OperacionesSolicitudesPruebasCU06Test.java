package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.solicitudes.BaseDatosSolicitudes;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU06 (DEC-096) a nivel de protocolo de sockets (DEC-084): de la línea
 * recibida a la línea de respuesta, sin pasar por la red. «Ahora» es el 7/12/2026 a las 09:30.
 */
class OperacionesSolicitudesPruebasCU06Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 9, 30);

    private FabricaConexiones conexiones;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosSolicitudes.nueva();
        CatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        SolicitudService servicio = new SolicitudService(new SolicitudDAO(conexiones),
                new PacientesSolicitudes(), catalogo, reloj);
        manejador = new ManejadorPeticiones();
        OperacionesSolicitudes.registrar(manejador, servicio, catalogo);
    }

    private String crear(String medico, String dni, String tipo, String indicacion, String justificacion,
            String prioridad) {
        return manejador.atender("CREAR_SOLICITUD;" + medico + ";" + dni + ";" + tipo + ";" + indicacion + ";"
                + justificacion + ";" + prioridad);
    }

    private String buscarTodas(String medico) {
        return manejador.atender("BUSCAR_SOLICITUDES;" + medico + ";;;;");
    }

    private void desactivar(int id) throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE tipo_prueba SET activo = FALSE WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Test
    void cp23CrearSolicitudDevuelveOkConIdentificadorYEstadoPendiente() {
        String respuesta = crear("dr.lopez", "X1234567L", "4", "Cefalea intensa", "Descartar lesión",
                "ORDINARIO");

        assertEquals("OK;1;X1234567L;dr.lopez;4;Cefalea intensa;Descartar lesión;ORDINARIO;"
                + "2026-12-07T09:30;PENDIENTE_DE_CITAR;", respuesta);
    }

    @Test
    void cp23bCadaPrioridadSeAceptaPorSockets() {
        for (String prioridad : new String[] {"URGENTE", "PREFERENTE", "ORDINARIO"}) {
            assertTrue(crear("dr.lopez", "12345678Z", "1", "x", "y", prioridad).startsWith("OK;"), prioridad);
        }
    }

    @Test
    void cp23cLaSolicitudCreadaSePuedeObtenerYBuscar() {
        crear("dr.lopez", "12345678Z", "1", "x", "y", "URGENTE");

        assertTrue(manejador.atender("OBTENER_SOLICITUD;dr.lopez;1").startsWith("OK;1;12345678Z;"));
        assertTrue(buscarTodas("dr.lopez").startsWith("OK;"));
        assertTrue(buscarTodas("dr.lopez").startsWith("OK;1;1;12345678Z;"));
    }

    @Test
    void cp24PeticionConMenosCamposDeLosEsperadosSeRechazaSinRegistrar() {
        String error = "ERROR;PETICION_NO_VALIDA";

        assertEquals(error, manejador.atender("CREAR_SOLICITUD;dr.lopez;12345678Z;1;x;y"));
        assertEquals(error, manejador.atender("CREAR_SOLICITUD"));
        assertEquals(error, manejador.atender("CREAR_SOLICITUD;dr.lopez;12345678Z;1;x;y;URGENTE;sobra"));
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA", manejador.atender("OBTENER_SOLICITUD;dr.lopez;1"));
    }

    @Test
    void cp24bOperacionDesconocidaSeRechaza() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("ELIMINAR_SOLICITUD;dr.lopez;1"));
    }

    @Test
    void cp04PrioridadVaciaOFueraDeLaListaPorSockets() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;prioridad", crear("dr.lopez", "12345678Z", "1", "x", "y", ""));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", crear("dr.lopez", "12345678Z", "1", "x", "y", "ALTA"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", crear("dr.lopez", "12345678Z", "1", "x", "y", "urgente"));
    }

    @Test
    void cp07Cp08PacienteNoRegistradoYDeBajaPorSockets() {
        assertEquals("ERROR;PACIENTE_NO_ENCONTRADO", crear("dr.lopez", "11111111H", "1", "x", "y", "URGENTE"));
        assertEquals("ERROR;PACIENTE_DE_BAJA;dni", crear("dr.lopez", "87654321X", "1", "x", "y", "URGENTE"));
    }

    @Test
    void cp09Cp10Cp11TipoNoInformadoNoNumericoOInexistentePorSockets() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idTipoPrueba", crear("dr.lopez", "12345678Z", "", "x", "y", "URGENTE"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", crear("dr.lopez", "12345678Z", "abc", "x", "y", "URGENTE"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", crear("dr.lopez", "12345678Z", "-3", "x", "y", "URGENTE"));
        assertEquals("ERROR;TIPO_PRUEBA_NO_ENCONTRADO", crear("dr.lopez", "12345678Z", "999", "x", "y", "URGENTE"));
    }

    @Test
    void cp12TipoInactivoPorSockets() throws SQLException {
        desactivar(2);
        assertEquals("ERROR;TIPO_PRUEBA_INACTIVO;idTipoPrueba",
                crear("dr.lopez", "12345678Z", "2", "x", "y", "URGENTE"));
    }

    @Test
    void cp16Cp18TextosDeMasDe500CaracteresPorSockets() {
        assertTrue(crear("dr.lopez", "12345678Z", "1", "a".repeat(500), "y", "URGENTE").startsWith("OK;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;indicacion",
                crear("dr.lopez", "12345678Z", "1", "a".repeat(501), "y", "URGENTE"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;justificacion",
                crear("dr.lopez", "12345678Z", "1", "x", "a".repeat(501), "URGENTE"));
    }

    @Test
    void cp19MedicoVacioPorSockets() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idMedico", crear("", "12345678Z", "1", "x", "y", "URGENTE"));
    }

    @Test
    void cp21CrearPorSocketsNoReservaCita() {
        crear("dr.lopez", "12345678Z", "1", "x", "y", "URGENTE");
        String obtenida = manejador.atender("OBTENER_SOLICITUD;dr.lopez;1");
        // Último campo = idCita, vacío mientras la solicitud no tiene cita (RN-07).
        assertTrue(obtenida.endsWith("PENDIENTE_DE_CITAR;"), obtenida);
    }

    @Test
    void cp28ListarTiposActivosMuestraPreparacionContrasteYConsentimiento() throws SQLException {
        String respuesta = manejador.atender("LISTAR_TIPOS_PRUEBA_ACTIVOS");

        assertTrue(respuesta.startsWith("OK;5;"), respuesta);
        assertTrue(respuesta.contains("TAC craneal"));
        assertTrue(respuesta.contains("Retirar objetos metálicos"));
        assertTrue(respuesta.contains("Ayuno de 6 horas"));

        List<String> campos = Protocolo.descomponer(respuesta);
        List<TipoPrueba> tipos = ProtocoloSolicitudes.tiposActivosDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(5, tipos.size());
        TipoPrueba tac = tipos.stream().filter(t -> t.id() == 4).findFirst().orElseThrow();
        assertTrue(tac.requiereContraste());
        assertTrue(tac.requiereConsentimiento());
        assertEquals("Retirar objetos metálicos", tac.preparacion());

        desactivar(4);
        assertTrue(manejador.atender("LISTAR_TIPOS_PRUEBA_ACTIVOS").startsWith("OK;4;"));
    }
}