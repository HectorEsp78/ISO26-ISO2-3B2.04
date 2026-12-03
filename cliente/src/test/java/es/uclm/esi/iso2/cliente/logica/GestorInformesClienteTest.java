package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionInformes;
import es.uclm.esi.iso2.cliente.servicio.FiltroInformes;
import es.uclm.esi.iso2.cliente.servicio.ImagenConContenido;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformes;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesEnMemoria.PruebaSimulada;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** La clase de control de CU09 contra el servicio en memoria y contra un servicio que falla. */
class GestorInformesClienteTest {

    private static final String MEDICO = "MED1";

    private GestorInformesCliente gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorInformesCliente(new ServicioInformesEnMemoria(MEDICO, List.of(
                new PruebaSimulada(1, "12345678Z", MEDICO, true),
                new PruebaSimulada(2, "X1234567L", MEDICO, true),
                new PruebaSimulada(3, "87654321X", MEDICO, false))));
    }

    /** Servicio que siempre lanza el error indicado. */
    private static GestorInformesCliente gestorQueFalla(CodigoError codigo, String detalle) {
        ServicioInformes falso = (ServicioInformes) java.lang.reflect.Proxy.newProxyInstance(
                ServicioInformes.class.getClassLoader(), new Class<?>[] {ServicioInformes.class},
                (proxy, metodo, args) -> {
                    throw new ExcepcionInformes(codigo, detalle);
                });
        return new GestorInformesCliente(falso);
    }

    // ------------------------------------------------------------------ crear

    @Test
    void crearInforme() {
        ResultadoInformes<Informe> r = gestor.crear(" 1 ", "Fractura", "Reposo");
        assertTrue(r.exito());
        assertEquals(EstadoInforme.BORRADOR, r.valor().estado());
        assertEquals("Informe n.º 1 creado como borrador.", r.mensaje());
        assertEquals(List.of(), r.camposConError());
        assertFalse(r.sinConexion());
    }

    @Test
    void crearConPruebaNoValida() {
        assertEquals(List.of("idPrueba"), gestor.crear("", "h", "c").camposConError());
        assertEquals(List.of("idPrueba"), gestor.crear("abc", "h", "c").camposConError());
        assertEquals(List.of("idPrueba"), gestor.crear("0", "h", "c").camposConError());
        assertEquals(List.of("idPrueba"), gestor.crear("-4", "h", "c").camposConError());
        assertEquals(List.of("idPrueba"), gestor.crear(null, "h", "c").camposConError());
        assertEquals("Falta el campo obligatorio «Prueba».", gestor.crear(" ", "h", "c").mensaje());
        assertEquals("El campo «Prueba» no es válido: debe ser el número de una prueba.",
                gestor.crear("abc", "h", "c").mensaje());
    }

    @Test
    void crearConTextosNoValidosSenalaElCampo() {
        ResultadoInformes<Informe> sinHallazgos = gestor.crear("1", "  ", "c");
        assertFalse(sinHallazgos.exito());
        assertEquals(List.of("hallazgos"), sinHallazgos.camposConError());
        assertEquals("Falta el campo obligatorio «Hallazgos».", sinHallazgos.mensaje());
        assertNull(sinHallazgos.valor());
        assertEquals(List.of("conclusion"), gestor.crear("1", "h", "x".repeat(1001)).camposConError());
    }

    @Test
    void crearConErroresDelServidor() {
        assertEquals("La prueba todavía no se ha realizado: solo se puede informar una prueba realizada.",
                gestor.crear("3", "h", "c").mensaje());
        assertEquals("No existe ninguna prueba con ese número.", gestor.crear("99", "h", "c").mensaje());
        gestor.crear("1", "h", "c");
        ResultadoInformes<Informe> repetido = gestor.crear("1", "h", "c");
        assertEquals("Ya existe un informe para esa prueba (informe n.º 1).", repetido.mensaje());
        assertEquals(List.of(), repetido.camposConError());
    }

    // ------------------------------------------------- editar y finalizar

    @Test
    void editarUnBorrador() {
        Informe i = gestor.crear("1", "h", "c").valor();
        assertTrue(gestor.puedeEditar(i));
        ResultadoInformes<Informe> r = gestor.editar(i, "nuevo", "otra");
        assertTrue(r.exito());
        assertEquals("nuevo", r.valor().hallazgos());
        assertEquals("Informe n.º 1 guardado.", r.mensaje());
    }

    @Test
    void editarConTextoNoValido() {
        Informe i = gestor.crear("1", "h", "c").valor();
        ResultadoInformes<Informe> r = gestor.editar(i, "", "c");
        assertFalse(r.exito());
        assertEquals(List.of("hallazgos"), r.camposConError());
    }

    @Test
    void unInformeFinalizadoNoSeEditaNiSeFinalizaSinLlamarAlServidor() {
        Informe i = gestor.crear("1", "h", "c").valor();
        Informe finalizado = gestor.finalizar(i).valor();
        assertFalse(gestor.puedeEditar(finalizado));
        assertFalse(gestor.puedeEditar(null));
        assertEquals("El informe ya está finalizado y no se puede modificar.",
                gestor.editar(finalizado, "x", "y").mensaje());
        assertFalse(gestor.finalizar(finalizado).exito());
        // El borrador original sigue siendo el que se guardó
        assertEquals(EstadoInforme.FINALIZADO, gestor.obtener(i.id()).valor().estado());
    }

    @Test
    void finalizarAvisaAlPaciente() {
        Informe i = gestor.crear("1", "h", "c").valor();
        ResultadoInformes<Informe> r = gestor.finalizar(i);
        assertTrue(r.exito());
        assertEquals("Informe n.º 1 finalizado. Se avisará al paciente.", r.mensaje());
        assertTrue(gestor.preguntaConfirmacionFinalizar(i).contains("prueba 1"));
    }

    // ------------------------------------------------------------ buscar

    @Test
    void buscarSinResultados() {
        ResultadoInformes<List<Informe>> r = gestor.buscar("", "", null, null, null);
        assertTrue(r.exito());
        assertEquals(List.of(), r.valor());
        assertEquals("No hay informes que cumplan los filtros.", r.mensaje());
    }

    @Test
    void buscarConUnoYVarios() {
        gestor.crear("1", "h", "c");
        assertEquals("1 informe encontrado.", gestor.buscar(null, null, null, null, null).mensaje());
        gestor.crear("2", "h", "c");
        assertEquals("2 informes encontrados.", gestor.buscar(null, null, null, null, null).mensaje());
        assertEquals(1, gestor.buscar(" x1234567l ", "", null, null, null).valor().size());
        assertEquals(1, gestor.buscar("", "2", null, null, EstadoInforme.BORRADOR).valor().size());
    }

    @Test
    void buscarConFiltrosNoValidos() {
        assertEquals(List.of("dni"), gestor.buscar("123", "", null, null, null).camposConError());
        assertEquals(List.of("idPrueba"), gestor.buscar("", "abc", null, null, null).camposConError());
        LocalDate hoy = LocalDate.of(2026, 11, 26);
        ResultadoInformes<List<Informe>> r = gestor.buscar("", "", hoy, hoy.minusDays(1), null);
        assertEquals(List.of("hasta"), r.camposConError());
        assertEquals("El campo «Fecha hasta» no es válido: debe ser una fecha igual o posterior a la fecha «desde».",
                r.mensaje());
    }

    // ----------------------------------------------------------- imágenes

    @Test
    void subirListarYObtenerImagen() {
        ResultadoInformes<ImagenDiagnostica> subida = gestor.subirImagen("1", "rx.PNG", new byte[] {1, 2});
        assertTrue(subida.exito());
        assertEquals(FormatoImagen.PNG, subida.valor().formato());
        assertEquals("Imagen rx.PNG adjuntada a la prueba 1.", subida.mensaje());

        assertEquals("1 imagen.", gestor.listarImagenes("1").mensaje());
        gestor.subirImagen("1", "otra.jpg", new byte[] {3});
        assertEquals("2 imágenes.", gestor.listarImagenes("1").mensaje());
        assertEquals("La prueba no tiene imágenes.", gestor.listarImagenes("2").mensaje());

        ResultadoInformes<ImagenConContenido> leida = gestor.obtenerImagen(subida.valor().id());
        assertTrue(leida.exito());
        assertEquals(2, leida.valor().contenido().length);
    }

    @Test
    void subirImagenNoValida() {
        assertEquals(List.of("idPrueba"), gestor.subirImagen("x", "a.png", new byte[] {1}).camposConError());
        assertEquals("El formato de la imagen no es válido: solo se admiten ficheros JPG y PNG.",
                gestor.subirImagen("1", "a.dcm", new byte[] {1}).mensaje());
        assertEquals(List.of("contenido"), gestor.subirImagen("1", "a.png", new byte[0]).camposConError());
        assertEquals(List.of("contenido"), gestor.subirImagen("1", "a.png", null).camposConError());
        assertEquals(List.of("nombre"), gestor.subirImagen("1", "", new byte[] {1}).camposConError());
        assertEquals("La imagen es demasiado grande: el máximo es de 5 MB.",
                gestor.subirImagen("1", "a.png", new byte[5 * 1024 * 1024 + 1]).mensaje());
    }

    @Test
    void listarImagenesConPruebaNoValida() {
        assertEquals(List.of("idPrueba"), gestor.listarImagenes("").camposConError());
        assertEquals("No existe ninguna prueba con ese número.", gestor.listarImagenes("99").mensaje());
    }

    @Test
    void obtenerImagenNoDisponible() {
        assertEquals("La imagen no está disponible.", gestor.obtenerImagen(5).mensaje());
    }

    // ----------------------------------------------------- errores del servicio

    @Test
    void sinConexion() {
        GestorInformesCliente sinRed = gestorQueFalla(CodigoError.SIN_CONEXION, null);
        ResultadoInformes<Informe> r = sinRed.crear("1", "h", "c");
        assertTrue(r.sinConexion());
        assertFalse(r.exito());
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.", r.mensaje());
    }

    @Test
    void errorDeCampoDelServidorSeSenala() {
        GestorInformesCliente falla = gestorQueFalla(CodigoError.CAMPO_NO_VALIDO, "hallazgos");
        ResultadoInformes<Informe> r = falla.crear("1", "h", "c");
        assertEquals(List.of("hallazgos"), r.camposConError());
    }

    @Test
    void otrosErroresDelServidor() {
        assertEquals(List.of(), gestorQueFalla(CodigoError.ERROR_INTERNO, null).obtener(1).camposConError());
        assertEquals(List.of(), gestorQueFalla(CodigoError.INFORME_YA_EXISTE, "3").crear("1", "h", "c")
                .camposConError());
        assertFalse(gestorQueFalla(CodigoError.PETICION_NO_VALIDA, null).buscar("", "", null, null, null).exito());
    }

    @Test
    void filtroSinNada() {
        FiltroInformes f = FiltroInformes.ninguno();
        assertNull(f.dni());
        assertNull(f.idPrueba());
        assertNull(f.estado());
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use (GestorInformesCliente)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-07 / CP-CU09-10 / CP-CU09-11: Ciclo crear, editar y finalizar informe desde el gestor cliente")
        void cpCu0907Y10Y11CicloCompletoCliente() {
            ResultadoInformes<Informe> creado = gestor.crear(" 1 ", "  Sin hallazgos; OK\nL2  ", "Normal");
            assertTrue(creado.exito());
            assertEquals(EstadoInforme.BORRADOR, creado.valor().estado());
            assertEquals("Sin hallazgos; OK\nL2", creado.valor().hallazgos());

            ResultadoInformes<Informe> editado = gestor.editar(creado.valor(), "  Actualizado  ", "Nueva conclusión");
            assertTrue(editado.exito());
            assertEquals(creado.valor().id(), editado.valor().id());
            assertEquals("Actualizado", editado.valor().hallazgos());

            assertTrue(gestor.preguntaConfirmacionFinalizar(editado.valor()).contains("prueba 1"));
            ResultadoInformes<Informe> finalizado = gestor.finalizar(editado.valor());
            assertTrue(finalizado.exito());
            assertEquals(EstadoInforme.FINALIZADO, finalizado.valor().estado());
        }

        @Test
        @DisplayName("CP-CU09-13 / CP-CU09-16: Búsqueda con resultados y sin resultados (FA-05)")
        void cpCu0913Y16BusquedaConYSinResultados() {
            ResultadoInformes<List<Informe>> vacio = gestor.buscar("", "", null, null, null);
            assertTrue(vacio.exito());
            assertTrue(vacio.valor().isEmpty());
            assertEquals("No hay informes que cumplan los filtros.", vacio.mensaje());

            gestor.crear("1", "h1", "c1");
            gestor.crear("2", "h2", "c2");
            ResultadoInformes<List<Informe>> todos = gestor.buscar(null, null, null, null, null);
            assertTrue(todos.exito());
            assertEquals(2, todos.valor().size());
            assertEquals("2 informes encontrados.", todos.mensaje());
        }

        @Test
        @DisplayName("CP-CU09-28 / CP-CU09-29: Subir imagen con formato no permitido o contenido nulo")
        void cpCu0928Y29SubirImagenInvalida() {
            ResultadoInformes<ImagenDiagnostica> formatoMal = gestor.subirImagen("1", "rx.dcm", new byte[] {1, 2});
            assertFalse(formatoMal.exito());
            assertEquals("El formato de la imagen no es válido: solo se admiten ficheros JPG y PNG.",
                    formatoMal.mensaje());

            ResultadoInformes<ImagenDiagnostica> contenidoNulo = gestor.subirImagen("1", "rx.png", null);
            assertFalse(contenidoNulo.exito());
            assertEquals(List.of("contenido"), contenidoNulo.camposConError());
        }

        @Test
        @DisplayName("CP-CU09-34 / CP-CU09-35: Crear informe con idPrueba vacío, no numérico, 0 o negativo")
        void cpCu0934Y35CrearIdPruebaInvalido() {
            assertEquals(List.of("idPrueba"), gestor.crear("", "h", "c").camposConError());
            assertEquals(List.of("idPrueba"), gestor.crear("abc", "h", "c").camposConError());
            assertEquals(List.of("idPrueba"), gestor.crear("0", "h", "c").camposConError());
            assertEquals(List.of("idPrueba"), gestor.crear("-4", "h", "c").camposConError());
        }

        @Test
        @DisplayName("CP-CU09-40 / CP-CU09-43: Editar o finalizar informe null o ya FINALIZADO se rechaza en cliente")
        void cpCu0940Y43InformeNullOFinalizado() {
            assertFalse(gestor.editar(null, "h", "c").exito());
            assertFalse(gestor.finalizar(null).exito());

            Informe creado = gestor.crear("1", "h", "c").valor();
            Informe finalizado = gestor.finalizar(creado).valor();
            ResultadoInformes<Informe> editarFin = gestor.editar(finalizado, "nuevo", "nueva");
            assertFalse(editarFin.exito());
            assertEquals("El informe ya está finalizado y no se puede modificar.", editarFin.mensaje());
        }

        @Test
        @DisplayName("CP-CU09-46 / CP-CU09-47 / CP-CU09-49: Buscar con DNI inválido, idPrueba inválido o rango invertido")
        void cpCu0946Y47Y49BuscarFiltrosInvalidos() {
            assertEquals(List.of("dni"), gestor.buscar("123", "", null, null, null).camposConError());
            assertEquals(List.of("idPrueba"), gestor.buscar("", "abc", null, null, null).camposConError());
            assertEquals(List.of("idPrueba"), gestor.buscar("", "0", null, null, null).camposConError());
            LocalDate hoy = LocalDate.of(2026, 11, 26);
            assertEquals(List.of("hasta"), gestor.buscar("", "", hoy, hoy.minusDays(1), null).camposConError());
        }

        @Test
        @DisplayName("CP-CU09-60: Sin conexión con el servidor devuelve sinConexion=true (CEI-26, FA-12)")
        void cpCu0960SinConexion() {
            GestorInformesCliente sinRed = gestorQueFalla(CodigoError.SIN_CONEXION, null);
            ResultadoInformes<Informe> r = sinRed.crear("1", "h", "c");
            assertFalse(r.exito());
            assertTrue(r.sinConexion());
        }
    }
}
