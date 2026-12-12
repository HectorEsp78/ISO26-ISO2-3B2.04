package es.uclm.esi.iso2.servidor.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Notificacion;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link PlanificadorAvisos} con un servicio simulado y un periodo muy corto (DEC-105). */
class PlanificadorAvisosTest {

    /** Servicio simulado que cuenta las revisiones y puede fallar en la primera. */
    private static final class ServicioContador implements INotificacionService {
        final AtomicInteger revisiones = new AtomicInteger();
        final CountDownLatch dosRevisiones = new CountDownLatch(2);
        final boolean falloEnLaPrimera;

        ServicioContador(boolean falloEnLaPrimera) {
            this.falloEnLaPrimera = falloEnLaPrimera;
        }

        @Override
        public List<Notificacion> listarNotificaciones(String dni) {
            return List.of();
        }

        @Override
        public Notificacion abrirNotificacion(String dni, long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int revisarAvisos() {
            int n = revisiones.incrementAndGet();
            dosRevisiones.countDown();
            if (falloEnLaPrimera && n == 1) {
                throw new IllegalStateException("fallo de prueba");
            }
            return 0;
        }
    }

    @Test
    @DisplayName("CP-CU02-31: se arranca, revisa varias veces y, al detenerlo, no revisa más")
    void arrancaYSeDetiene() throws Exception {
        ServicioContador servicio = new ServicioContador(false);
        PlanificadorAvisos planificador = new PlanificadorAvisos(servicio, 20, TimeUnit.MILLISECONDS);

        planificador.arrancar();
        planificador.arrancar();
        assertTrue(servicio.dosRevisiones.await(5, TimeUnit.SECONDS));
        planificador.close();
        int alParar = servicio.revisiones.get();
        Thread.sleep(150);

        assertEquals(alParar, servicio.revisiones.get());
        planificador.close();
    }

    @Test
    @DisplayName("CP-CU02-64: Un fallo en una revisión no detiene las siguientes")
    void unFalloNoLoDetiene() throws Exception {
        ServicioContador servicio = new ServicioContador(true);
        try (PlanificadorAvisos planificador = new PlanificadorAvisos(servicio, 20, TimeUnit.MILLISECONDS)) {
            planificador.arrancar();

            assertTrue(servicio.dosRevisiones.await(5, TimeUnit.SECONDS));
        }
    }

    @Test
    @DisplayName("CP-CU02-65: El periodo debe ser mayor que 0; el constructor por defecto revisa cada hora")
    void periodo() {
        ServicioContador servicio = new ServicioContador(false);

        assertThrows(IllegalArgumentException.class, () -> new PlanificadorAvisos(servicio, 0, TimeUnit.SECONDS));
        assertThrows(IllegalArgumentException.class, () -> new PlanificadorAvisos(servicio, -5, TimeUnit.SECONDS));
        assertEquals(60, PlanificadorAvisos.PERIODO_POR_DEFECTO_MINUTOS);
        new PlanificadorAvisos(servicio).close();
    }
}
