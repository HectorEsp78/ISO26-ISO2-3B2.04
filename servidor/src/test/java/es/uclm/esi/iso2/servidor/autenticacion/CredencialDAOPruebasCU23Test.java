package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de integración con H2 para {@link CredencialDAO} (CU23).
 */
class CredencialDAOPruebasCU23Test {

    @Test
    @DisplayName("CP-CU23-10: CredencialDAO busca cuentas, registra fallos con y sin bloqueo y reinicia intentos")
    void cicloCompletoPersistenciaCredencialDAO() {
        CredencialDAO dao = new CredencialDAO(BaseDatosAcceso.nueva());

        assertTrue(dao.buscar("inexistente").isEmpty());

        Optional<CuentaAcceso> inicial = dao.buscar("medico1");
        assertTrue(inicial.isPresent());
        assertEquals(Rol.MEDICO, inicial.get().rol());
        assertTrue(inicial.get().activo());
        assertEquals(0, inicial.get().intentosFallidos());
        assertNull(inicial.get().bloqueadoHasta());

        dao.registrarFallo("medico1", 2, null);
        CuentaAcceso trasFallo = dao.buscar("medico1").orElseThrow();
        assertEquals(2, trasFallo.intentosFallidos());
        assertNull(trasFallo.bloqueadoHasta());

        Instant hasta = Instant.parse("2026-12-15T10:15:00Z").truncatedTo(ChronoUnit.SECONDS);
        dao.registrarFallo("medico1", 5, hasta);
        CuentaAcceso trasBloqueo = dao.buscar("medico1").orElseThrow();
        assertEquals(5, trasBloqueo.intentosFallidos());
        assertEquals(hasta, trasBloqueo.bloqueadoHasta().truncatedTo(ChronoUnit.SECONDS));

        dao.reiniciarIntentos("medico1");
        CuentaAcceso trasReinicio = dao.buscar("medico1").orElseThrow();
        assertEquals(0, trasReinicio.intentosFallidos());
        assertNull(trasReinicio.bloqueadoHasta());
    }
}
