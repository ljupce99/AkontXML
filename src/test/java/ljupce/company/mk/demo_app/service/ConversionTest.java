package ljupce.company.mk.demo_app.service;

import ljupce.company.mk.demo_app.model.CalculationDetail;
import ljupce.company.mk.demo_app.model.ImportResult;
import ljupce.company.mk.demo_app.model.ValidationMessage;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConversionTest {

    @TempDir
    Path tmp;

    private static java.util.Date date(int y, int m, int d) {
        return java.util.Date.from(LocalDate.of(y, m, d).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
    }

    /** Excel со истите колони како на сликата од корисникот. */
    private File sampleExcel() throws Exception {
        String[] cols = {"edb", "name", "pca_bank_account", "periodfrom", "periodto", "mail", "row_id", "embg",
                "name2", "surname", "municipality_code", "code", "code3", "grossIncome", "ptpCode",
                "bankAccount", "paymentdate", "datumResenieDo"};
        File f = tmp.resolve("test.xlsx").toFile();
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet s = wb.createSheet();
            CellStyle dateStyle = wb.createCellStyle();
            dateStyle.setDataFormat(wb.createDataFormat().getFormat("dd.mm.yyyy"));
            Row h = s.createRow(0);
            for (int i = 0; i < cols.length; i++) h.createCell(i).setCellValue(cols[i]);

            // ред 1: броеви како numeric, датуми како вистински Excel датуми, ptpCode = 1
            Row r = s.createRow(1);
            r.createCell(0).setCellValue(4030990239062d);
            r.createCell(1).setCellValue("Петар Петровски & Co");
            r.createCell(2).setCellValue("MK123978342597");
            r.createCell(3).setCellValue(date(2024, 1, 1));
            r.getCell(3).setCellStyle(dateStyle);
            r.createCell(4).setCellValue(date(2024, 1, 31));
            r.getCell(4).setCellStyle(dateStyle);
            r.createCell(5).setCellValue("petar@example.com");
            r.createCell(6).setCellValue(1);
            r.createCell(7).setCellValue(1234567890123d);
            r.createCell(8).setCellValue("Ана Марија");
            r.createCell(9).setCellValue("Петровска");
            r.createCell(10).setCellValue(179);
            r.createCell(11).setCellValue(2);
            r.createCell(12).setCellValue(21);
            r.createCell(13).setCellValue(22000);
            r.createCell(14).setCellValue(1);
            r.createCell(15).setCellValue(7862314908098d);
            r.createCell(16).setCellValue(date(2024, 1, 24));
            r.getCell(16).setCellStyle(dateStyle);

            // ред 2: заглавието празно (се повторува од ред 1), текстуални вредности
            Row r2 = s.createRow(2);
            r2.createCell(7).setCellValue(101990450001d); // Excel ја изгубил нулата
            r2.createCell(8).setCellValue("Ana");
            r2.createCell(9).setCellValue("Anevska");
            r2.createCell(10).setCellValue("101");
            r2.createCell(11).setCellValue("2");
            r2.createCell(12).setCellValue("21");
            r2.createCell(13).setCellValue("15000");
            r2.createCell(14).setCellValue("00002");
            r2.createCell(16).setCellValue("5.1.2024");

            s.createRow(3); // празен ред – треба да се игнорира
            try (FileOutputStream out = new FileOutputStream(f)) {
                wb.write(out);
            }
        }
        return f;
    }

    @Test
    void excelToValidXml() throws Exception {
        ImportResult res = new ExcelReader().read(sampleExcel());

        assertEquals("4030990239062", res.getHeader().getEdb());
        assertEquals("01.01.2024", res.getHeader().getPeriodFrom());
        assertEquals("31.01.2024", res.getHeader().getPeriodTo());
        assertEquals(2, res.getDetails().size());

        CalculationDetail d1 = res.getDetails().get(0);
        assertEquals("1234567890123", d1.getEmbg());
        assertEquals("Ана Марија", d1.getName());
        assertEquals("00001", d1.getPtpCode());
        assertEquals("179", d1.getMunicipalityCode());
        assertEquals("24.01.2024", d1.getPaymentDate());

        CalculationDetail d2 = res.getDetails().get(1);
        assertEquals("0101990450001", d2.getEmbg()); // водечката нула е вратена
        assertEquals("2", d2.getRowId()); // автоматски row_id
        assertEquals("05.01.2024", d2.getPaymentDate());

        List<ValidationMessage> msgs = new DataValidator().validate(res.getHeader(), res.getDetails());
        msgs.forEach(System.out::println);
        assertTrue(msgs.stream().noneMatch(ValidationMessage::isError));

        XmlGenerator gen = new XmlGenerator();
        String xml = gen.generate(res.getHeader(), res.getDetails());
        System.out.println(xml);
        assertEquals(java.util.Collections.emptyList(), gen.validateAgainstXsd(xml));
        assertTrue(xml.contains("Петар Петровски &amp; Co"));
    }

    @Test
    void detectsErrors() throws Exception {
        ImportResult res = new ExcelReader().read(sampleExcel());
        res.getDetails().get(1).setPaymentDate("");      // 00002 без датум
        res.getDetails().get(0).setGrossIncome("100.5"); // децимали
        res.getHeader().setPeriodFrom("01.01.2017");      // пред 2018
        List<ValidationMessage> msgs = new DataValidator().validate(res.getHeader(), res.getDetails());
        msgs.forEach(System.out::println);
        assertEquals(3, msgs.stream().filter(ValidationMessage::isError).count());
    }

    @Test
    void brutoColumnNames() throws Exception {
        for (String header : Arrays.asList("Бруто", "bruto", "grosslncome", "Gross Income")) {
            File f = tmp.resolve("bruto.xlsx").toFile();
            try (Workbook wb = new XSSFWorkbook()) {
                Sheet s = wb.createSheet();
                Row h = s.createRow(0);
                h.createCell(0).setCellValue("embg");
                h.createCell(1).setCellValue(header);
                Row r = s.createRow(1);
                r.createCell(0).setCellValue("1234567890123");
                r.createCell(1).setCellValue(50000);
                try (FileOutputStream out = new FileOutputStream(f)) {
                    wb.write(out);
                }
            }
            ImportResult res = new ExcelReader().read(f);
            assertEquals("50000", res.getDetails().get(0).getGrossIncome(), header);
            assertTrue(res.getNotes().stream().noneMatch(n -> n.contains("grossIncome") || n.contains("не е препознаена")),
                    header + ": " + res.getNotes());
        }
    }

    @Test
    void multipleSheets() throws Exception {
        File f = tmp.resolve("multi.xlsx").toFile();
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet notes = wb.createSheet("Белешки");
            notes.createRow(0).createCell(0).setCellValue("ова не е пресметка");
            for (String name : Arrays.asList("Јануари", "Февруари")) {
                Sheet s = wb.createSheet(name);
                Row h = s.createRow(0);
                String[] cols = {"edb", "embg", "name2", "surname"};
                for (int i = 0; i < cols.length; i++) h.createCell(i).setCellValue(cols[i]);
                int n = name.equals("Јануари") ? 1 : 3;
                for (int r = 1; r <= n; r++) {
                    Row row = s.createRow(r);
                    row.createCell(1).setCellValue("123456789012" + r);
                    row.createCell(2).setCellValue("Име" + r);
                    row.createCell(3).setCellValue(name);
                }
            }
            try (FileOutputStream out = new FileOutputStream(f)) {
                wb.write(out);
            }
        }
        ExcelReader reader = new ExcelReader();
        assertEquals(Arrays.asList("Белешки", "Јануари", "Февруари"), reader.sheetNames(f));
        assertEquals(1, reader.suggestSheet(f)); // прескокнува „Белешки“
        assertEquals(1, reader.read(f, 1).getDetails().size());
        ImportResult feb = reader.read(f, 2);
        assertEquals(3, feb.getDetails().size());
        assertEquals("Февруари", feb.getDetails().get(0).getSurname());
        assertThrows(java.io.IOException.class, () -> reader.read(f, 5));
    }

    @Test
    void templateIsReadable() throws Exception {
        Path t = tmp.resolve("tpl.xlsx");
        new ExcelTemplate().create(t);
        ImportResult res = new ExcelReader().read(t.toFile());
        assertEquals(0, res.getDetails().size());
        assertTrue(res.getNotes().stream().noneMatch(n -> n.contains("не е препознаена")), res.getNotes().toString());
    }
}
