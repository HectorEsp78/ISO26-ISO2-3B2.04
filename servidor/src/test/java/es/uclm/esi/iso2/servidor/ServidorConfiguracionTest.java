package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
import es.uclm.esi.iso2.servidor.configuracion.BaseDatosConfiguracion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Prueba de integración de CU17 con el servidor completo: sockets y H2 con el esquema de MySQL. */
class ServidorConfiguracionTest {

    @TempDir
    Path imagenes;

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0), linea);
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("Integración CU17: tipos de prueba y horario por sockets con datos en H2")
    void configuracionPorSocket() throws Exception {
        FabricaConexiones conexiones = BaseDatosConfiguracion.nueva();
        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                salida.println(ProtocoloConfiguracion.peticionListarTipos());
                List<TipoPrueba> tipos = ProtocoloConfiguracion.tiposDesdeCampos(datos(entrada.readLine()));
                assertEquals(4, tipos.size());
                assertFalse(tipos.stream().filter(t -> t.id() == 4).findFirst().orElseThrow().activo());

                salida.println(ProtocoloConfiguracion.peticionCrearTipo("Mamografía", 20, "Sin desodorante", false, true));
                TipoPrueba creado = ProtocoloConfiguracion.tipoDesdeCampos(datos(entrada.readLine()));
                assertEquals("Mamografía", creado.nombre());
                assertTrue(creado.activo());

                salida.println(ProtocoloConfiguracion.peticionCrearTipo("mamografía", 30, "", false, false));
                assertEquals("ERROR;TIPO_PRUEBA_DUPLICADO", entrada.readLine());

                salida.println(ProtocoloConfiguracion.peticionModificarTipo(creado.id(), "Mamografía digital", 25, "", true, true));
                TipoPrueba modificado = ProtocoloConfiguracion.tipoDesdeCampos(datos(entrada.readLine()));
                assertEquals(25, modificado.duracionMinutos());
                assertTrue(modificado.requiereContraste());

                salida.println(ProtocoloConfiguracion.peticionCambiarEstadoTipo(creado.id(), false));
                assertFalse(ProtocoloConfiguracion.tipoDesdeCampos(datos(entrada.readLine())).activo());
                salida.println(ProtocoloConfiguracion.peticionCambiarEstadoTipo(99, false));
                assertEquals("ERROR;TIPO_PRUEBA_NO_ENCONTRADO", entrada.readLine());
                salida.println(ProtocoloConfiguracion.peticionCrearTipo("Eco", 7, "", false, false));
                assertEquals("ERROR;CAMPO_NO_VALIDO;duracionMinutos", entrada.readLine());

                salida.println(ProtocoloConfiguracion.peticionObtenerHorario());
                assertEquals(5, ProtocoloConfiguracion.horarioDesdeCampos(datos(entrada.readLine())).size());

                salida.println(ProtocoloConfiguracion.peticionGuardarHorarioDia(6, List.of(
                        new TramoHorario(LocalTime.of(9, 0), LocalTime.of(13, 0)))));
                List<TramoSemanal> horario = ProtocoloConfiguracion.horarioDesdeCampos(datos(entrada.readLine()));
                assertEquals(6, horario.size());
                assertEquals(new TramoSemanal(6, LocalTime.of(9, 0), LocalTime.of(13, 0)), horario.get(5));

                salida.println(ProtocoloConfiguracion.peticionGuardarHorarioDia(1, List.of(
                        new TramoHorario(LocalTime.of(8, 0), LocalTime.of(14, 0)),
                        new TramoHorario(LocalTime.of(13, 0), LocalTime.of(20, 0)))));
                assertEquals("ERROR;HORARIO_SOLAPADO;tramos", entrada.readLine());
                salida.println(ProtocoloConfiguracion.peticionGuardarHorarioDia(1, List.of()));
                assertEquals(5, ProtocoloConfiguracion.horarioDesdeCampos(datos(entrada.readLine())).size());
                salida.println(ProtocoloConfiguracion.peticionGuardarHorarioDia(8, List.of()));
                assertEquals("ERROR;CAMPO_NO_VALIDO;dia", entrada.readLine());
            }
        }
    }
}
