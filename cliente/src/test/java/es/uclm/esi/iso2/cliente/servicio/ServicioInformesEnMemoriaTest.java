package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ServicioInformesEnMemoria.PruebaSimulada;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Las reglas de CU09 aplicadas por el servicio en memoria (las mismas que aplica el servidor). */
class ServicioInformesEnMemoriaTest {

    private static final String MEDICO = "MED1";
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-26T12:30:45Z"), ZoneOffset.UTC);

    private ServicioInformesEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioInformesEnMemoria(MEDICO, List.of(
                new PruebaSimulada(1, "12345678Z", MEDICO, true),
                new PruebaSimulada(2, "X1234567L", MEDICO, true),
                new PruebaSimulada(3, "87654321X", MEDICO, false),
                new PruebaSimulada(4, "12345678Z", "OTRO", true)), RELOJ);
    }

    private static void esperarError(CodigoError codigo, String detalle, Runnable operacion) {
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, operacion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ------------------------------------------------------------------ crear

    @Test
    void crearInformeBorrador() {
        Informe i = servicio.crear(1, "  Fractura  ", " Reposo ");
        assertEquals(1, i.id());
        assertEquals("12345678Z", i.dni());
        assertEquals(MEDICO, i.idMedico());
        assertEquals("Fractura", i.hallazgos());
        assertEquals("Reposo", i.conclusion());
        assertEquals(EstadoInforme.BORRADOR, i.estado());
        assertEquals(2026, i.fechaCreacion().getYear());
        assertEquals(0, i.fechaCreacion().getSecond());
        assertEquals(null, i.fechaFinalizacion());
    }

    @Test
    void crearConTextosNoValidos() {
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos", () -> servicio.crear(1, " ", "c"));
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "conclusion", () -> servicio.crear(1, "h", null));
        esperarError(CodigoError.CAMPO_NO_VALIDO, "hallazgos", () -> servicio.crear(1, "a".repeat(4001), "c"));
    }

    @Test
    void crearConPruebaInexistenteNoRealizadaOAjena() {
        esperarError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.crear(99, "h", "c"));
        esperarError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.crear(4, "h", "c"));
        esperarError(CodigoError.PRUEBA_NO_REALIZADA, null, () -> servicio.crear(3, "h", "c"));
    }

    @Test
    void soloUnInformePorPrueba() {
        Informe primero = servicio.crear(1, "h", "c");
        esperarError(CodigoError.INFORME_YA_EXISTE, String.valueOf(primero.id()), () -> servicio.crear(1, "otro", "c"));
        assertEquals(1, servicio.todos().size());
    }

    // ------------------------------------------------- editar y finalizar

    @Test
    void editarUnBorrador() {
        Informe i = servicio.crear(1, "h", "c");
        Informe editado = servicio.editar(i.id(), "nuevo", "otra");
        assertEquals(i.id(), editado.id());
        assertEquals("nuevo", editado.hallazgos());
        assertEquals("otra", editado.conclusion());
        assertEquals(i.fechaCreacion(), editado.fechaCreacion());
        assertEquals(editado, servicio.obtener(i.id()));
    }

    @Test
    void editarConTextosNoValidosNoCambiaNada() {
        Informe i = servicio.crear(1, "h", "c");
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos", () -> servicio.editar(i.id(), "", "c"));
        assertEquals(i, servicio.obtener(i.id()));
    }

    @Test
    void editarUnInformeInexistente() {
        esperarError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.editar(5, "h", "c"));
    }

    @Test
    void finalizarYDespuesNoSePuedeEditarNiFinalizar() {
        Informe i = servicio.crear(1, "h", "c");
        Informe finalizado = servicio.finalizar(i.id());
        assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
        assertTrue(finalizado.fechaFinalizacion() != null);
        esperarError(CodigoError.INFORME_NO_EDITABLE, null, () -> servicio.editar(i.id(), "x", "y"));
        esperarError(CodigoError.INFORME_NO_EDITABLE, null, () -> servicio.finalizar(i.id()));
        assertEquals("h", servicio.obtener(i.id()).hallazgos());
    }

    @Test
    void finalizarUnInformeInexistente() {
        esperarError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.finalizar(5));
    }

    @Test
    void obtenerUnInformeInexistente() {
        esperarError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.obtener(5));
    }

    // ------------------------------------------------------------ buscar

    @Test
    void buscarSinFiltrosDevuelveTodosDelMasRecienteAlMasAntiguo() {
        servicio.crear(1, "h", "c");
        servicio.crear(2, "h", "c");
        List<Informe> todos = servicio.buscar(FiltroInformes.ninguno());
        assertEquals(List.of(2L, 1L), todos.stream().map(Informe::id).toList());
    }

    @Test
    void buscarConFiltros() {
        servicio.crear(1, "h", "c");
        Informe segundo = servicio.crear(2, "h", "c");
        servicio.finalizar(segundo.id());
        LocalDate hoy = LocalDate.of(2026, 11, 26);

        assertEquals(1, servicio.buscar(new FiltroInformes("x1234567l", null, null, null, null)).size());
        assertEquals(0, servicio.buscar(new FiltroInformes("87654321X", null, null, null, null)).size());
        assertEquals(1, servicio.buscar(new FiltroInformes(null, 1L, null, null, null)).size());
        assertEquals(1, servicio.buscar(new FiltroInformes("", null, null, null, EstadoInforme.FINALIZADO)).size());
        assertEquals(2, servicio.buscar(new FiltroInformes(null, null, hoy, hoy, null)).size());
        assertEquals(0, servicio.buscar(new FiltroInformes(null, null, hoy.plusDays(1), null, null)).size());
        assertEquals(0, servicio.buscar(new FiltroInformes(null, null, null, hoy.minusDays(1), null)).size());
    }

    @Test
    void buscarConFiltrosNoValidos() {
        esperarError(CodigoError.CAMPO_NO_VALIDO, "dni",
                () -> servicio.buscar(new FiltroInformes("123", null, null, null, null)));
        LocalDate hoy = LocalDate.of(2026, 11, 26);
        esperarError(CodigoError.CAMPO_NO_VALIDO, "hasta",
                () -> servicio.buscar(new FiltroInformes(null, null, hoy, hoy.minusDays(1), null)));
    }

    @Test
    void noSeVenLosInformesDeOtroMedico() {
        servicio.crear(1, "h", "c");
        ServicioInformesEnMemoria otro = new ServicioInformesEnMemoria("OTRO", List.of(), RELOJ);
        assertEquals(0, otro.buscar(FiltroInformes.ninguno()).size());
        esperarError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> otro.obtener(1));
    }

    // ----------------------------------------------------------- imágenes

    @Test
    void subirListarYObtenerUnaImagen() {
        byte[] contenido = {1, 2, 3};
        ImagenDiagnostica imagen = servicio.subirImagen(1, " rx.png ", FormatoImagen.PNG, contenido);
        assertEquals("rx.png", imagen.nombre());
        assertEquals(3, imagen.tamano());
        assertEquals(1, imagen.idPrueba());
        assertEquals(List.of(imagen), servicio.listarImagenes(1));
        assertEquals(List.of(), servicio.listarImagenes(2));
        ImagenConContenido leida = servicio.obtenerImagen(imagen.id());
        assertEquals(imagen, leida.imagen());
        assertArrayEquals(contenido, leida.contenido());
    }

    @Test
    void laImagenGuardadaNoCambiaSiSeModificaElArrayOriginal() {
        byte[] contenido = {1, 2, 3};
        ImagenDiagnostica imagen = servicio.subirImagen(1, "rx.png", FormatoImagen.PNG, contenido);
        contenido[0] = 9;
        assertArrayEquals(new byte[] {1, 2, 3}, servicio.obtenerImagen(imagen.id()).contenido());
    }

    @Test
    void subirImagenNoValida() {
        byte[] ok = {1};
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.subirImagen(1, " ", FormatoImagen.PNG, ok));
        esperarError(CodigoError.IMAGEN_FORMATO_NO_VALIDO, null, () -> servicio.subirImagen(1, "a.gif", null, ok));
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                () -> servicio.subirImagen(1, "a.png", FormatoImagen.PNG, new byte[0]));
        esperarError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                () -> servicio.subirImagen(1, "a.png", FormatoImagen.PNG, null));
        esperarError(CodigoError.IMAGEN_DEMASIADO_GRANDE, null,
                () -> servicio.subirImagen(1, "a.png", FormatoImagen.PNG, new byte[5 * 1024 * 1024 + 1]));
        assertEquals(List.of(), servicio.listarImagenes(1));
    }

    @Test
    void imagenesDePruebasInexistentesOAjenas() {
        byte[] ok = {1};
        esperarError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.subirImagen(99, "a.png", FormatoImagen.PNG, ok));
        esperarError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.subirImagen(4, "a.png", FormatoImagen.PNG, ok));
        esperarError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.listarImagenes(99));
        esperarError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.listarImagenes(4));
    }

    @Test
    void imagenInexistente() {
        esperarError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> servicio.obtenerImagen(42));
    }

    @Test
    void imagenDeOtroMedicoNoEstaDisponible() {
        ServicioInformesEnMemoria otro = new ServicioInformesEnMemoria("OTRO", List.of(
                new PruebaSimulada(1, "12345678Z", MEDICO, true)), RELOJ);
        // El servicio de OTRO no puede subir a una prueba de MED1 ni ver sus imágenes.
        esperarError(CodigoError.PRUEBA_NO_PERMITIDA, null,
                () -> otro.subirImagen(1, "a.png", FormatoImagen.PNG, new byte[] {1}));
        esperarError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> otro.obtenerImagen(1));
    }

    @Test
    void datosDeEjemplo() {
        ServicioInformesEnMemoria ejemplo = ServicioInformesEnMemoria.conDatosDeEjemplo("MEDICO1");
        assertEquals(1, ejemplo.crear(1, "h", "c").id());
        esperarError(CodigoError.PRUEBA_NO_REALIZADA, null, () -> ejemplo.crear(3, "h", "c"));
        esperarError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> ejemplo.crear(4, "h", "c"));
    }

    @Test
    void relojPorDefecto() {
        ServicioInformesEnMemoria s = new ServicioInformesEnMemoria(MEDICO,
                List.of(new PruebaSimulada(1, "12345678Z", MEDICO, true)));
        assertEquals(EstadoInforme.BORRADOR, s.crear(1, "h", "c").estado());
    }
}
