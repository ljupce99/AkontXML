package ljupce.company.mk.demo_app.service;

import ljupce.company.mk.demo_app.model.CalculationDetail;
import ljupce.company.mk.demo_app.model.CalculationHeader;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Генерира XML фајл според ppf_acc_calc.xsd (УЈП – аконтативна пресметка ППФ)
 * и го проверува против самата XSD шема.
 */
public class XmlGenerator {

    private static final String IND = "    ";

    public String generate(CalculationHeader h, List<CalculationDetail> details) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        sb.append("<ujp_ppf_acc_calc>\n");

        sb.append(IND).append("<ppfTaxpayer>\n");
        el(sb, 2, "edb", h.getEdb());
        sb.append(IND).append("</ppfTaxpayer>\n");
        el(sb, 1, "name", h.getName());
        opt(sb, 1, "pca_bank_account", h.getPcaBankAccount());
        el(sb, 1, "periodfrom", h.getPeriodFrom());
        el(sb, 1, "periodto", h.getPeriodTo());
        opt(sb, 1, "contact", h.getContact());
        el(sb, 1, "mail", h.getMail());
        opt(sb, 1, "telefon", h.getTelefon());
        opt(sb, 1, "comment", h.getComment());

        for (CalculationDetail d : details) {
            sb.append(IND).append("<calculation_detail>\n");
            el(sb, 2, "row_id", d.getRowId());
            el(sb, 2, "embg", d.getEmbg());
            el(sb, 2, "name", d.getName());
            el(sb, 2, "surname", d.getSurname());
            wrap(sb, "parMunicipality", "municipality_code", d.getMunicipalityCode());
            wrap(sb, "type_income", "code", d.getTypeIncomeCode());
            wrap(sb, "subtype_income", "code", d.getSubtypeIncomeCode());
            el(sb, 2, "grossIncome", d.getGrossIncome());
            opt(sb, 2, "avans", d.getAvans());
            opt(sb, 2, "ddv_iznos", d.getDdvIznos());
            wrap(sb, "type_payment", "ptpCode", d.getPtpCode());
            opt(sb, 2, "bankAccount", d.getBankAccount());
            opt(sb, 2, "paymentdate", d.getPaymentDate());
            opt(sb, 2, "brojResenieDo", d.getBrojResenieDo());
            opt(sb, 2, "datumResenieDo", d.getDatumResenieDo());
            opt(sb, 2, "commentDoc", d.getCommentDoc());
            opt(sb, 2, "grossFree", d.getGrossFree());
            sb.append(IND).append("</calculation_detail>\n");
        }
        sb.append("</ujp_ppf_acc_calc>\n");
        return sb.toString();
    }

    public void write(String xml, Path target) throws IOException {
        try (Writer w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            w.write(xml);
        }
    }

    /** Проверка против ppf_acc_calc.xsd. Враќа листа грешки (празна = валиден XML). */
    public List<String> validateAgainstXsd(String xml) {
        List<String> errors = new ArrayList<>();
        try {
            URL xsd = XmlGenerator.class.getResource("/ljupce/company/mk/demo_app/ppf_acc_calc.xsd");
            if (xsd == null) {
                errors.add("XSD шемата не е пронајдена во ресурсите.");
                return errors;
            }
            SchemaFactory sf = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Schema schema = sf.newSchema(xsd);
            Validator v = schema.newValidator();
            v.setErrorHandler(new org.xml.sax.ErrorHandler() {
                @Override public void warning(SAXParseException e) { }
                @Override public void error(SAXParseException e) { errors.add(describe(e)); }
                @Override public void fatalError(SAXParseException e) { errors.add(describe(e)); }
            });
            v.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            if (errors.isEmpty()) errors.add(e.getMessage());
        }
        return errors;
    }

    private static String describe(SAXParseException e) {
        return "XSD (линија " + e.getLineNumber() + "): " + e.getMessage();
    }

    // ---------- помошни ----------

    private static void el(StringBuilder sb, int level, String name, String value) {
        sb.append(indent(level)).append('<').append(name).append('>')
                .append(escape(value)).append("</").append(name).append(">\n");
    }

    private static void opt(StringBuilder sb, int level, String name, String value) {
        if (value != null && !value.trim().isEmpty()) el(sb, level, name, value);
    }

    private static void wrap(StringBuilder sb, String outer, String inner, String value) {
        sb.append(indent(2)).append('<').append(outer).append(">\n");
        el(sb, 3, inner, value);
        sb.append(indent(2)).append("</").append(outer).append(">\n");
    }

    private static String indent(int level) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < level; i++) sb.append(IND);
        return sb.toString();
    }

    static String escape(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '&': out.append("&amp;"); break;
                case '<': out.append("&lt;"); break;
                case '>': out.append("&gt;"); break;
                case '"': out.append("&quot;"); break;
                case '\'': out.append("&apos;"); break;
                default:
                    // отстрани невалидни контролни знаци за XML 1.0
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') out.append(c);
            }
        }
        return out.toString();
    }
}
