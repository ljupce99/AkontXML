package ljupce.company.mk.demo_app;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.Node;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ljupce.company.mk.demo_app.model.CalculationDetail;
import ljupce.company.mk.demo_app.model.CalculationHeader;
import ljupce.company.mk.demo_app.model.ImportResult;
import ljupce.company.mk.demo_app.model.ValidationMessage;
import ljupce.company.mk.demo_app.service.CodeTables;
import ljupce.company.mk.demo_app.service.DataValidator;
import ljupce.company.mk.demo_app.service.ExcelReader;
import ljupce.company.mk.demo_app.service.ExcelTemplate;
import ljupce.company.mk.demo_app.service.XmlGenerator;

import java.io.File;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public class MainController {

    /** Ставка во листата со пораки. */
    public static final class Msg {
        private final String kind;
        private final int excelRow;
        private final String text;

        public Msg(String kind, int excelRow, String text) {
            this.kind = kind;
            this.excelRow = excelRow;
            this.text = text;
        }

        public String kind() { return kind; }
        public int excelRow() { return excelRow; }
        public String text() { return text; }

        @Override public String toString() { return text; }
    }

    @FXML private BorderPane root;
    @FXML private Label fileLabel, sheetLabel;
    @FXML private ComboBox<String> sheetCombo;
    @FXML private TextField edbField, nameField, pcaField, periodFromField, periodToField,
            mailField, contactField, telefonField, commentField;
    @FXML private Label rowsLabel, messagesLabel, statusLabel;
    @FXML private TableView<CalculationDetail> table;
    @FXML private ListView<Msg> messages;
    @FXML private Button validateButton, generateButton;

    private Stage stage;
    private File currentFile;
    private File lastDir;
    /** true додека програмски се полни листата sheet-ови (да не се вчитува двапати) */
    private boolean fillingSheets;
    private final ObservableList<CalculationDetail> rows = FXCollections.observableArrayList();
    private final ObservableList<Msg> msgs = FXCollections.observableArrayList();
    /** excelRow -> "error" / "warning" за боење на редовите */
    private final Map<Integer, String> rowState = new HashMap<>();

    private final ExcelReader reader = new ExcelReader();
    private final DataValidator validator = new DataValidator();
    private final XmlGenerator xmlGenerator = new XmlGenerator();

    public void setStage(Stage stage) { this.stage = stage; }

    @FXML
    private void initialize() {
        CodeTables codes = CodeTables.get();
        table.setItems(rows);
        table.setPlaceholder(new Label("Отвори Excel фајл за да се прикажат редовите."));
        table.getColumns().addAll(Arrays.asList(
                col("Ред", 50, d -> String.valueOf(d.getExcelRow())),
                col("row_id", 60, CalculationDetail::getRowId),
                col("ЕМБГ", 120, CalculationDetail::getEmbg),
                col("Име", 110, CalculationDetail::getName),
                col("Презиме", 120, CalculationDetail::getSurname),
                col("Општина", 120, d -> withDesc(d.getMunicipalityCode(), codes.municipalities())),
                col("Вид прих.", 70, CalculationDetail::getTypeIncomeCode),
                col("Подвид", 70, CalculationDetail::getSubtypeIncomeCode),
                col("Бруто", 100, CalculationDetail::getGrossIncome),
                col("Плаќање", 80, CalculationDetail::getPtpCode),
                col("Сметка", 130, CalculationDetail::getBankAccount),
                col("Дат. исплата", 95, CalculationDetail::getPaymentDate),
                col("Дат. решение", 95, CalculationDetail::getDatumResenieDo)));

        table.setRowFactory(tv -> new TableRow<CalculationDetail>() {
            @Override
            protected void updateItem(CalculationDetail item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-error", "row-warning");
                if (!empty && item != null) {
                    String s = rowState.get(item.getExcelRow());
                    if (s != null) getStyleClass().add("row-" + s);
                }
            }
        });

        messages.setItems(msgs);
        messages.setPlaceholder(new Label("Нема пораки."));
        messages.setCellFactory(lv -> new ListCell<Msg>() {
            @Override
            protected void updateItem(Msg item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("msg-error", "msg-warning", "msg-ok", "msg-info");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.text());
                    getStyleClass().add("msg-" + item.kind());
                }
            }
        });
        // клик на порака -> избери го редот во табелата
        messages.getSelectionModel().selectedItemProperty().addListener((obs, o, m) -> {
            if (m == null || m.excelRow() <= 0) return;
            rows.stream().filter(d -> d.getExcelRow() == m.excelRow()).findFirst().ifPresent(d -> {
                table.getSelectionModel().select(d);
                table.scrollTo(d);
            });
        });

        // промена на sheet -> повторно вчитување од истиот фајл
        sheetCombo.getSelectionModel().selectedIndexProperty().addListener((obs, o, n) -> {
            if (!fillingSheets && currentFile != null && n.intValue() >= 0) {
                loadSheet(currentFile, n.intValue());
            }
        });

        // довлекување (drag & drop) на Excel фајл
        root.setOnDragOver(this::onDragOver);
        root.setOnDragExited(e -> root.getStyleClass().remove("drag-over"));
        root.setOnDragDropped(e -> {
            root.getStyleClass().remove("drag-over");
            List<File> files = e.getDragboard().getFiles();
            if (files != null && !files.isEmpty()) {
                loadExcel(files.get(0));
                e.setDropCompleted(true);
            }
            e.consume();
        });
    }

    private void onDragOver(DragEvent e) {
        Dragboard db = e.getDragboard();
        if (db.hasFiles() && db.getFiles().stream().anyMatch(f -> isExcel(f.getName()))) {
            e.acceptTransferModes(TransferMode.COPY);
            if (!root.getStyleClass().contains("drag-over")) root.getStyleClass().add("drag-over");
        }
        e.consume();
    }

    private static boolean isExcel(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".xlsx") || n.endsWith(".xls") || n.endsWith(".xlsm");
    }

    // =================== акции ===================

    @FXML
    private void onOpenExcel() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Избери Excel фајл");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Excel фајлови", "*.xlsx", "*.xls", "*.xlsm"),
                new FileChooser.ExtensionFilter("Сите фајлови", "*.*"));
        if (lastDir != null) fc.setInitialDirectory(lastDir);
        File f = fc.showOpenDialog(stage);
        if (f != null) loadExcel(f);
    }

    @FXML
    private void onCreateTemplate() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Зачувај празен Excel шаблон");
        fc.setInitialFileName("ppf_acc_calc_template.xlsx");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        if (lastDir != null) fc.setInitialDirectory(lastDir);
        File f = fc.showSaveDialog(stage);
        if (f == null) return;
        try {
            new ExcelTemplate().create(f.toPath());
            lastDir = f.getParentFile();
            info("Шаблонот е зачуван:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            error("Шаблонот не може да се зачува.", ex.getMessage());
        }
    }

    @FXML
    private void onValidate() {
        runValidation();
    }

    @FXML
    private void onGenerateXml() {
        CalculationHeader header = headerFromFields();
        List<ValidationMessage> result = runValidation();
        long errors = result.stream().filter(ValidationMessage::isError).count();
        if (errors > 0) {
            error("XML не е генериран.", "Има " + errors + " грешки. Поправи ги во Excel (или во полињата горе) и пробај пак.");
            return;
        }

        String xml = xmlGenerator.generate(header, rows);
        List<String> xsdErrors = xmlGenerator.validateAgainstXsd(xml);
        if (!xsdErrors.isEmpty()) {
            xsdErrors.forEach(e -> msgs.add(new Msg("error", 0, "ГРЕШКА " + e)));
            error("XML не ја поминува XSD проверката на УЈП.", String.join("\n", xsdErrors));
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Зачувај XML");
        fc.setInitialFileName(defaultXmlName(header));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML (*.xml)", "*.xml"));
        if (lastDir != null) fc.setInitialDirectory(lastDir);
        File f = fc.showSaveDialog(stage);
        if (f == null) return;
        try {
            xmlGenerator.write(xml, f.toPath());
            lastDir = f.getParentFile();
            statusLabel.setText("✔ XML зачуван: " + f.getName());
            msgs.add(0, new Msg("ok", 0, "✔ XML е генериран и валиден според ppf_acc_calc.xsd: " + f.getAbsolutePath()));
            info("XML фајлот е генериран (" + rows.size() + " редови, вкупно бруто " + totalGross() + ").\n\n"
                    + f.getAbsolutePath());
        } catch (Exception ex) {
            error("XML не може да се зачува.", ex.getMessage());
        }
    }

    // =================== логика ===================

    /** Нов фајл: ги чита имињата на sheet-овите, го избира најсоодветниот и го вчитува. */
    private void loadExcel(File f) {
        List<String> names;
        int suggested;
        try {
            names = reader.sheetNames(f);
            suggested = reader.suggestSheet(f);
        } catch (Exception ex) {
            error("Excel фајлот не може да се прочита.", ex.getClass().getSimpleName() + ": " + ex.getMessage());
            return;
        }
        currentFile = f;
        lastDir = f.getParentFile();
        fileLabel.setText(f.getAbsolutePath());

        fillingSheets = true;
        sheetCombo.getItems().setAll(names);
        sheetCombo.getSelectionModel().select(suggested);
        fillingSheets = false;
        boolean many = names.size() > 1;
        for (Node n : Arrays.<Node>asList(sheetLabel, sheetCombo)) {
            n.setVisible(many);
            n.setManaged(many);
        }

        loadSheet(f, suggested);
    }

    private void loadSheet(File f, int sheetIndex) {
        try {
            ImportResult res = reader.read(f, sheetIndex);

            CalculationHeader h = res.getHeader();
            edbField.setText(h.getEdb());
            nameField.setText(h.getName());
            pcaField.setText(h.getPcaBankAccount());
            periodFromField.setText(h.getPeriodFrom());
            periodToField.setText(h.getPeriodTo());
            mailField.setText(h.getMail());
            contactField.setText(h.getContact());
            telefonField.setText(h.getTelefon());
            commentField.setText(h.getComment());

            rows.setAll(res.getDetails());
            rowsLabel.setText("Редови (calculation_detail): " + rows.size() + "   |   вкупно бруто: " + totalGross());
            validateButton.setDisable(false);
            generateButton.setDisable(rows.isEmpty());

            runValidation();
            for (int i = res.getNotes().size() - 1; i >= 0; i--) {
                msgs.add(0, new Msg("info", 0, "ℹ " + res.getNotes().get(i)));
            }
        } catch (Exception ex) {
            rows.clear();
            msgs.setAll(new Msg("error", 0, "ГРЕШКА: " + ex.getMessage()));
            rowsLabel.setText("Редови (calculation_detail): 0");
            generateButton.setDisable(true);
            validateButton.setDisable(true);
            statusLabel.setText("");
            error("Sheet-от не може да се прочита.", ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private List<ValidationMessage> runValidation() {
        List<ValidationMessage> result = validator.validate(headerFromFields(), rows);
        msgs.clear();
        rowState.clear();
        long errors = 0, warnings = 0;
        for (ValidationMessage m : result) {
            msgs.add(new Msg(m.isError() ? "error" : "warning", m.excelRow(), m.toString()));
            if (m.isError()) {
                errors++;
                rowState.put(m.excelRow(), "error");
            } else {
                warnings++;
                rowState.putIfAbsent(m.excelRow(), "warning");
            }
        }
        if (errors == 0 && warnings == 0) {
            msgs.add(new Msg("ok", 0, "✔ Сите податоци се во ред. Може да генерираш XML."));
        }
        messagesLabel.setText("Проверка: " + errors + " грешки, " + warnings + " предупредувања");
        statusLabel.setText(errors > 0 ? "✖ Има грешки – XML не може да се генерира"
                : "✔ Подготвено за генерирање");
        statusLabel.setStyle(errors > 0 ? "-fx-text-fill:#b42318" : "-fx-text-fill:#1a7f37");
        table.refresh();
        return result;
    }

    private CalculationHeader headerFromFields() {
        CalculationHeader h = new CalculationHeader();
        h.setEdb(edbField.getText());
        h.setName(nameField.getText());
        h.setPcaBankAccount(pcaField.getText());
        h.setPeriodFrom(periodFromField.getText());
        h.setPeriodTo(periodToField.getText());
        h.setMail(mailField.getText());
        h.setContact(contactField.getText());
        h.setTelefon(telefonField.getText());
        h.setComment(commentField.getText());
        return h;
    }

    private String totalGross() {
        BigInteger sum = BigInteger.ZERO;
        for (CalculationDetail d : rows) {
            if (d.getGrossIncome().matches("\\d+")) sum = sum.add(new BigInteger(d.getGrossIncome()));
        }
        return String.format(Locale.GERMANY, "%,d", sum);
    }

    private String defaultXmlName(CalculationHeader h) {
        String base = currentFile != null ? currentFile.getName().replaceAll("\\.[^.]+$", "") : "ppf_acc_calc";
        if (sheetCombo.getItems().size() > 1 && sheetCombo.getValue() != null) {
            base += "_" + sheetCombo.getValue().replaceAll("[^\\p{L}\\p{N} _-]", "").trim().replace(' ', '_');
        }
        String period = h.getPeriodFrom().replace(".", "");
        return base + (period.isEmpty() ? "" : "_" + period) + ".xml";
    }

    // =================== помошни ===================

    private static TableColumn<CalculationDetail, String> col(String title, double width,
                                                              Function<CalculationDetail, String> getter) {
        TableColumn<CalculationDetail, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(cd -> new ReadOnlyStringWrapper(getter.apply(cd.getValue())));
        return c;
    }

    private static String withDesc(String code, Map<String, String> table) {
        String desc = table.get(code);
        return desc == null ? code : code + " – " + desc;
    }

    private void info(String text) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, text);
        a.setHeaderText(null);
        a.initOwner(stage);
        a.showAndWait();
    }

    private void error(String header, String text) {
        Alert a = new Alert(Alert.AlertType.ERROR, text);
        a.setHeaderText(header);
        a.initOwner(stage);
        a.showAndWait();
    }
}
