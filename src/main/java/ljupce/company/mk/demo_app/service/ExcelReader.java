package ljupce.company.mk.demo_app.service;

import ljupce.company.mk.demo_app.model.CalculationDetail;
import ljupce.company.mk.demo_app.model.CalculationHeader;
import ljupce.company.mk.demo_app.model.ImportResult;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Чита Excel (.xlsx или .xls) во формат:
 * <pre>
 * edb | name | pca_bank_account | periodfrom | periodto | mail | row_id | embg | name2 | surname |
 * municipality_code | code | code3 | grossIncome | ptpCode | bankAccount | paymentdate | datumResenieDo ...
 * </pre>
 * Колоните се бараат по име (не по позиција), па редоследот не е битен.
 * Податоците за заглавието (edb, name, ...) се земаат од првиот ред каде се пополнети.
 */
public class ExcelReader {

    public static final DateTimeFormatter OUT_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final List<DateTimeFormatter> IN_DATES = Arrays.asList(
            DateTimeFormatter.ofPattern("d.M.yyyy"),
            DateTimeFormatter.ofPattern("d.M.yyyy."),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("d.M.yy"));

    /** Колони кои содржат датуми. */
    private static final Set<String> DATE_COLUMNS = new HashSet<>(Arrays.asList("periodfrom", "periodto", "paymentdate", "datumresenieDo".toLowerCase()));

    // ---- мапирање: нормализирано име на колона -> поле ----
    private static final Map<String, BiConsumer<CalculationHeader, String>> HEADER_FIELDS = new LinkedHashMap<>();
    private static final Map<String, BiConsumer<CalculationDetail, String>> DETAIL_FIELDS = new LinkedHashMap<>();

    static {
        HEADER_FIELDS.put("edb", CalculationHeader::setEdb);
        HEADER_FIELDS.put("ppftaxpayer", CalculationHeader::setEdb);
        HEADER_FIELDS.put("name", CalculationHeader::setName);          // првата колона "name"
        HEADER_FIELDS.put("pcabankaccount", CalculationHeader::setPcaBankAccount);
        HEADER_FIELDS.put("periodfrom", CalculationHeader::setPeriodFrom);
        HEADER_FIELDS.put("periodto", CalculationHeader::setPeriodTo);
        HEADER_FIELDS.put("contact", CalculationHeader::setContact);
        HEADER_FIELDS.put("mail", CalculationHeader::setMail);
        HEADER_FIELDS.put("email", CalculationHeader::setMail);
        HEADER_FIELDS.put("telefon", CalculationHeader::setTelefon);
        HEADER_FIELDS.put("phone", CalculationHeader::setTelefon);
        HEADER_FIELDS.put("comment", CalculationHeader::setComment);

        DETAIL_FIELDS.put("rowid", CalculationDetail::setRowId);
        DETAIL_FIELDS.put("embg", CalculationDetail::setEmbg);
        DETAIL_FIELDS.put("name2", CalculationDetail::setName);         // втората колона "name"
        DETAIL_FIELDS.put("name#2", CalculationDetail::setName);
        DETAIL_FIELDS.put("ime", CalculationDetail::setName);
        DETAIL_FIELDS.put("surname", CalculationDetail::setSurname);
        DETAIL_FIELDS.put("prezime", CalculationDetail::setSurname);
        DETAIL_FIELDS.put("municipalitycode", CalculationDetail::setMunicipalityCode);
        DETAIL_FIELDS.put("parmunicipality", CalculationDetail::setMunicipalityCode);
        DETAIL_FIELDS.put("code", CalculationDetail::setTypeIncomeCode);    // вид на приход
        DETAIL_FIELDS.put("code1", CalculationDetail::setTypeIncomeCode);
        DETAIL_FIELDS.put("typeincome", CalculationDetail::setTypeIncomeCode);
        DETAIL_FIELDS.put("code3", CalculationDetail::setSubtypeIncomeCode); // подвид на приход
        DETAIL_FIELDS.put("code2", CalculationDetail::setSubtypeIncomeCode);
        DETAIL_FIELDS.put("code#2", CalculationDetail::setSubtypeIncomeCode);
        DETAIL_FIELDS.put("subtypeincome", CalculationDetail::setSubtypeIncomeCode);
        DETAIL_FIELDS.put("grossincome", CalculationDetail::setGrossIncome);
        // бруто износ – исто поле (grossIncome во XML)
        DETAIL_FIELDS.put("grosslncome", CalculationDetail::setGrossIncome);   // со мало L наместо I
        DETAIL_FIELDS.put("bruto", CalculationDetail::setGrossIncome);
        DETAIL_FIELDS.put("brutoiznos", CalculationDetail::setGrossIncome);
        DETAIL_FIELDS.put("бруто", CalculationDetail::setGrossIncome);
        DETAIL_FIELDS.put("брутоизнос", CalculationDetail::setGrossIncome);
        DETAIL_FIELDS.put("avans", CalculationDetail::setAvans);
        DETAIL_FIELDS.put("ddviznos", CalculationDetail::setDdvIznos);
        DETAIL_FIELDS.put("ptpcode", CalculationDetail::setPtpCode);
        DETAIL_FIELDS.put("typepayment", CalculationDetail::setPtpCode);
        DETAIL_FIELDS.put("bankaccount", CalculationDetail::setBankAccount);
        DETAIL_FIELDS.put("paymentdate", CalculationDetail::setPaymentDate);
        DETAIL_FIELDS.put("brojresenieDo".toLowerCase(), CalculationDetail::setBrojResenieDo);
        DETAIL_FIELDS.put("datumresenieDo".toLowerCase(), CalculationDetail::setDatumResenieDo);
        DETAIL_FIELDS.put("commentdoc", CalculationDetail::setCommentDoc);
        DETAIL_FIELDS.put("grossfree", CalculationDetail::setGrossFree);
    }

    /** Имиња на сите sheet-ови во фајлот (по редослед). */
    public List<String> sheetNames(File file) throws IOException {
        List<String> names = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(file, null, true)) {
            for (int i = 0; i < wb.getNumberOfSheets(); i++) names.add(wb.getSheetName(i));
        }
        return names;
    }

    /**
     * Индекс на првиот sheet кој личи на пресметка (има колона embg или edb).
     * Ако нема таков – 0.
     */
    public int suggestSheet(File file) throws IOException {
        try (Workbook wb = WorkbookFactory.create(file, null, true)) {
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet s = wb.getSheetAt(i);
                for (int r = s.getFirstRowNum(); r <= Math.min(s.getLastRowNum(), s.getFirstRowNum() + 10); r++) {
                    Row row = s.getRow(r);
                    if (row == null || isRowEmpty(row)) continue;
                    for (Cell c : row) {
                        String k = normalize(cellText(c, false, ""));
                        if (k.equals("embg") || k.equals("edb")) return i;
                    }
                    break; // само првиот непразен ред е заглавие
                }
            }
        }
        return 0;
    }

    public ImportResult read(File file) throws IOException {
        return read(file, 0);
    }

    public ImportResult read(File file, int sheetIndex) throws IOException {
        ImportResult result = new ImportResult();
        try (Workbook wb = WorkbookFactory.create(file, null, true)) {
            if (sheetIndex < 0 || sheetIndex >= wb.getNumberOfSheets()) {
                throw new IOException("Sheet бр. " + (sheetIndex + 1) + " не постои во фајлот.");
            }
            Sheet sheet = wb.getSheetAt(sheetIndex);

            // 1) најди го редот со имиња на колони (прв непразен ред)
            int headerRowIdx = -1;
            for (int r = sheet.getFirstRowNum(); r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row != null && !isRowEmpty(row)) {
                    headerRowIdx = r;
                    break;
                }
            }
            if (headerRowIdx < 0) {
                throw new IOException("Избраниот sheet \"" + sheet.getSheetName() + "\" е празен.");
            }

            // 2) имиња на колони -> индекс
            Map<String, Integer> columns = new LinkedHashMap<>();
            Map<String, Integer> seen = new HashMap<>();
            Row headerRow = sheet.getRow(headerRowIdx);
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                String raw = cellText(headerRow.getCell(c), false, "");
                String key = normalize(raw);
                if (key.isEmpty()) continue;
                int n = seen.merge(key, 1, Integer::sum);
                if (n > 1) key = key + "#" + n;   // втора колона со исто име, пр. name -> name#2
                columns.put(key, c);
            }

            for (String key : columns.keySet()) {
                if (!HEADER_FIELDS.containsKey(key) && !DETAIL_FIELDS.containsKey(key)) {
                    result.getNotes().add("Колоната \"" + cellText(headerRow.getCell(columns.get(key)), false, "")
                            + "\" не е препознаена и ќе биде игнорирана.");
                }
            }
            Map<String, List<String>> required = new LinkedHashMap<>();
            required.put("edb", Arrays.asList("edb", "ppftaxpayer"));
            required.put("embg", Arrays.asList("embg"));
            required.put("surname", Arrays.asList("surname", "prezime"));
            required.put("grossIncome (бруто)", Arrays.asList("grossincome", "grosslncome", "bruto", "brutoiznos", "бруто", "брутоизнос"));
            required.put("ptpCode", Arrays.asList("ptpcode", "typepayment"));
            for (Map.Entry<String, List<String>> e : required.entrySet()) {
                if (e.getValue().stream().noneMatch(columns::containsKey)) {
                    result.getNotes().add("Недостасува колона \"" + e.getKey() + "\".");
                }
            }

            // 3) податоци
            int autoId = 0;
            for (int r = headerRowIdx + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || isRowEmpty(row)) continue;

                // заглавие – се пополнува од првиот ред каде вредноста постои
                for (Map.Entry<String, BiConsumer<CalculationHeader, String>> e : HEADER_FIELDS.entrySet()) {
                    Integer col = columns.get(e.getKey());
                    if (col == null) continue;
                    String v = cellText(row.getCell(col), DATE_COLUMNS.contains(e.getKey()), e.getKey());
                    if (!v.isEmpty() && isBlank(headerValue(result.getHeader(), e.getKey()))) {
                        e.getValue().accept(result.getHeader(), v);
                    }
                }

                CalculationDetail d = new CalculationDetail();
                d.setExcelRow(r + 1);
                boolean any = false;
                for (Map.Entry<String, BiConsumer<CalculationDetail, String>> e : DETAIL_FIELDS.entrySet()) {
                    Integer col = columns.get(e.getKey());
                    if (col == null) continue;
                    String v = cellText(row.getCell(col), DATE_COLUMNS.contains(e.getKey()), e.getKey());
                    if (!v.isEmpty()) {
                        e.getValue().accept(d, v);
                        if (!e.getKey().equals("rowid")) any = true;
                    }
                }
                if (!any) continue; // ред само со заглавие, без лице

                autoId++;
                if (d.getRowId().isEmpty()) d.setRowId(String.valueOf(autoId));
                result.getDetails().add(d);
            }
        }
        return result;
    }

    private static String headerValue(CalculationHeader h, String key) {
        switch (key) {
            case "edb": case "ppftaxpayer": return h.getEdb();
            case "name": return h.getName();
            case "pcabankaccount": return h.getPcaBankAccount();
            case "periodfrom": return h.getPeriodFrom();
            case "periodto": return h.getPeriodTo();
            case "contact": return h.getContact();
            case "mail": case "email": return h.getMail();
            case "telefon": case "phone": return h.getTelefon();
            case "comment": return h.getComment();
            default: return "";
        }
    }

    /** "pca_bank_account" -> "pcabankaccount", "Gross Income" -> "grossincome", "Бруто износ" -> "брутоизнос" */
    static String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}#]", "");
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    private static boolean isRowEmpty(Row row) {
        for (Cell c : row) {
            if (!cellText(c, false, "").isEmpty()) return false;
        }
        return true;
    }

    /**
     * Ја враќа вредноста на ќелијата како текст:
     * броеви без ".0" и без научна нотација (ЕМБГ, ЕДБ, сметки), датуми во dd.MM.yyyy,
     * шифрата на начин на плаќање се дополнува на 5 цифри (1 -> 00001),
     * ЕМБГ пократок од 13 цифри се дополнува со нули напред.
     */
    static String cellText(Cell cell, boolean isDate, String key) {
        if (cell == null) return "";
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) type = cell.getCachedFormulaResultType();

        String value;
        switch (type) {
            case NUMERIC: {
                double d = cell.getNumericCellValue();
                if ((isDate || DateUtil.isCellDateFormatted(cell)) && DateUtil.isValidExcelDate(d)) {
                    LocalDate date = DateUtil.getJavaDate(d).toInstant()
                            .atZone(ZoneId.systemDefault()).toLocalDate();
                    value = date.format(OUT_DATE);
                } else {
                    value = plainNumber(d);
                }
                break;
            }
            case STRING:
                value = cell.getStringCellValue().trim();
                if (isDate) value = normalizeDate(value);
                break;
            case BOOLEAN:
                value = String.valueOf(cell.getBooleanCellValue());
                break;
            default:
                value = "";
        }

        if ("ptpcode".equals(key) && value.matches("\\d{1,4}")) {
            value = String.format("%05d", Integer.parseInt(value));
        }
        // ЕМБГ: Excel ја брише водечката нула (0101990450001 -> 101990450001),
        // па ако е само од цифри и пократок од 13 – дополни со 0 напред.
        if ("embg".equals(key) && value.matches("\\d{1,12}")) {
            StringBuilder zeros = new StringBuilder();
            for (int i = value.length(); i < 13; i++) zeros.append('0');
            value = zeros + value;
        }
        return value;
    }

    private static String plainNumber(double d) {
        BigDecimal bd = BigDecimal.valueOf(d).stripTrailingZeros();
        if (bd.scale() < 0) bd = bd.setScale(0);
        return bd.toPlainString();
    }

    /** Текстуален датум (пр. 1.8.2017, 2017-08-01) -> 01.08.2017. Ако не може – останува како што е. */
    static String normalizeDate(String s) {
        if (s.isEmpty()) return s;
        for (DateTimeFormatter f : IN_DATES) {
            try {
                return LocalDate.parse(s, f).format(OUT_DATE);
            } catch (DateTimeParseException ignored) {
                // пробај следен формат
            }
        }
        return s;
    }

    /** Листа на очекувани колони – се користи за генерирање празен Excel шаблон. */
    public static List<String> templateColumns() {
        return new ArrayList<>(Arrays.asList(
                "edb", "name", "pca_bank_account", "periodfrom", "periodto", "mail",
                "row_id", "embg", "name2", "surname", "municipality_code", "code", "code3",
                "grossIncome", "ptpCode", "bankAccount", "paymentdate", "datumResenieDo",
                "brojResenieDo", "avans", "ddv_iznos", "grossFree", "commentDoc"));
    }
}
