package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosHistorial;
import es.uclm.esi.iso2.cliente.logica.GestorHistorialCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesHistorial;
import es.uclm.esi.iso2.cliente.logica.ResultadoHistorial;
import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Controlador de la pantalla de CU03 (frontera PantallaHistorial). Solo muestra lo que devuelve
 * {@link GestorHistorialCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaHistorial {

    private final GestorHistorialCliente gestor;
    private final String dniInicial;

    @FXML private TextField campoDni;
    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private Button botonConsultar;
    @FXML private TableView<PruebaHistorial> tablaHistorial;
    @FXML private Button botonDetalle;
    @FXML private Label mensaje;

    /**
     * @param dniInicial DNI/NIE con el que se arranca (provisional hasta CU23, DEC-099); si está
     *                   vacío el paciente lo escribe
     */
    public PantallaHistorial(GestorHistorialCliente gestor, String dniInicial) {
        this.gestor = gestor;
        this.dniInicial = dniInicial == null ? "" : dniInicial;
    }

    @FXML
    private void initialize() {
        columna("Fecha y hora", 140, p -> FormatosHistorial.aPantalla(p.fechaHoraRealizacion()));
        columna("Prueba", 240, p -> FormatosHistorial.textoOGuion(p.tipoPrueba()));
        columna("Médico", 120, PruebaHistorial::idMedico);
        columna("Informe", 110, FormatosHistorial::estadoInforme);
        tablaHistorial.setPlaceholder(new Label("Escribe tu DNI/NIE y pulsa «Consultar»."));
        tablaHistorial.getSelectionModel().selectedItemProperty()
                .addListener((o, antes, ahora) -> botonDetalle.setDisable(ahora == null));
        tablaHistorial.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                verDetalle();
            }
        });
        campoDni.setText(dniInicial);
        if (!dniInicial.isBlank()) {
            consultar();
        }
    }

    private void columna(String titulo, double ancho, Function<PruebaHistorial, String> valor) {
        TableColumn<PruebaHistorial, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaHistorial.getColumns().add(c);
    }

    // ---- Flujo 6.1: historial ----

    @FXML
    private void consultar() {
        String dni = campoDni.getText();
        String desde = filtroDesde.getText();
        String hasta = filtroHasta.getText();
        TareaHistorial.ejecutar(() -> gestor.consultar(dni, desde, hasta), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                List<PruebaHistorial> pruebas = resultado.valor();
                tablaHistorial.setItems(FXCollections.observableArrayList(pruebas));
                tablaHistorial.setPlaceholder(new Label(resultado.mensaje()));
                informar(pruebas.isEmpty() ? resultado.mensaje()
                        : pruebas.size() + (pruebas.size() == 1 ? " prueba realizada." : " pruebas realizadas."));
            } else {
                tablaHistorial.getItems().clear();
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void limpiarFiltros() {
        filtroDesde.clear();
        filtroHasta.clear();
        consultar();
    }

    // ---- Flujo 6.2: detalle ----

    @FXML
    private void verDetalle() {
        PruebaHistorial prueba = tablaHistorial.getSelectionModel().getSelectedItem();
        if (prueba == null) {
            return;
        }
        String dni = campoDni.getText();
        TareaHistorial.ejecutar(() -> gestor.obtener(dni, prueba.idPrueba()), this::ocupado, resultado -> {
            if (resultado.exito()) {
                informar("");
                mostrarDetalle(resultado.valor(), resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrarDetalle(DetallePruebaHistorial d, String aviso) {
        GridPane datos = new GridPane();
        datos.setHgap(10);
        datos.setVgap(6);
        fila(datos, 0, "Prueba", FormatosHistorial.textoOGuion(d.prueba().tipoPrueba()));
        fila(datos, 1, "Realizada el", FormatosHistorial.aPantalla(d.prueba().fechaHoraRealizacion()));
        fila(datos, 2, "Médico", d.prueba().idMedico());
        fila(datos, 3, "Observaciones", FormatosHistorial.textoOGuion(d.observaciones()));

        VBox contenido = new VBox(12, datos);
        contenido.setPadding(new Insets(10));
        Label tituloInforme = new Label("Informe");
        tituloInforme.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        contenido.getChildren().add(tituloInforme);
        if (d.informeDisponible()) {
            contenido.getChildren().addAll(new Label("Finalizado el " + FormatosHistorial.aPantalla(d.fechaInforme())),
                    new Label("Hallazgos"), texto(d.hallazgos(), 5), new Label("Conclusión"), texto(d.conclusion(), 3));
        } else {
            Label pendiente = new Label(aviso.isEmpty() ? MensajesHistorial.INFORME_NO_DISPONIBLE : aviso);
            pendiente.setWrapText(true);
            contenido.getChildren().add(pendiente);
        }

        Dialog<Void> dialogo = new Dialog<>();
        dialogo.initOwner(mensaje.getScene().getWindow());
        dialogo.setTitle("Prueba del " + FormatosHistorial.aPantalla(d.prueba().fechaHoraRealizacion()));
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

    private static TextArea texto(String valor, int filas) {
        TextArea area = new TextArea(valor);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(filas);
        return area;
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        botonConsultar.setDisable(ocupado);
        if (ocupado) {
            botonDetalle.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            botonDetalle.setDisable(tablaHistorial.getSelectionModel().getSelectedItem() == null);
        }
    }

    private void mostrarError(ResultadoHistorial<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        TextField afectado = switch (campo) {
            case ProtocoloHistorial.CAMPO_DNI -> campoDni;
            case ProtocoloHistorial.CAMPO_DESDE -> filtroDesde;
            case ProtocoloHistorial.CAMPO_HASTA -> filtroHasta;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        campoDni.getStyleClass().remove("campo-error");
        filtroDesde.getStyleClass().remove("campo-error");
        filtroHasta.getStyleClass().remove("campo-error");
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
