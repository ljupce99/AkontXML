package ljupce.company.mk.demo_app.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Шифрарници од УЈП (PAR_MUNICIPALITY, PPF_TYPEINCOME, PPF_SUBINCOME, PPF_TYPEPAYMENT).
 * Вчитани се од resources/.../codes/*.txt (шифра TAB опис).
 */
public final class CodeTables {

    private static final CodeTables INSTANCE = new CodeTables();

    private final Map<String, String> municipalities = load("municipality.txt");
    private final Map<String, String> typeIncome = load("type_income.txt");
    private final Map<String, String> subtypeIncome = load("subtype_income.txt");
    private final Map<String, String> typePayment = load("type_payment.txt");

    private CodeTables() { }

    public static CodeTables get() { return INSTANCE; }

    public Map<String, String> municipalities() { return municipalities; }
    public Map<String, String> typeIncome() { return typeIncome; }
    public Map<String, String> subtypeIncome() { return subtypeIncome; }
    public Map<String, String> typePayment() { return typePayment; }

    private static Map<String, String> load(String file) {
        Map<String, String> map = new LinkedHashMap<>();
        try (InputStream in = CodeTables.class.getResourceAsStream("/ljupce/company/mk/demo_app/codes/" + file)) {
            if (in == null) {
                return Collections.emptyMap();
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab > 0) {
                    map.put(line.substring(0, tab).trim(), line.substring(tab + 1).trim());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Collections.unmodifiableMap(map);
    }
}
