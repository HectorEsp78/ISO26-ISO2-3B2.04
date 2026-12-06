package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorCitasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorInformesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorPacientesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorPruebasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorSolicitudesCliente;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicio;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioInformes;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioPruebas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitasSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformes;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioPruebas;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientes;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientesSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudesSocket;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Aplicación JavaFX del cliente. Mientras no exista CU23 arranca directamente en la pantalla de
 * pacientes (DEC-059).
 */
public class AplicacionCliente extends Application {

    /**
     * Con {@code -Dradiodiagnostico.pantalla=citas} se abre la pantalla de CU13, con
     * {@code -Dradiodiagnostico.pantalla=pruebas} la de CU10, con
     * {@code -Dradiodiagnostico.pantalla=solicitudes} la de CU06 y con
     * {@code -Dradiodiagnostico.pantalla=informes} la de CU09, en lugar de la de pacientes.
     */
    public static final String PROPIEDAD_PANTALLA = "radiodiagnostico.pantalla";
    public static final String PANTALLA_CITAS = "citas";
    public static final String PANTALLA_PRUEBAS = "pruebas";
    public static final String PANTALLA_SOLICITUDES = "solicitudes";
    public static final String PANTALLA_INFORMES = "informes";

    @Override
    public void start(Stage ventana) throws IOException {
        String pantalla = System.getProperty(PROPIEDAD_PANTALLA);
        if (PANTALLA_CITAS.equals(pantalla)) {
            abrirCitas(ventana);
            return;
        }
        if (PANTALLA_PRUEBAS.equals(pantalla)) {
            abrirPruebas(ventana);
            return;
        }
        if (PANTALLA_SOLICITUDES.equals(pantalla)) {
            abrirSolicitudes(ventana);
            return;
        }
        if (PANTALLA_INFORMES.equals(pantalla)) {
            abrirInformes(ventana);
            return;
        }
        ServicioPacientes servicio;
        try {
            servicio = FabricaServicio.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorPacientesCliente gestor = new GestorPacientesCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaPacientes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaPacientes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 820, 560);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Gestión de pacientes" + descripcion(servicio));
        ventana.setMinWidth(700);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    private static String descripcion(ServicioPacientes servicio) {
        if (servicio instanceof ServicioPacientesSocket socket) {
            return " · servidor " + socket.host() + ":" + socket.puerto();
        }
        return " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
    }

    /** Pantalla de CU13, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirCitas(Stage ventana) throws IOException {
        ServicioCitas servicio;
        try {
            servicio = FabricaServicioCitas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorCitasCliente gestor = new GestorCitasCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaCitas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaCitas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1020, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioCitasSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Gestión de citas" + donde);
        ventana.setMinWidth(900);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU10, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirPruebas(Stage ventana) throws IOException {
        ServicioPruebas servicio;
        try {
            servicio = FabricaServicioPruebas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorPruebasCliente gestor = new GestorPruebasCliente(servicio,
                FabricaServicioPruebas.idMedico(System::getProperty));

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaPruebas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaPruebas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 900, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Registro de pruebas");
        ventana.setMinWidth(760);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU06, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirSolicitudes(Stage ventana) throws IOException {
        ServicioSolicitudes servicio;
        try {
            servicio = FabricaServicioSolicitudes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorSolicitudesCliente gestor = new GestorSolicitudesCliente(servicio,
                FabricaServicioSolicitudes.idMedico(System::getProperty));

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaSolicitudes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaSolicitudes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 960, 640);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioSolicitudesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Solicitudes de pruebas" + donde);
        ventana.setMinWidth(820);
        ventana.setMinHeight(520);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU09, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirInformes(Stage ventana) throws IOException {
        ServicioInformes servicio;
        try {
            servicio = FabricaServicioInformes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorInformesCliente gestor = new GestorInformesCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaInformes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaInformes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1080, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioInformesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Informes diagnósticos" + donde);
        ventana.setMinWidth(980);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }
}
