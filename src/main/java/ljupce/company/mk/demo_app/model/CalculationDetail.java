package ljupce.company.mk.demo_app.model;

/**
 * Еден ред од пресметката (calculation_detail) – едно физичко лице / една исплата.
 */
public class CalculationDetail {
    /** Реден број на редот во Excel (за пораки за грешки). */
    private int excelRow;

    private String rowId = "";
    private String embg = "";
    private String name = "";
    private String surname = "";
    private String municipalityCode = "";
    private String typeIncomeCode = "";
    private String subtypeIncomeCode = "";
    private String grossIncome = "";
    private String avans = "";
    private String ddvIznos = "";
    private String ptpCode = "";
    private String bankAccount = "";
    private String paymentDate = "";
    private String brojResenieDo = "";
    private String datumResenieDo = "";
    private String commentDoc = "";
    private String grossFree = "";

    public int getExcelRow() { return excelRow; }
    public void setExcelRow(int excelRow) { this.excelRow = excelRow; }

    public String getRowId() { return rowId; }
    public void setRowId(String v) { this.rowId = nz(v); }

    public String getEmbg() { return embg; }
    public void setEmbg(String v) { this.embg = nz(v); }

    public String getName() { return name; }
    public void setName(String v) { this.name = nz(v); }

    public String getSurname() { return surname; }
    public void setSurname(String v) { this.surname = nz(v); }

    public String getMunicipalityCode() { return municipalityCode; }
    public void setMunicipalityCode(String v) { this.municipalityCode = nz(v); }

    public String getTypeIncomeCode() { return typeIncomeCode; }
    public void setTypeIncomeCode(String v) { this.typeIncomeCode = nz(v); }

    public String getSubtypeIncomeCode() { return subtypeIncomeCode; }
    public void setSubtypeIncomeCode(String v) { this.subtypeIncomeCode = nz(v); }

    public String getGrossIncome() { return grossIncome; }
    public void setGrossIncome(String v) { this.grossIncome = nz(v); }

    public String getAvans() { return avans; }
    public void setAvans(String v) { this.avans = nz(v); }

    public String getDdvIznos() { return ddvIznos; }
    public void setDdvIznos(String v) { this.ddvIznos = nz(v); }

    public String getPtpCode() { return ptpCode; }
    public void setPtpCode(String v) { this.ptpCode = nz(v); }

    public String getBankAccount() { return bankAccount; }
    public void setBankAccount(String v) { this.bankAccount = nz(v); }

    public String getPaymentDate() { return paymentDate; }
    public void setPaymentDate(String v) { this.paymentDate = nz(v); }

    public String getBrojResenieDo() { return brojResenieDo; }
    public void setBrojResenieDo(String v) { this.brojResenieDo = nz(v); }

    public String getDatumResenieDo() { return datumResenieDo; }
    public void setDatumResenieDo(String v) { this.datumResenieDo = nz(v); }

    public String getCommentDoc() { return commentDoc; }
    public void setCommentDoc(String v) { this.commentDoc = nz(v); }

    public String getGrossFree() { return grossFree; }
    public void setGrossFree(String v) { this.grossFree = nz(v); }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
