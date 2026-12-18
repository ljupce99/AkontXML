package ljupce.company.mk.demo_app.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Резултат од читањето на Excel фајлот.
 */
public class ImportResult {
    private final CalculationHeader header = new CalculationHeader();
    private final List<CalculationDetail> details = new ArrayList<>();
    /** Пораки за колони кои не се препознаени, колони што недостасуваат итн. */
    private final List<String> notes = new ArrayList<>();

    public CalculationHeader getHeader() { return header; }
    public List<CalculationDetail> getDetails() { return details; }
    public List<String> getNotes() { return notes; }
}
