package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosConfiguracion;
import es.uclm.esi.iso2.cliente.logica.GestorConfiguracionCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesConfiguracion;
import es.uclm.esi.iso2.cliente.logica.ResultadoConfiguracion;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/**
 * Controlador de la pantalla de CU17 (frontera PantallaConfiguracion). Solo muestra lo que devuelve
 * {@link GestorConfiguracionCliente}; no contiene lógica (DEC-059 y DEC-060).
 *
 * <p>Tiene dos pestañas: los tipos de prueba con su protocolo y el horario general del centro.</p>
 */
public class PantallaConfiguracion {

    private final GestorConfiguracionCliente gestor;

    @FXML private TableView<TipoPrueba> tablaTipos;
    @FXML private TextField campoNombre;
    @FXML private TextField campoDuracion;
    @FXML private TextArea areaPreparacion;
    @FXML private CheckBox casillaContraste;
    @FXML private CheckBox casillaConsentimiento;
    @FXML private Button botonNuevo;
    @FXML private Button botonGuardarTipo;
    @FXML private Button botonEstado;
    @FXML private Label etiquetaTipo;

    @FXML private TableView<Integer> tablaHorario;
    @FXML private Label etiquetaDia;
    @FXML private TextField campoTramos;
    @FXML private Button botonGuardarHorario;

    @FXML private Label mensaje;

    private List<TramoSemanal> horario = new ArrayList<>();
    private boolean ocupado;

    public PantallaConfiguracion(GestorConfiguracionCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columnaTipo("Nombre", 230, TipoPrueba::nombre);
        columnaTipo("Duración", 80, FormatosConfiguracion::duracion);
        columnaTipo("Contraste", 80, t -> FormatosConfiguracion.si(t.requiereContraste()));
        columnaTipo("Consentimiento", 110, t -> FormatosConfiguracion.si(t.requiereConsentimiento()));
        columnaTipo("Estado", 80, FormatosConfiguracion::estado);
        tablaTipos.setPlaceholder(new Label("No hay tipos de prueba."));
        tablaTipos.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> mostrarTipo(ahora));

        TableColumn<Integer, String> dia = new TableColumn<>("Día");
        dia.setPrefWidth(120);
        dia.setCellValueFactory(f -> new ReadOnlyStringWrapper(FormatosConfiguracion.nombreDia(f.getValue())));
        TableColumn<Integer, String> tramos = new TableColumn<>("Horario");
        tramos.setPrefWidth(300);
        tramos.setCellValueFactory(f -> new ReadOnlyStringWrapper(FormatosConfiguracion.horarioDelDia(horario, f.getValue())));
        tablaHorario.getColumns().add(dia);
        tablaHorario.getColumns().add(tramos);
        tablaHorario.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6, 7));
        tablaHorario.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> mostrarDia(ahora));

        mostrarTipo(null);
        mostrarDia(null);
        cargarTipos();
        cargarHorario();
    }

    private void columnaTipo(String titulo, double ancho, Function<TipoPrueba, String> valor) {
        TableColumn<TipoPrueba, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaTipos.getColumns().add(c);
    }

    // ---- Tipos de prueba ----

    @FXML
    private void cargarTipos() {
        recargarTipos(null);
    }

    /** Recarga la tabla; si hay un tipo de {@code seleccionar} lo deja seleccionado. */
    private void recargarTipos(Integer seleccionar) {
        recargarTipos(seleccionar, seleccionar == null);
    }

    /**
     * Recarga la tabla. Si {@code seleccionar} es {@code null} el formulario queda vacío;
     * {@code informar} dice si se escribe el recuento en la barra de estado (no se hace
     * después de una operación para no tapar su confirmación).
     */
    private void recargarTipos(Integer seleccionar, boolean informar) {
        TareaConfiguracion.ejecutar(gestor::tiposPrueba, this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                List<TipoPrueba> tipos = resultado.valor();
                tablaTipos.setItems(FXCollections.observableArrayList(tipos));
                tipos.stream().filter(t -> seleccionar != null && t.id() == seleccionar).findFirst()
                        .ifPresentOrElse(t -> tablaTipos.getSelectionModel().select(t), () -> mostrarTipo(null));
                if (informar) {
                    informar(resultado.mensaje().isEmpty() ? tipos.size() + " tipos de prueba." : resultado.mensaje());
                }
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void nuevoTipo() {
        tablaTipos.getSelectionModel().clearSelection();
        mostrarTipo(null);
        campoNombre.requestFocus();
    }

    @FXML
    private void guardarTipo() {
        TipoPrueba seleccionado = tablaTipos.getSelectionModel().getSelectedItem();
        String nombre = campoNombre.getText();
        String duracion = campoDuracion.getText();
        String preparacion = areaPreparacion.getText();
        boolean contraste = casillaContraste.isSelected();
        boolean consentimiento = casillaConsentimiento.isSelected();
        TareaConfiguracion.ejecutar(() -> seleccionado == null
                ? gestor.crearTipo(nombre, duracion, preparacion, contraste, consentimiento)
                : gestor.modificarTipo(seleccionado, nombre, duracion, preparacion, contraste, consentimiento),
                this::ocupado, resultado -> {
                    limpiarMarcas();
                    if (resultado.exito()) {
                        // Tras crear, el formulario queda vacío; tras modificar, sigue el tipo.
                        recargarTipos(seleccionado == null ? null : resultado.valor().id(), false);
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void cambiarEstado() {
        TipoPrueba seleccionado = tablaTipos.getSelectionModel().getSelectedItem();
        boolean activar = seleccionado != null && !seleccionado.activo();
        TareaConfiguracion.ejecutar(() -> gestor.cambiarEstado(seleccionado, activar), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                recargarTipos(resultado.valor().id());
                confirmar(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrarTipo(TipoPrueba tipo) {
        if (tipo == null) {
            campoNombre.clear();
            campoDuracion.clear();
            areaPreparacion.clear();
            casillaContraste.setSelected(false);
            casillaConsentimiento.setSelected(false);
            etiquetaTipo.setText("Nuevo tipo de prueba");
            botonGuardarTipo.setText("Crear tipo");
            botonEstado.setText("Desactivar");
            botonEstado.setDisable(true);
        } else {
            campoNombre.setText(tipo.nombre());
            campoDuracion.setText(String.valueOf(tipo.duracionMinutos()));
            areaPreparacion.setText(tipo.preparacion());
            casillaContraste.setSelected(tipo.requiereContraste());
            casillaConsentimiento.setSelected(tipo.requiereConsentimiento());
            etiquetaTipo.setText("Modificar el tipo seleccionado (" + FormatosConfiguracion.estado(tipo) + ")");
            botonGuardarTipo.setText("Guardar cambios");
            botonEstado.setText(FormatosConfiguracion.accionEstado(tipo));
            botonEstado.setDisable(ocupado);
        }
    }

    // ---- Horario ----

    @FXML
    private void cargarHorario() {
        TareaConfiguracion.ejecutar(gestor::horario, this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                actualizarHorario(resultado.valor());
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void guardarHorarioDia() {
        Integer dia = tablaHorario.getSelectionModel().getSelectedItem();
        String tramos = campoTramos.getText();
        TareaConfiguracion.ejecutar(() -> gestor.guardarHorarioDia(dia, tramos), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                actualizarHorario(resultado.valor());
                confirmar(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void actualizarHorario(List<TramoSemanal> nuevo) {
        horario = new ArrayList<>(nuevo);
        Integer seleccionado = tablaHorario.getSelectionModel().getSelectedItem();
        tablaHorario.refresh();
        mostrarDia(seleccionado);
    }

    private void mostrarDia(Integer dia) {
        boolean hayDia = dia != null;
        campoTramos.setDisable(!hayDia);
        botonGuardarHorario.setDisable(!hayDia || ocupado);
        if (!hayDia) {
            etiquetaDia.setText("Selecciona un día de la tabla para cambiar su horario.");
            campoTramos.clear();
        } else {
            etiquetaDia.setText("Horario del " + FormatosConfiguracion.nombreDia(dia).toLowerCase());
            campoTramos.setText(FormatosConfiguracion.tramosATexto(FormatosConfiguracion.tramosDelDia(horario, dia)));
        }
    }

    // ---- Mensajes ----

    private void ocupado(boolean enCurso) {
        ocupado = enCurso;
        botonNuevo.setDisable(enCurso);
        botonGuardarTipo.setDisable(enCurso);
        botonEstado.setDisable(enCurso || tablaTipos.getSelectionModel().getSelectedItem() == null);
        botonGuardarHorario.setDisable(enCurso || tablaHorario.getSelectionModel().getSelectedItem() == null);
        if (enCurso) {
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoConfiguracion<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloConfiguracion.CAMPO_ID_TIPO -> tablaTipos;
            case ProtocoloConfiguracion.CAMPO_NOMBRE -> campoNombre;
            case ProtocoloConfiguracion.CAMPO_DURACION -> campoDuracion;
            case ProtocoloConfiguracion.CAMPO_PREPARACION -> areaPreparacion;
            case ProtocoloConfiguracion.CAMPO_DIA -> tablaHorario;
            case ProtocoloConfiguracion.CAMPO_TRAMOS -> campoTramos;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        for (Control c : List.of(tablaTipos, campoNombre, campoDuracion, areaPreparacion, tablaHorario, campoTramos)) {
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
