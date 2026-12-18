package ljupce.company.mk.demo_app.service;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Креира празен Excel шаблон со точните колони. Сите колони се форматирани како текст,
 * за Excel да не ги претвора ЕМБГ/ЕДБ во 1.23E+12 и да не ги брише водечките нули (00001).
 */
public class ExcelTemplate {

    public void create(Path target) throws IOException {
        List<String> cols = ExcelReader.templateColumns();
        try (Workbook wb = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(target)) {
            Sheet sheet = wb.createSheet("ppf_acc_calc");

            CellStyle text = wb.createCellStyle();
            text.setDataFormat(wb.createDataFormat().getFormat("@"));

            CellStyle head = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);

            Row header = sheet.createRow(0);
            for (int i = 0; i < cols.size(); i++) {
                header.createCell(i).setCellValue(cols.get(i));
                header.getCell(i).setCellStyle(head);
                sheet.setDefaultColumnStyle(i, text);
                sheet.setColumnWidth(i, 18 * 256);
            }
            sheet.createFreezePane(0, 1);
            wb.write(out);
        }
    }
}
