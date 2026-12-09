package dailynest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The "Custom Date" grouping from the proposal: Daily, Weekly, Monthly or Yearly. */
public enum Period {
    DAILY("Daily"), WEEKLY("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly");

    public final String label;

    Period(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }

    /** First day of the period that contains d. */
    public LocalDate start(LocalDate d) {
        switch (this) {
            case WEEKLY: return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTHLY: return d.withDayOfMonth(1);
            case YEARLY: return d.withDayOfYear(1);
            default: return d;
        }
    }

    /** First day AFTER the period that contains d. */
    public LocalDate endExclusive(LocalDate d) {
        LocalDate s = start(d);
        switch (this) {
            case WEEKLY: return s.plusWeeks(1);
            case MONTHLY: return s.plusMonths(1);
            case YEARLY: return s.plusYears(1);
            default: return s.plusDays(1);
        }
    }

    public LocalDate previous(LocalDate d) {
        switch (this) {
            case WEEKLY: return d.minusWeeks(1);
            case MONTHLY: return d.minusMonths(1);
            case YEARLY: return d.minusYears(1);
            default: return d.minusDays(1);
        }
    }

    public String describe(LocalDate d) {
        LocalDate s = start(d);
        LocalDate e = endExclusive(d).minusDays(1);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
        switch (this) {
            case DAILY: return s.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.ENGLISH));
            case WEEKLY: return s.format(f) + " – " + e.format(f);
            case MONTHLY: return s.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
            default: return String.valueOf(s.getYear());
        }
    }

    /** Labels of the chart buckets inside the period (hours, days or months). */
    public List<String> bucketLabels(LocalDate d) {
        List<String> out = new ArrayList<>();
        LocalDate s = start(d);
        switch (this) {
            case DAILY:
                for (int h = 0; h < 24; h++) out.add(String.format("%02d:00", h));
                break;
            case WEEKLY:
                for (int i = 0; i < 7; i++) {
                    LocalDate x = s.plusDays(i);
                    out.add(x.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + x.getMonthValue() + "/" + x.getDayOfMonth());
                }
                break;
            case MONTHLY:
                for (int i = 1; i <= s.lengthOfMonth(); i++) out.add(String.valueOf(i));
                break;
            default:
                for (int m = 1; m <= 12; m++)
                    out.add(java.time.Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        return out;
    }

    public int bucketIndex(LocalDateTime t, LocalDate d) {
        switch (this) {
            case DAILY: return t.getHour();
            case WEEKLY: return (int) ChronoUnit.DAYS.between(start(d), t.toLocalDate());
            case MONTHLY: return t.getDayOfMonth() - 1;
            default: return t.getMonthValue() - 1;
        }
    }
}
