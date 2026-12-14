package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Prueba de integración de CU20 con el servidor completo: sockets y H2 con el esquema de MySQL. */
class ServidorIntegracionTest {

    @TempDir
    Path imagenes;

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0), linea);
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("CP-CU20-51: integración CU20: alta, modificación, activación y prueba de conexión por sockets con H2")
    void integracionPorSocket() throws Exception {
        FabricaConexiones conexiones = BaseDatosIntegracion.nueva();
        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                salida.println(ProtocoloIntegracion.peticionListar());
                assertEquals(3, ProtocoloIntegracion.sistemasDesdeCampos(datos(entrada.readLine())).size());

                salida.println(ProtocoloIntegracion.peticionCrear("PACS de planta", TipoSistemaExterno.RIS_PACS,
                        "dicom://pacs.example:104"));
                SistemaExterno creado = ProtocoloIntegracion.sistemaDesdeCampos(datos(entrada.readLine()));
                assertTrue(creado.activo());
                assertEquals(EstadoConexion.SIN_PROBAR, creado.estadoConexion());

                salida.println(ProtocoloIntegracion.peticionCrear("pacs DE PLANTA", TipoSistemaExterno.RIS_PACS,
                        "dicom://otro.example"));
                assertEquals("ERROR;SISTEMA_EXTERNO_DUPLICADO", entrada.readLine());
                salida.println(ProtocoloIntegracion.peticionCrear("Lab", TipoSistemaExterno.HCE, "dicom://lab.example"));
                assertEquals("ERROR;CAMPO_NO_VALIDO;direccion", entrada.readLine());

                salida.println(ProtocoloIntegracion.peticionProbarConexion(creado.id()));
                PruebaConexion prueba = ProtocoloIntegracion.pruebaDesdeCampos(datos(entrada.readLine()));
                assertTrue(prueba.correcta());
                assertTrue(prueba.mensaje().contains("DICOM"));

                salida.println(ProtocoloIntegracion.peticionModificar(creado.id(), "PACS de planta",
                        TipoSistemaExterno.RIS_PACS, "dicom://pacs.invalid:104"));
                assertEquals(EstadoConexion.SIN_PROBAR,
                        ProtocoloIntegracion.sistemaDesdeCampos(datos(entrada.readLine())).estadoConexion());
                salida.println(ProtocoloIntegracion.peticionProbarConexion(creado.id()));
                assertFalse(ProtocoloIntegracion.pruebaDesdeCampos(datos(entrada.readLine())).correcta());

                salida.println(ProtocoloIntegracion.peticionCambiarEstado(creado.id(), false));
                assertFalse(ProtocoloIntegracion.sistemaDesdeCampos(datos(entrada.readLine())).activo());
                salida.println(ProtocoloIntegracion.peticionProbarConexion(creado.id()));
                assertEquals("ERROR;SISTEMA_EXTERNO_INACTIVO", entrada.readLine());
                salida.println(ProtocoloIntegracion.peticionProbarConexion(99));
                assertEquals("ERROR;SISTEMA_EXTERNO_NO_ENCONTRADO", entrada.readLine());
            }
        }
    }
}
