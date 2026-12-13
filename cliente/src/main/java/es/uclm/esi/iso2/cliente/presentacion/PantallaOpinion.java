package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosOpinion;
import es.uclm.esi.iso2.cliente.logica.GestorOpinionCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoOpinion;
import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Function;

/**
 * Controlador de la pantalla de CU04 (frontera PantallaOpinion). Solo muestra lo que devuelve
 * {@link GestorOpinionCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaOpinion {

    private final GestorOpinionCliente gestor;
    private final String dniInicial;

    @FXML private TextField campoDni;
    @FXML private Button botonCargar;
    @FXML private TableView<PruebaValorable> tablaPruebas;
    @FXML private ComboBox<CategoriaIncidencia> comboCategoria;
    @FXML private CheckBox casillaPrueba;
    @FXML private TextArea areaDescripcion;
    @FXML private Button botonIncidencia;
    @FXML private Label etiquetaPrueba;
    @FXML private ComboBox<Integer> comboTrato;
    @FXML private ComboBox<Integer> comboEspera;
    @FXML private ComboBox<Integer> comboInstalaciones;
    @FXML private TextArea areaComentario;
    @FXML private Button botonEncuesta;
    @FXML private Label mensaje;

    private boolean ocupado;

    /**
     * @param dniInicial DNI/NIE con el que se arranca (provisional hasta CU23, DEC-099); si está
     *                   vacío el paciente lo escribe
     */
    public PantallaOpinion(GestorOpinionCliente gestor, String dniInicial) {
        this.gestor = gestor;
        this.dniInicial = dniInicial == null ? "" : dniInicial;
    }

    @FXML
    private void initialize() {
        columna("Fecha y hora", 140, p -> FormatosOpinion.aPantalla(p.fechaHoraRealizacion()));
        columna("Prueba", 260, PruebaValorable::tipoPrueba);
        columna("Encuesta", 110, FormatosOpinion::estadoEncuesta);
        tablaPruebas.setPlaceholder(new Label("Escribe tu DNI/NIE y pulsa «Ver mis pruebas»."));
        tablaPruebas.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> {
            casillaPrueba.setSelected(ahora != null && casillaPrueba.isSelected());
            actualizarEncuesta();
        });

        comboCategoria.setItems(FXCollections.observableArrayList(CategoriaIncidencia.values()));
        comboCategoria.setConverter(new StringConverter<>() {
            @Override
            public String toString(CategoriaIncidencia c) {
                return FormatosOpinion.categoria(c);
            }

            @Override
            public CategoriaIncidencia fromString(String texto) {
                return null;
            }
        });
        for (ComboBox<Integer> combo : List.of(comboTrato, comboEspera, comboInstalaciones)) {
            combo.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        }
        campoDni.setText(dniInicial);
        actualizarEncuesta();
        if (!dniInicial.isBlank()) {
            cargarPruebas();
        }
    }

    private void columna(String titulo, double ancho, Function<PruebaValorable, String> valor) {
        TableColumn<PruebaValorable, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaPruebas.getColumns().add(c);
    }

    // ---- Flujo 6.1: mis pruebas ----

    @FXML
    private void cargarPruebas() {
        String dni = campoDni.getText();
        TareaOpinion.ejecutar(() -> gestor.pruebasValorables(dni), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                List<PruebaValorable> pruebas = resultado.valor();
                tablaPruebas.setItems(FXCollections.observableArrayList(pruebas));
                tablaPruebas.setPlaceholder(new Label("No tienes pruebas realizadas."));
                informar(pruebas.isEmpty() ? resultado.mensaje()
                        : pruebas.size() + (pruebas.size() == 1 ? " prueba realizada." : " pruebas realizadas."));
            } else {
                tablaPruebas.getItems().clear();
                mostrarError(resultado);
            }
            actualizarEncuesta();
        });
    }

    // ---- Flujo 6.2: incidencia ----

    @FXML
    private void enviarIncidencia() {
        String dni = campoDni.getText();
        CategoriaIncidencia categoria = comboCategoria.getValue();
        PruebaValorable prueba = casillaPrueba.isSelected() ? tablaPruebas.getSelectionModel().getSelectedItem() : null;
        if (casillaPrueba.isSelected() && prueba == null) {
            limpiarMarcas();
            mostrarTexto("Selecciona en la tabla la prueba a la que se refiere, o desmarca la casilla.");
            return;
        }
        String descripcion = areaDescripcion.getText();
        TareaOpinion.ejecutar(() -> gestor.registrarIncidencia(dni, categoria, prueba, descripcion), this::ocupado,
                resultado -> {
                    limpiarMarcas();
                    if (resultado.exito()) {
                        comboCategoria.setValue(null);
                        casillaPrueba.setSelected(false);
                        areaDescripcion.clear();
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    // ---- Flujo 6.3: encuesta ----

    @FXML
    private void enviarEncuesta() {
        String dni = campoDni.getText();
        PruebaValorable prueba = tablaPruebas.getSelectionModel().getSelectedItem();
        Integer trato = comboTrato.getValue();
        Integer espera = comboEspera.getValue();
        Integer instalaciones = comboInstalaciones.getValue();
        String comentario = areaComentario.getText();
        TareaOpinion.ejecutar(() -> gestor.registrarEncuesta(dni, prueba, trato, espera, instalaciones, comentario),
                this::ocupado, resultado -> {
                    limpiarMarcas();
                    if (resultado.exito()) {
                        comboTrato.setValue(null);
                        comboEspera.setValue(null);
                        comboInstalaciones.setValue(null);
                        areaComentario.clear();
                        recargarSinMensaje(dni);
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    /** Actualiza la columna «Encuesta» tras enviar una, sin cambiar el mensaje que ve el paciente. */
    private void recargarSinMensaje(String dni) {
        TareaOpinion.ejecutar(() -> gestor.pruebasValorables(dni), enCurso -> { }, resultado -> {
            if (resultado.exito()) {
                tablaPruebas.setItems(FXCollections.observableArrayList(resultado.valor()));
                actualizarEncuesta();
            }
        });
    }

    /** Activa la encuesta solo si hay una prueba seleccionada que todavía no se ha valorado. */
    private void actualizarEncuesta() {
        PruebaValorable prueba = tablaPruebas.getSelectionModel().getSelectedItem();
        boolean puede = prueba != null && !prueba.valorada();
        botonEncuesta.setDisable(!puede || ocupado);
        comboTrato.setDisable(!puede);
        comboEspera.setDisable(!puede);
        comboInstalaciones.setDisable(!puede);
        areaComentario.setDisable(!puede);
        if (prueba == null) {
            etiquetaPrueba.setText("Selecciona en la tabla una prueba pendiente de valorar.");
        } else if (prueba.valorada()) {
            etiquetaPrueba.setText("Ya has enviado la encuesta de esta prueba. Solo se puede valorar una vez.");
        } else {
            etiquetaPrueba.setText("Prueba: " + FormatosOpinion.prueba(prueba));
        }
    }

    // ---- Mensajes ----

    private void ocupado(boolean enCurso) {
        ocupado = enCurso;
        botonCargar.setDisable(enCurso);
        botonIncidencia.setDisable(enCurso);
        if (enCurso) {
            botonEncuesta.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            actualizarEncuesta();
        }
    }

    private void mostrarError(ResultadoOpinion<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void mostrarTexto(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-error");
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloOpinion.CAMPO_DNI -> campoDni;
            case ProtocoloOpinion.CAMPO_CATEGORIA -> comboCategoria;
            case ProtocoloOpinion.CAMPO_ID_PRUEBA -> tablaPruebas;
            case ProtocoloOpinion.CAMPO_DESCRIPCION -> areaDescripcion;
            case ProtocoloOpinion.CAMPO_TRATO -> comboTrato;
            case ProtocoloOpinion.CAMPO_ESPERA -> comboEspera;
            case ProtocoloOpinion.CAMPO_INSTALACIONES -> comboInstalaciones;
            case ProtocoloOpinion.CAMPO_COMENTARIO -> areaComentario;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        for (Control c : List.of(campoDni, comboCategoria, tablaPruebas, areaDescripcion, comboTrato, comboEspera,
                comboInstalaciones, areaComentario)) {
            c.getStyleClass().remove("campo-error");
        }
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void confirmar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }
}
