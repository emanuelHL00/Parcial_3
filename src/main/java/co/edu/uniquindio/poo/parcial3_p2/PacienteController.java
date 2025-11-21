package co.edu.uniquindio.poo.parcial3_p2;

import co.edu.uniquindio.poo.parcial3_p2.model.*;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class PacienteController {

    @FXML
    private Label lblBienvenida;

    @FXML
    private TableView<Cita> tablePacientes;

    @FXML
    private TableColumn<Cita, String> FechaId;

    @FXML
    private TableColumn<Cita, Integer> HoraId;

    @FXML
    private TableColumn<Cita, Double> PrecioId;

    @FXML
    private TableColumn<Cita, String> EspecializacionId;

    private Clinica clinica = Clinica.getInstance();
    private ObservableList<Cita> listaCitas;

    @FXML
    public void initialize() {
        configurarTabla();
        cargarCitas();
    }

    private void configurarTabla() {
        FechaId.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getFecha() != null
                                ? cellData.getValue().getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                : "N/A"
                )
        );

        HoraId.setCellValueFactory(cellData ->
                new SimpleIntegerProperty(cellData.getValue().getHora()).asObject()
        );

        PrecioId.setCellValueFactory(cellData ->
                new SimpleDoubleProperty(cellData.getValue().calcularValor()).asObject()
        );

        EspecializacionId.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getMedico() != null
                                ? cellData.getValue().getMedico().getEspecializacion().toString()
                                : "N/A"
                )
        );
    }

    private void cargarCitas() {
        listaCitas = FXCollections.observableArrayList(clinica.getListCitas());
        tablePacientes.setItems(listaCitas);
    }

    @FXML
    void ActualizarCitas(ActionEvent event) {
        cargarCitas();
        System.out.println("Tabla de citas actualizada");
    }

    @FXML
    void AgregarCita(ActionEvent event) {

        Dialog<Cita> dialog = new Dialog<>();
        dialog.setTitle("Nueva Cita");
        dialog.setHeaderText("Agendar una nueva cita médica");

        ButtonType agregarButtonType = new ButtonType("Agregar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(agregarButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        DatePicker fechaPicker = new DatePicker(LocalDate.now());
        TextField horaField = new TextField();
        horaField.setPromptText("Hora (0-23)");

        ComboBox<Especializacion> especializacionCombo = new ComboBox<>();
        especializacionCombo.getItems().addAll(Especializacion.values());
        especializacionCombo.setPromptText("Seleccione especialización");

        TextField pacienteIdField = new TextField();
        pacienteIdField.setPromptText("ID Paciente");

        TextField pacienteNombreField = new TextField();
        pacienteNombreField.setPromptText("Nombre Paciente");

        grid.add(new Label("Fecha:"), 0, 0);
        grid.add(fechaPicker, 1, 0);
        grid.add(new Label("Hora:"), 0, 1);
        grid.add(horaField, 1, 1);
        grid.add(new Label("Especialización:"), 0, 2);
        grid.add(especializacionCombo, 1, 2);
        grid.add(new Label("ID Paciente:"), 0, 3);
        grid.add(pacienteIdField, 1, 3);
        grid.add(new Label("Nombre Paciente:"), 0, 4);
        grid.add(pacienteNombreField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {

            if (dialogButton == agregarButtonType) {

                try {
                    int hora = Integer.parseInt(horaField.getText());
                    LocalDate fecha = fechaPicker.getValue();
                    Especializacion especializacion = especializacionCombo.getValue();

                    if (hora < 0 || hora > 23) {
                        mostrarAlerta("Error", "La hora debe estar entre 0 y 23");
                        return null;
                    }

                    if (especializacion == null) {
                        mostrarAlerta("Error", "Debe seleccionar una especialización");
                        return null;
                    }

                    // Buscar o crear paciente
                    Paciente paciente = buscarOCrearPaciente(
                            pacienteIdField.getText(),
                            pacienteNombreField.getText()
                    );

                    // Asignar médico
                    Medico medico = clinica.asignarMedicoPorEspecializacion(especializacion);

                    if (medico == null) {
                        mostrarAlerta("Error", "No hay médicos disponibles para " + especializacion);
                        return null;
                    }

                    // Crear cita real
                    Cita citaBase = new Cita(hora, fecha, medico, paciente);

                    // Decorada solo para cálculo
                    ICita citaDecorada = aplicarDecoradorEspecializacion(citaBase);

                    // Guardar solo la cita base
                    clinica.getListCitas().add(citaBase);

                    // Retorna la base (para tabla)
                    return citaBase;

                } catch (NumberFormatException e) {
                    mostrarAlerta("Error", "La hora debe ser un número válido");
                    return null;
                }
            }
            return null;
        });

        // Mostrar dialog y procesar resultado
        Optional<Cita> result = dialog.showAndWait();

        result.ifPresent(citaBase -> {
            ICita decorada = aplicarDecoradorEspecializacion(citaBase);
            mostrarAlerta("Éxito", "Cita agendada correctamente. Valor: $" + decorada.calcularValor());
            cargarCitas();
        });
    }

    private Paciente buscarOCrearPaciente(String id, String nombre) {
        for (Paciente p : clinica.getListPacientes()) {
            if (p.getId().equals(id)) {
                return p;
            }
        }

        // Crear nuevo si no existe
        Paciente nuevoPaciente = PacienteFactory.crearPaciente(id, nombre);
        clinica.getListPacientes().add(nuevoPaciente);
        return nuevoPaciente;
    }

    private ICita aplicarDecoradorEspecializacion(ICita cita, Especializacion especializacion) {
        switch (especializacion) {
            case CARDIOLOGIA:
                return new CitaCardiologiaDecorator(cita);
            case PEDIATRIA:
                return new CitaPediatriaDecorator(cita);
            case ODONTOLOGIA:
                return new CitaOdontologiaDecorator(cita);
            case GENERAL:
                return new CitaGeneralDecorator(cita);
            default:
                return cita;
        }
    }

    // Sobrecarga para citas ya creadas
    private ICita aplicarDecoradorEspecializacion(Cita cita) {
        return aplicarDecoradorEspecializacion(cita, cita.getMedico().getEspecializacion());
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    @FXML
    void CerrarSesion(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("Dashboard.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Dashboard - EPs Sanitas");
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error al cargar Dashboard.fxml: " + e.getMessage());
        }
    }
}
