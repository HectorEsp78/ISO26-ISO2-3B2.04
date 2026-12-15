package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.servidor.integracion.BaseDatosIntegracion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas cruzadas de CU20 (DEC-052) con el servidor completo, sockets reales y H2: lo que sobrevive a
 * un reinicio, UTF-8 y escapes por el cable y dos altas simultáneas del mismo nombre. Complementan a
 * {@code ServidorIntegracionTest} (CP-CU20-51), que no se modifica.
 */
class ServidorIntegracionPruebasCU20Test {

    @TempDir
    Path imagenes;

    /** Una línea de petición y su línea de respuesta por un socket de verdad. */
    private static String pedir(int puerto, String peticion) throws Exception {
        try (Socket socket = new Socket("localhost", puerto);
             PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            salida.println(peticion);
            return entrada.readLine();
        }
    }

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0), linea);
        return campos.subList(1, campos.size());
    }

    private static List<SistemaExterno> listar(int puerto) throws Exception {
        return ProtocoloIntegracion.sistemasDesdeCampos(datos(pedir(puerto, ProtocoloIntegracion.peticionListar())));
    }

    @Test
    @DisplayName("CP-CU20-165: alta y prueba de conexión, parar y volver a arrancar sobre la misma base de datos → el sistema, su CORRECTA y su fecha siguen ahí")
    void cp165ElSistemaYSuPruebaSobrevivenAlReinicio() throws Exception {
        FabricaConexiones conexiones = BaseDatosIntegracion.nueva();
        PruebaConexion prueba;
        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            SistemaExterno creado = ProtocoloIntegracion.sistemaDesdeCampos(datos(pedir(servidor.puerto(),
                    ProtocoloIntegracion.peticionCrear("Radiología Ñ", TipoSistemaExterno.RIS_PACS,
                            "dicom://pacs.example:104"))));
            prueba = ProtocoloIntegracion.pruebaDesdeCampos(datos(pedir(servidor.puerto(),
                    ProtocoloIntegracion.peticionProbarConexion(creado.id()))));
            assertTrue(prueba.correcta());
        }

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            SistemaExterno guardado = listar(servidor.puerto()).stream()
                    .filter(s -> s.id() == prueba.sistema().id()).findFirst().orElseThrow();

            assertEquals("Radiología Ñ", guardado.nombre());
            assertEquals(EstadoConexion.CORRECTA, guardado.estadoConexion());
            assertNotNull(guardado.ultimaPrueba());
            assertEquals(prueba.sistema().ultimaPrueba(), guardado.ultimaPrueba());
        }
    }

    @Test
    @DisplayName("CP-CU20-166: alta con nombre «Admisión Ñandú; \\ ü» por un socket real → UTF-8 y escapes vuelven idénticos al listar")
    void cp166Utf8YEscapesPorElSocket() throws Exception {
        String nombre = "Admisión Ñandú; \\ ü";
        try (Servidor servidor = Servidor.crear(0, BaseDatosIntegracion.nueva(), imagenes)) {
            servidor.arrancar();

            datos(pedir(servidor.puerto(),
                    ProtocoloIntegracion.peticionCrear(nombre, TipoSistemaExterno.ADMISION, "mllp://a.example:2575")));

            assertTrue(listar(servidor.puerto()).stream().anyMatch(s -> s.nombre().equals(nombre)));
        }
    }

    @Test
    @DisplayName("CP-CU20-167: dos clientes dan de alta a la vez «PACS simultáneo» → una respuesta OK y otra SISTEMA_EXTERNO_DUPLICADO, y queda un solo sistema")
    void cp167DosAltasSimultaneasDelMismoNombre() throws Exception {
        String peticion = ProtocoloIntegracion.peticionCrear("PACS simultáneo", TipoSistemaExterno.RIS_PACS,
                "dicom://pacs.example:104");
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try (Servidor servidor = Servidor.crear(0, BaseDatosIntegracion.nueva(), imagenes)) {
            servidor.arrancar();
            CountDownLatch salida = new CountDownLatch(1);
            List<Future<String>> respuestas = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Callable<String> alta = () -> {
                    salida.await();
                    return pedir(servidor.puerto(), peticion);
                };
                respuestas.add(hilos.submit(alta));
            }
            salida.countDown();

            List<String> lineas = new ArrayList<>();
            for (Future<String> f : respuestas) {
                lineas.add(f.get(10, TimeUnit.SECONDS));
            }

            assertEquals(1, lineas.stream().filter(l -> l.startsWith("OK;")).count(), lineas.toString());
            assertEquals(1, lineas.stream().filter(l -> l.equals("ERROR;SISTEMA_EXTERNO_DUPLICADO")).count(),
                    lineas.toString());
            assertEquals(1, listar(servidor.puerto()).stream()
                    .filter(s -> s.nombre().equals("PACS simultáneo")).count());
        } finally {
            hilos.shutdownNow();
        }
    }
}
