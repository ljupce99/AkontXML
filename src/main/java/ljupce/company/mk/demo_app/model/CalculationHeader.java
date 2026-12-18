package ljupce.company.mk.demo_app.model;

/**
 * Заглавие на аконтативната пресметка (податоци за обврзникот / исплатувачот).
 */
public class CalculationHeader {
    private String edb = "";
    private String name = "";
    private String pcaBankAccount = "";
    private String periodFrom = "";
    private String periodTo = "";
    private String contact = "";
    private String mail = "";
    private String telefon = "";
    private String comment = "";

    public String getEdb() { return edb; }
    public void setEdb(String edb) { this.edb = nz(edb); }

    public String getName() { return name; }
    public void setName(String name) { this.name = nz(name); }

    public String getPcaBankAccount() { return pcaBankAccount; }
    public void setPcaBankAccount(String v) { this.pcaBankAccount = nz(v); }

    public String getPeriodFrom() { return periodFrom; }
    public void setPeriodFrom(String v) { this.periodFrom = nz(v); }

    public String getPeriodTo() { return periodTo; }
    public void setPeriodTo(String v) { this.periodTo = nz(v); }

    public String getContact() { return contact; }
    public void setContact(String v) { this.contact = nz(v); }

    public String getMail() { return mail; }
    public void setMail(String v) { this.mail = nz(v); }

    public String getTelefon() { return telefon; }
    public void setTelefon(String v) { this.telefon = nz(v); }

    public String getComment() { return comment; }
    public void setComment(String v) { this.comment = nz(v); }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
