package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link PlanificadorSeguimientos} (6.3 «temporizador»): la revisión
 * se ejecuta al arrancar y de forma periódica, un fallo no detiene el planificador y el cierre es
 * limpio. Casos {@code CP-CU07-100..102}.
 */
class PlanificadorSeguimientosPruebasCU07Test {

    @Test
    @DisplayName("CP-CU07-100: arrancar revisa de inmediato y vuelve a revisar cada periodo")
    void cp100() throws InterruptedException {
        ServicioContador servicio = new ServicioContador(3, false);
        try (PlanificadorSeguimientos p = new PlanificadorSeguimientos(servicio, 20, TimeUnit.MILLISECONDS)) {
            p.arrancar();
            assertTrue(servicio.latch.await(5, TimeUnit.SECONDS), "Debe haber al menos 3 revisiones");
        }
    }

    @Test
    @DisplayName("CP-CU07-101: si la revisión lanza una excepción, el planificador sigue funcionando")
    void cp101() throws InterruptedException {
        ServicioContador servicio = new ServicioContador(3, true);
        try (PlanificadorSeguimientos p = new PlanificadorSeguimientos(servicio, 20, TimeUnit.MILLISECONDS)) {
            p.arrancar();
            assertTrue(servicio.latch.await(5, TimeUnit.SECONDS), "Tras el fallo debe seguir revisando");
        }
    }

    @Test
    @DisplayName("CP-CU07-102: close detiene las revisiones, un segundo arrancar no duplica el ejecutor y un periodo <= 0 se rechaza")
    void cp102() throws InterruptedException {
        ServicioContador servicio = new ServicioContador(2, false);
        PlanificadorSeguimientos p = new PlanificadorSeguimientos(servicio, 20, TimeUnit.MILLISECONDS);
        p.arrancar();
        p.arrancar();
        assertTrue(servicio.latch.await(5, TimeUnit.SECONDS));
        p.close();
        int tras = servicio.llamadas.get();
        Thread.sleep(150);
        assertEquals(tras, servicio.llamadas.get(), "Tras close no debe haber más revisiones");
        p.close();
        assertThrows(IllegalArgumentException.class,
                () -> new PlanificadorSeguimientos(servicio, 0, TimeUnit.MINUTES));
        assertEquals(60, PlanificadorSeguimientos.PERIODO_POR_DEFECTO_MINUTOS);
    }

    private static final class ServicioContador implements ISeguimientoService {
        final AtomicInteger llamadas = new AtomicInteger();
        final CountDownLatch latch;
        final boolean fallaLaPrimera;

        ServicioContador(int revisiones, boolean fallaLaPrimera) {
            this.latch = new CountDownLatch(revisiones);
            this.fallaLaPrimera = fallaLaPrimera;
        }

        @Override
        public int revisarSeguimientos() {
            int n = llamadas.incrementAndGet();
            latch.countDown();
            if (fallaLaPrimera && n == 1) {
                throw new IllegalStateException("fallo simulado");
            }
            return 0;
        }

        @Override
        public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PrescripcionSeguimiento> listarSeguimientosPaciente(String dniPaciente) {
            throw new UnsupportedOperationException();
        }
    }
}
