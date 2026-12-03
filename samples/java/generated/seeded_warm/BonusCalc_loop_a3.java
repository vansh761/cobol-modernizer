import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class BonusCalc_loop_a3 {
    private static final BigDecimal RATE_0_020 = new BigDecimal("0.020");
    private static final BigDecimal RATE_0_050 = new BigDecimal("0.050");
    private static final BigDecimal RATE_0_100 = new BigDecimal("0.100");
    private static final BigDecimal RATE_0_120 = new BigDecimal("0.120");
    private static final BigDecimal RATE_0_150 = new BigDecimal("0.150");
    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String inputLine = br.readLine();
        if (inputLine == null) {
            return;
        }

        // Unstring by space into salary display token and years token
        String[] parts = inputLine.trim().split("\\s+");
        String salaryToken = parts.length > 0 ? parts[0] : "";
        String yearsToken = parts.length > 1 ? parts[1] : "0";

        // Convert salary token to numeric value (NUMVAL equivalent)
        BigDecimal wsSalary = new BigDecimal(salaryToken).setScale(2, RoundingMode.HALF_UP);
        int wsYears = Integer.parseInt(yearsToken);

        // Determine bonus rate
        BigDecimal wsBonusRate;
        if (wsYears < 2) {
            wsBonusRate = RATE_0_020;
        } else if (wsYears < 5) {
            wsBonusRate = RATE_0_050;
        } else if (wsYears < 10) {
            wsBonusRate = RATE_0_100;
        } else {
            if (wsSalary.compareTo(ONE_MILLION) > 0) {
                wsBonusRate = RATE_0_120;
            } else {
                wsBonusRate = RATE_0_150;
            }
        }

        // Compute bonus amount rounded to 2 decimal places
        BigDecimal wsBonusAmount = wsSalary.multiply(wsBonusRate)
                .setScale(2, RoundingMode.HALF_UP);

        // Compute total pay rounded to 2 decimal places
        BigDecimal wsTotalPay = wsSalary.add(wsBonusAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // Prepare display strings using PIC ZZZZZZ9.99 format
        String wsSalaryDisplay = formatEdited(wsSalary);
        String wsBonusDisplay = formatEdited(wsBonusAmount);
        String wsTotalDisplay = formatEdited(wsTotalPay);

        // Output
        System.out.println("SALARY=" + wsSalaryDisplay);
        System.out.println("BONUS=" + wsBonusDisplay);
        System.out.println("TOTAL=" + wsTotalDisplay);
    }

    // Formats a numeric value according to PIC ZZZZZZ9.99
    private static String formatEdited(BigDecimal value) {
        // Ensure value has exactly two decimal places (already rounded)
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        BigDecimal[] parts = rounded.abs().divideAndRemainder(BigDecimal.ONE);
        String intPart = parts[0].toPlainString(); // integer part without sign
        int fraction = parts[1].movePointRight(2).intValue(); // two decimal digits

        // Pad integer part with spaces to width 7
        String paddedInt = String.format("%7s", intPart);
        return paddedInt + "." + String.format("%02d", fraction);
    }
}
