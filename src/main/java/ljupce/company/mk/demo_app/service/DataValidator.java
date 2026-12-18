package ljupce.company.mk.demo_app.service;

import ljupce.company.mk.demo_app.model.CalculationDetail;
import ljupce.company.mk.demo_app.model.CalculationHeader;
import ljupce.company.mk.demo_app.model.ValidationMessage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Проверки според правилата во ppf_acc_calc.xsd и readme од УЈП.
 */
public class DataValidator {

    private static final DateTimeFormatter STRICT = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final LocalDate MIN_PERIOD = LocalDate.of(2018, 1, 1);
    public static final String PTP_TRANSACTION_ACCOUNT = "00001";
    public static final String PTP_OTHER = "00002";

    private final CodeTables codes = CodeTables.get();

    public List<ValidationMessage> validate(CalculationHeader h, List<CalculationDetail> details) {
        List<ValidationMessage> m = new ArrayList<>();

        // ---------- заглавие ----------
        if (h.getEdb().isEmpty()) {
            m.add(ValidationMessage.error(0, "ЕДБ (edb) е задолжителен."));
        } else if (!h.getEdb().matches("\\d{13}")) {
            m.add(ValidationMessage.warning(0, "ЕДБ \"" + h.getEdb() + "\" не е 13 цифри."));
        }
        if (h.getName().isEmpty()) m.add(ValidationMessage.error(0, "Назив (name) е задолжителен."));
        if (h.getName().length() > 255) m.add(ValidationMessage.error(0, "Назив е подолг од 255 знаци."));
        if (h.getPcaBankAccount().length() > 50) m.add(ValidationMessage.error(0, "pca_bank_account е подолга од 50 знаци."));
        if (h.getMail().isEmpty()) {
            m.add(ValidationMessage.error(0, "E-mail (mail) е задолжителен."));
        } else if (!h.getMail().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            m.add(ValidationMessage.warning(0, "E-mail \"" + h.getMail() + "\" не изгледа валиден."));
        }
        if (h.getContact().length() > 50) m.add(ValidationMessage.error(0, "Контакт е подолг од 50 знаци."));
        if (h.getTelefon().length() > 50) m.add(ValidationMessage.error(0, "Телефон е подолг од 50 знаци."));
        if (h.getComment().length() > 1000) m.add(ValidationMessage.error(0, "Коментар е подолг од 1000 знаци."));

        LocalDate from = checkDate(m, 0, "Период од (periodfrom)", h.getPeriodFrom(), true);
        LocalDate to = checkDate(m, 0, "Период до (periodto)", h.getPeriodTo(), true);
        if (from != null && from.isBefore(MIN_PERIOD)) m.add(ValidationMessage.error(0, "Период од мора да е >= 01.01.2018."));
        if (to != null && to.isBefore(MIN_PERIOD)) m.add(ValidationMessage.error(0, "Период до мора да е >= 01.01.2018."));
        if (from != null && to != null && to.isBefore(from)) m.add(ValidationMessage.error(0, "Период до е пред период од."));

        // ---------- редови ----------
        if (details.isEmpty()) {
            m.add(ValidationMessage.error(0, "Нема ниту еден ред со лице (calculation_detail)."));
        }
        java.util.Set<String> rowIds = new java.util.HashSet<>();
        for (CalculationDetail d : details) {
            int r = d.getExcelRow();

            if (!d.getRowId().matches("\\d+")) {
                m.add(ValidationMessage.error(r, "row_id \"" + d.getRowId() + "\" мора да е цел број."));
            } else if (!rowIds.add(d.getRowId())) {
                m.add(ValidationMessage.warning(r, "row_id " + d.getRowId() + " се повторува."));
            }

            if (d.getEmbg().isEmpty()) {
                m.add(ValidationMessage.error(r, "ЕМБГ е задолжителен."));
            } else if (!d.getEmbg().matches("\\d{13}")) {
                m.add(ValidationMessage.warning(r, "ЕМБГ \"" + d.getEmbg() + "\" не е 13 цифри (во ред е само за странско лице)."));
            }
            if (d.getName().isEmpty()) m.add(ValidationMessage.error(r, "Име е задолжително."));
            if (d.getSurname().isEmpty()) m.add(ValidationMessage.error(r, "Презиме е задолжително."));

            checkCode(m, r, "Општина (municipality_code)", d.getMunicipalityCode(), codes.municipalities());
            checkCode(m, r, "Вид на приход (code)", d.getTypeIncomeCode(), codes.typeIncome());
            checkCode(m, r, "Подвид на приход (code3)", d.getSubtypeIncomeCode(), codes.subtypeIncome());
            checkCode(m, r, "Начин на плаќање (ptpCode)", d.getPtpCode(), codes.typePayment());

            checkAmount(m, r, "Бруто приход (grossIncome)", d.getGrossIncome(), true);
            checkAmount(m, r, "Аванс (avans)", d.getAvans(), false);
            checkAmount(m, r, "ДДВ износ (ddv_iznos)", d.getDdvIznos(), false);
            checkAmount(m, r, "grossFree", d.getGrossFree(), false);

            checkDate(m, r, "Датум на исплата (paymentdate)", d.getPaymentDate(), false);
            checkDate(m, r, "datumResenieDo", d.getDatumResenieDo(), false);

            if (PTP_OTHER.equals(d.getPtpCode()) && d.getPaymentDate().isEmpty()) {
                m.add(ValidationMessage.error(r, "Датум на исплата е задолжителен кога начинот на плаќање е 00002 (друг начин)."));
            }
            if (PTP_TRANSACTION_ACCOUNT.equals(d.getPtpCode()) && d.getBankAccount().isEmpty()) {
                m.add(ValidationMessage.warning(r, "Начин на плаќање е трансакциска сметка, а сметката (bankAccount) е празна."));
            }
            if (d.getCommentDoc().length() > 255) {
                m.add(ValidationMessage.error(r, "commentDoc е подолг од 255 знаци."));
            }
        }
        return m;
    }

    private static void checkCode(List<ValidationMessage> m, int r, String label, String value, Map<String, String> table) {
        if (value.isEmpty()) {
            m.add(ValidationMessage.error(r, label + " е задолжителна."));
        } else if (!table.isEmpty() && !table.containsKey(value)) {
            m.add(ValidationMessage.warning(r, label + " \"" + value + "\" ја нема во шифрарникот на УЈП."));
        }
    }

    private static void checkAmount(List<ValidationMessage> m, int r, String label, String value, boolean required) {
        if (value.isEmpty()) {
            if (required) m.add(ValidationMessage.error(r, label + " е задолжителен."));
            return;
        }
        if (!value.matches("\\d+")) {
            m.add(ValidationMessage.error(r, label + " \"" + value + "\" мора да е цел ненегативен број (без децимали)."));
        }
    }

    private static LocalDate checkDate(List<ValidationMessage> m, int r, String label, String value, boolean required) {
        if (value.isEmpty()) {
            if (required) m.add(ValidationMessage.error(r, label + " е задолжителен."));
            return null;
        }
        try {
            return LocalDate.parse(value, STRICT);
        } catch (DateTimeParseException e) {
            m.add(ValidationMessage.error(r, label + " \"" + value + "\" не е во формат dd.MM.yyyy."));
            return null;
        }
    }
}
