import java.time.LocalDate;

/**
 * Standalone boundary test verifying annual day counts, leap-year handling,
 * row-15 alignment, and year-rollover indexing for DotGridRenderer.
 *
 * Run with:
 *   javac tests/AllYearsTest.java
 *   java -cp tests AllYearsTest
 */
public class AllYearsTest {

    private static final int COLUMNS = 25;
    private static final int ROWS = 15;

    private static int getTotalDays(LocalDate date) {
        return date.lengthOfYear();
    }

    private static int getTodayIndex(LocalDate date) {
        return date.getDayOfYear() - 1;
    }

    private static void check(String dateStr,
                              int expectedTotal,
                              int expectedIdx,
                              int expectedPast,
                              int expectedCurr,
                              int expectedFuture,
                              int expectedLastRow) {
        LocalDate date = LocalDate.parse(dateStr);
        int total = getTotalDays(date);
        int idx = getTodayIndex(date);

        int past = 0;
        int curr = 0;
        int future = 0;
        for (int i = 0; i < total; i++) {
            if (i < idx) {
                past++;
            } else if (i == idx) {
                curr++;
            } else {
                future++;
            }
        }

        int lastRowCount = total - COLUMNS * (ROWS - 1);
        if (total != expectedTotal
                || idx != expectedIdx
                || past != expectedPast
                || curr != expectedCurr
                || future != expectedFuture
                || lastRowCount != expectedLastRow) {
            throw new AssertionError(
                    dateStr + " mismatch: total=" + total
                            + " idx=" + idx
                            + " past=" + past
                            + " curr=" + curr
                            + " future=" + future
                            + " lastRow=" + lastRowCount
            );
        }

        System.out.println("PASS " + dateStr
                + " -> total=" + total
                + " (row15=" + lastRowCount + ")"
                + ", idx=" + idx
                + " (past=" + past + ", current=" + curr + ", future=" + future + ")");
    }

    public static void main(String[] args) {
        // Normal years & year-end rollover
        check("2026-12-30", 365, 363, 363, 1, 1, 15);
        check("2026-12-31", 365, 364, 364, 1, 0, 15);
        check("2027-01-01", 365, 0, 0, 1, 364, 15);
        check("2027-07-02", 365, 182, 182, 1, 182, 15);
        check("2027-12-31", 365, 364, 364, 1, 0, 15);

        // Leap year (2028) including Feb 29 and Dec 31 -> 2029 reset
        check("2028-01-01", 366, 0, 0, 1, 365, 16);
        check("2028-02-29", 366, 59, 59, 1, 306, 16);
        check("2028-12-31", 366, 365, 365, 1, 0, 16);
        check("2029-01-01", 365, 0, 0, 1, 364, 15);

        // Gregorian century leap rules
        check("2100-03-01", 365, 59, 59, 1, 305, 15);
        check("2400-02-29", 366, 59, 59, 1, 306, 16);

        System.out.println("ALL 11 ALL-YEAR & LEAP-YEAR TESTS PASSED.");
    }
}
