package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosNotificaciones;
import es.uclm.esi.iso2.cliente.logica.GestorNotificacionesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoNotificaciones;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Controlador de la pantalla de CU02 (frontera PantallaNotificaciones). Solo muestra lo que
 * devuelve {@link GestorNotificacionesCliente}; no contiene lógica (DEC-059, DEC-060 y DEC-107).
 */
public class PantallaNotificaciones {

    private final GestorNotificacionesCliente gestor;

    @FXML private TableView<Notificacion> tablaNotificaciones;
    @FXML private Button botonActualizar;
    @FXML private Button botonAbrir;
    @FXML private Label mensaje;

    public PantallaNotificaciones(GestorNotificacionesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columna("Estado", 120, n -> FormatosNotificaciones.estado(n.estado()));
        columna("Fecha", 140, n -> FormatosNotificaciones.fechaHora(n.fechaCreacion()));
        columna("Tipo", 190, n -> FormatosNotificaciones.tipo(n.tipo()));
        columna("Asunto", 330, Notificacion::asunto);
        // Las que todavía no se han abierto se distinguen en negrita.
        tablaNotificaciones.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(Notificacion n, boolean vacia) {
                super.updateItem(n, vacia);
                setStyle(!vacia && n != null && FormatosNotificaciones.sinLeer(n) ? "-fx-font-weight: bold;" : "");
            }
        });
        tablaNotificaciones.setPlaceholder(new Label("Cargando tus notificaciones…"));
        tablaNotificaciones.getSelectionModel().selectedItemProperty()
                .addListener((o, antes, ahora) -> botonAbrir.setDisable(ahora == null));
        tablaNotificaciones.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                abrir();
            }
        });
        actualizar();
    }

    private void columna(String titulo, double ancho, Function<Notificacion, String> valor) {
        TableColumn<Notificacion, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaNotificaciones.getColumns().add(c);
    }

    // ---- Flujo 6.4: consultar ----

    @FXML
    private void actualizar() {
        TareaNotificaciones.ejecutar(gestor::listar, this::ocupado, resultado -> {
            if (resultado.exito()) {
                List<Notificacion> lista = resultado.valor();
                tablaNotificaciones.setItems(FXCollections.observableArrayList(lista));
                tablaNotificaciones.setPlaceholder(new Label(resultado.mensaje()));
                long sinLeer = lista.stream().filter(FormatosNotificaciones::sinLeer).count();
                informar(lista.isEmpty() ? resultado.mensaje()
                        : lista.size() + (lista.size() == 1 ? " notificación" : " notificaciones")
                                + (sinLeer == 0 ? "." : ", " + sinLeer + " sin leer."));
            } else {
                tablaNotificaciones.getItems().clear();
                tablaNotificaciones.setPlaceholder(new Label(""));
                mostrarError(resultado);
            }
        });
    }

    // ---- Flujo 6.4: abrir ----

    @FXML
    private void abrir() {
        Notificacion elegida = tablaNotificaciones.getSelectionModel().getSelectedItem();
        if (elegida == null) {
            return;
        }
        TareaNotificaciones.ejecutar(() -> gestor.abrir(elegida.id()), this::ocupado, resultado -> {
            if (resultado.exito()) {
                mostrarNotificacion(resultado.valor());
                actualizar();
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrarNotificacion(Notificacion n) {
        GridPane datos = new GridPane();
        datos.setHgap(10);
        datos.setVgap(6);
        fila(datos, 0, "Tipo", FormatosNotificaciones.tipo(n.tipo()));
        fila(datos, 1, "Fecha", FormatosNotificaciones.fechaHora(n.fechaCreacion()));
        fila(datos, 2, "Asunto", n.asunto());
        TextArea texto = new TextArea(n.mensaje());
        texto.setEditable(false);
        texto.setWrapText(true);
        texto.setPrefRowCount(6);
        VBox contenido = new VBox(12, datos, texto);
        contenido.setPadding(new Insets(10));

        Dialog<Void> dialogo = new Dialog<>();
        dialogo.initOwner(mensaje.getScene().getWindow());
        dialogo.setTitle("Notificación");
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.getDialogPane().setPrefWidth(520);
        dialogo.showAndWait();
    }

    private static void fila(GridPane rejilla, int fila, String etiqueta, String valor) {
        Label nombre = new Label(etiqueta + ":");
        nombre.setStyle("-fx-font-weight: bold;");
        Label dato = new Label(valor);
        dato.setWrapText(true);
        rejilla.addRow(fila, nombre, dato);
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        botonActualizar.setDisable(ocupado);
        if (ocupado) {
            botonAbrir.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            botonAbrir.setDisable(tablaNotificaciones.getSelectionModel().getSelectedItem() == null);
        }
    }

    private void mostrarError(ResultadoNotificaciones<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }
}
