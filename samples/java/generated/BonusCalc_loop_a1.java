import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public class BonusCalc_loop_a1 {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String inputLine = reader.readLine();
        if (inputLine == null) {
            return;
        }
        String[] parts = inputLine.trim().split("\\s+");
        if (parts.length < 2) {
            return;
        }
        String salaryStr = parts[0];
        String yearsStr = parts[1];

        BigDecimal wsSalary = new BigDecimal(salaryStr);
        int wsYears = Integer.parseInt(yearsStr);

        // Determine bonus rate
        BigDecimal wsBonusRate;
        if (wsYears < 2) {
            wsBonusRate = new BigDecimal("0.020");
        } else if (wsYears < 5) {
            wsBonusRate = new BigDecimal("0.050");
        } else if (wsYears < 10) {
            wsBonusRate = new BigDecimal("0.100");
        } else {
            if (wsSalary.compareTo(new BigDecimal("1000000.00")) > 0) {
                wsBonusRate = new BigDecimal("0.120");
            } else {
                wsBonusRate = new BigDecimal("0.150");
            }
        }

        // Compute bonus amount rounded to 2 decimal places
        BigDecimal wsBonusAmount = wsSalary.multiply(wsBonusRate)
                .setScale(2, RoundingMode.HALF_UP);

        // Compute total pay rounded to 2 decimal places
        BigDecimal wsTotalPay = wsSalary.add(wsBonusAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // Prepare display strings with PIC ZZZZZZ9.99 format (width 10, leading spaces)
        String wsSalaryDisplay = formatDisplay(wsSalary);
        String wsBonusDisplay = formatDisplay(wsBonusAmount);
        String wsTotalDisplay = formatDisplay(wsTotalPay);

        System.out.println("SALARY=" + wsSalaryDisplay);
        System.out.println("BONUS=" + wsBonusDisplay);
        System.out.println("TOTAL=" + wsTotalDisplay);
    }

    private static String formatDisplay(BigDecimal value) {
        // Ensure exactly two decimal places
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        // Width 10 includes decimal point and two fraction digits
        return String.format(Locale.US, "%10.2f", scaled);
    }
}
