package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosSeguimientos;
import es.uclm.esi.iso2.cliente.logica.GestorSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Controlador JavaFX de la pantalla principal de pruebas de seguimiento (CU07).
 */
public class PantallaSeguimientos {

    private static final String MEDICO_POR_DEFECTO = "MED-001";

    private final GestorSeguimientosCliente gestor;
    private final Map<Integer, String> nombresTipos = new HashMap<>();

    @FXML private TextField campoMedico;
    @FXML private TextField campoDni;
    @FXML private ComboBox<TipoPrueba> comboTipoPrueba;
    @FXML private ComboBox<EstadoSeguimiento> comboEstado;
    @FXML private Button botonBuscar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<PrescripcionSeguimiento> tablaSeguimientos;
    @FXML private Label etiquetaDetalle;
    @FXML private Label etiquetaCiclos;
    @FXML private Button botonNueva;
    @FXML private Button botonDetalle;
    @FXML private Button botonFinalizar;
    @FXML private Label mensaje;

    public PantallaSeguimientos(GestorSeguimientosCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        String medicoProp = System.getProperty("radiodiagnostico.medico", MEDICO_POR_DEFECTO);
        campoMedico.setText(medicoProp == null || medicoProp.isBlank() ? MEDICO_POR_DEFECTO : medicoProp.strip());

        configurarComboOpcional(comboTipoPrueba, "Todos los tipos", TipoPrueba::nombre);
        configurarComboOpcional(comboEstado, "Todos los estados", Enum::name);
        comboEstado.getItems().add(null);
        comboEstado.getItems().addAll(EstadoSeguimiento.values());
        comboEstado.getSelectionModel().selectFirst();

        configurarTabla();
        cargarCatalogoTipos();
        cargarSeguimientos();
    }

    @FXML
    public void cargarSeguimientos() {
        TipoPrueba tipo = comboTipoPrueba.getValue();
        FiltroSeguimientosDTO filtro = new FiltroSeguimientosDTO(
                campoDni.getText(),
                tipo == null ? null : tipo.id(),
                comboEstado.getValue());
        ResultadoSeguimiento<List<PrescripcionSeguimiento>> res = gestor.buscar(campoMedico.getText(), filtro);
        if (!res.exito()) {
            mostrarError(res.mensaje());
            return;
        }
        tablaSeguimientos.getItems().setAll(res.valor());
        etiquetaDetalle.setText("Seleccione un seguimiento para ver su detalle.");
        etiquetaCiclos.setText("");
        actualizarBotones(null);
        mostrarInfo(res.mensaje());
    }

    @FXML
    private void onLimpiar() {
        campoDni.clear();
        comboTipoPrueba.getSelectionModel().selectFirst();
        comboEstado.getSelectionModel().selectFirst();
        cargarSeguimientos();
    }

    @FXML
    public void onNuevaPrescripcion() {
        Window dueno = tablaSeguimientos.getScene() == null ? null : tablaSeguimientos.getScene().getWindow();
        FormularioPrescripcionSeguimiento form = new FormularioPrescripcionSeguimiento(gestor);
        Optional<PrescripcionSeguimiento> creada = form.mostrar(dueno, campoMedico.getText());
        creada.ifPresent(s -> {
            cargarSeguimientos();
            mostrarInfo("Prescripción #" + s.id() + " registrada correctamente.");
        });
    }

    @FXML
    public void onVerDetalle() {
        PrescripcionSeguimiento sel = tablaSeguimientos.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        ResultadoSeguimiento<DetalleSeguimientoDTO> res = gestor.obtenerDetalle(campoMedico.getText(), sel.id());
        if (!res.exito()) {
            mostrarError(res.mensaje());
            return;
        }
        mostrarDetalle(res.valor());
        abrirDialogoFicha(res.valor());
    }

    @FXML
    public void onFinalizarSeguimiento() {
        PrescripcionSeguimiento sel = tablaSeguimientos.getSelectionModel().getSelectedItem();
        if (sel == null || !sel.estaActivo()) {
            return;
        }
        Window dueno = tablaSeguimientos.getScene() == null ? null : tablaSeguimientos.getScene().getWindow();
        DialogoFinalizarSeguimiento dialogo = new DialogoFinalizarSeguimiento(gestor);
        Optional<PrescripcionSeguimiento> fin = dialogo.mostrar(dueno, sel);
        fin.ifPresent(s -> {
            cargarSeguimientos();
            mostrarInfo("Seguimiento #" + s.id() + " finalizado correctamente.");
        });
    }

    private void cargarCatalogoTipos() {
        comboTipoPrueba.getItems().clear();
        comboTipoPrueba.getItems().add(null);
        ResultadoSeguimiento<List<TipoPrueba>> res = gestor.cargarTiposPruebaActivos();
        if (res.exito()) {
            comboTipoPrueba.getItems().addAll(res.valor());
            nombresTipos.clear();
            for (TipoPrueba t : res.valor()) {
                nombresTipos.put(t.id(), t.nombre());
            }
        }
        comboTipoPrueba.getSelectionModel().selectFirst();
    }

    private void configurarTabla() {
        tablaSeguimientos.getColumns().setAll(
                columna("ID", s -> String.valueOf(s.id()), 65),
                columna("Paciente (DNI)", PrescripcionSeguimiento::dniPaciente, 115),
                columna("Tipo de prueba", s -> nombresTipos.getOrDefault(s.idTipoPrueba(), "Tipo #" + s.idTipoPrueba()), 165),
                columna("Prioridad", s -> s.prioridad().name(), 95),
                columna("Periodicidad", FormatosSeguimientos::periodicidad, 125),
                columna("Próx. revisión", s -> FormatosSeguimientos.fecha(s.fechaProximaRevision()), 110),
                columna("Rev. gen.", FormatosSeguimientos::revisiones, 85),
                columna("Estado", s -> s.estado().name(), 100));

        tablaSeguimientos.getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> {
            actualizarBotones(sel);
            if (sel != null) {
                cargarResumenDetalle(sel);
            }
        });
    }

    private void cargarResumenDetalle(PrescripcionSeguimiento sel) {
        ResultadoSeguimiento<DetalleSeguimientoDTO> res = gestor.obtenerDetalle(campoMedico.getText(), sel.id());
        if (!res.exito()) {
            mostrarError(res.mensaje());
            return;
        }
        mostrarDetalle(res.valor());
    }

    private void abrirDialogoFicha(DetalleSeguimientoDTO det) {
        PrescripcionSeguimiento s = det.prescripcion();
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setTitle("Ficha del seguimiento #" + s.id());
        Window dueno = tablaSeguimientos.getScene() == null ? null : tablaSeguimientos.getScene().getWindow();
        if (dueno != null) {
            dialogo.initOwner(dueno);
        }
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(6);
        int fila = 0;
        anadirFilaFicha(grid, fila++, "Identificador:", "#" + s.id());
        anadirFilaFicha(grid, fila++, "Estado:", s.estado().name());
        anadirFilaFicha(grid, fila++, "Paciente (DNI/NIE):", s.dniPaciente());
        anadirFilaFicha(grid, fila++, "Médico prescriptor:", s.idMedico());
        anadirFilaFicha(grid, fila++, "Tipo de prueba:",
                nombresTipos.getOrDefault(s.idTipoPrueba(), "Tipo #" + s.idTipoPrueba()));
        anadirFilaFicha(grid, fila++, "Prioridad:", s.prioridad().name());
        anadirFilaFicha(grid, fila++, "Indicación clínica:", s.indicacionClinica());
        anadirFilaFicha(grid, fila++, "Justificación:", s.justificacion());
        anadirFilaFicha(grid, fila++, "Periodicidad:", FormatosSeguimientos.periodicidad(s));
        anadirFilaFicha(grid, fila++, "Primera revisión:", FormatosSeguimientos.fecha(s.fechaPrimeraRevision()));
        anadirFilaFicha(grid, fila++, "Próxima revisión:", FormatosSeguimientos.fecha(s.fechaProximaRevision()));
        anadirFilaFicha(grid, fila++, "Fecha fin:", FormatosSeguimientos.fecha(s.fechaFin()));
        anadirFilaFicha(grid, fila++, "Revisiones generadas:", FormatosSeguimientos.revisiones(s));
        anadirFilaFicha(grid, fila++, "Fecha prescripción:", FormatosSeguimientos.fechaHora(s.fechaPrescripcion()));
        if (!s.estaActivo()) {
            anadirFilaFicha(grid, fila++, "Fecha finalización:", FormatosSeguimientos.fechaHora(s.fechaFinalizacion()));
            anadirFilaFicha(grid, fila++, "Motivo finalización:",
                    s.motivoFinalizacion() == null ? "-" : s.motivoFinalizacion());
        }

        Label tituloCiclos = new Label("Solicitudes generadas automáticamente (CU06):");
        tituloCiclos.setStyle("-fx-font-weight: bold;");

        TableView<CicloSeguimiento> tablaCiclos = new TableView<>();
        tablaCiclos.setPrefHeight(130);
        tablaCiclos.setPlaceholder(new Label("Todavía no se ha generado ninguna solicitud para este seguimiento."));
        TableColumn<CicloSeguimiento, String> cNum = new TableColumn<>("Ciclo");
        cNum.setCellValueFactory(d -> new ReadOnlyStringWrapper(String.valueOf(d.getValue().numeroCiclo())));
        cNum.setPrefWidth(60);
        TableColumn<CicloSeguimiento, String> cSol = new TableColumn<>("Solicitud (CU06)");
        cSol.setCellValueFactory(d -> new ReadOnlyStringWrapper("SOL-" + d.getValue().idSolicitud()));
        cSol.setPrefWidth(130);
        TableColumn<CicloSeguimiento, String> cPrev = new TableColumn<>("Fecha prevista");
        cPrev.setCellValueFactory(d -> new ReadOnlyStringWrapper(FormatosSeguimientos.fecha(d.getValue().fechaPrevista())));
        cPrev.setPrefWidth(120);
        TableColumn<CicloSeguimiento, String> cGen = new TableColumn<>("Generada el");
        cGen.setCellValueFactory(d -> new ReadOnlyStringWrapper(FormatosSeguimientos.fechaHora(d.getValue().fechaGeneracion())));
        cGen.setPrefWidth(150);
        tablaCiclos.getColumns().setAll(cNum, cSol, cPrev, cGen);
        tablaCiclos.getItems().setAll(det.ciclos());

        VBox contenido = new VBox(10, grid, new Separator(), tituloCiclos, tablaCiclos);
        contenido.setPadding(new Insets(12));
        contenido.setPrefWidth(520);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.showAndWait();
    }

    private static void anadirFilaFicha(GridPane grid, int fila, String etiqueta, String valor) {
        Label lbl = new Label(etiqueta);
        lbl.setStyle("-fx-font-weight: bold;");
        Label val = new Label(valor == null ? "-" : valor);
        val.setWrapText(true);
        val.setMaxWidth(340);
        grid.addRow(fila, lbl, val);
    }

    private void mostrarDetalle(DetalleSeguimientoDTO det) {
        PrescripcionSeguimiento s = det.prescripcion();
        String texto = "Detalle #" + s.id() + " · " + s.indicacionClinica()
                + " · Justificación: " + s.justificacion()
                + " · Vigencia hasta: " + FormatosSeguimientos.fecha(s.fechaFin());
        if (!s.estaActivo() && s.motivoFinalizacion() != null) {
            texto += " · Finalizado (" + FormatosSeguimientos.fechaHora(s.fechaFinalizacion())
                    + "): " + s.motivoFinalizacion();
        }
        etiquetaDetalle.setText(texto);
        if (det.ciclos().isEmpty()) {
            etiquetaCiclos.setText("Solicitudes generadas (CU06): ninguna todavía.");
        } else {
            String lista = det.ciclos().stream()
                    .map(this::formatearCiclo)
                    .collect(Collectors.joining(" | "));
            etiquetaCiclos.setText("Solicitudes generadas (CU06): " + lista);
        }
    }

    private String formatearCiclo(CicloSeguimiento c) {
        return "Ciclo " + c.numeroCiclo() + " -> SOL-" + c.idSolicitud()
                + " (" + FormatosSeguimientos.fecha(c.fechaPrevista()) + ")";
    }

    private void actualizarBotones(PrescripcionSeguimiento sel) {
        botonDetalle.setDisable(sel == null);
        botonFinalizar.setDisable(sel == null || !sel.estaActivo());
    }

    private void mostrarInfo(String texto) {
        mensaje.setText(texto == null ? "" : texto);
        mensaje.setStyle("");
    }

    private void mostrarError(String texto) {
        mensaje.setText(texto == null ? "" : texto);
        mensaje.setStyle("-fx-text-fill: #b00020;");
    }

    private static TableColumn<PrescripcionSeguimiento, String> columna(
            String titulo, Function<PrescripcionSeguimiento, String> extractor, double ancho) {
        TableColumn<PrescripcionSeguimiento, String> col = new TableColumn<>(titulo);
        col.setCellValueFactory(d -> new ReadOnlyStringWrapper(extractor.apply(d.getValue())));
        col.setPrefWidth(ancho);
        return col;
    }

    private static <T> void configurarComboOpcional(ComboBox<T> combo, String textoNulo, Function<T, String> formato) {
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T valor) {
                return valor == null ? textoNulo : formato.apply(valor);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        });
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : (item == null ? textoNulo : formato.apply(item)));
            }
        });
    }
}
