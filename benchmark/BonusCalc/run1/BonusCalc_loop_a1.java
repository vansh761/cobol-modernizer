import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class BonusCalc_loop_a1 {
    private static final int DISPLAY_INT_WIDTH = 7; // number of integer positions in PIC ZZZZZZ9.99

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String inputLine = br.readLine();
        if (inputLine == null) {
            return;
        }

        // Unstring by space: first token is salary (edited), second token is years
        String[] parts = inputLine.trim().split("\\s+");
        if (parts.length < 2) {
            return;
        }

        String salaryDisplayInput = parts[0];
        String yearsStr = parts[1];

        // Convert edited salary to numeric value
        BigDecimal wsSalary = new BigDecimal(salaryDisplayInput.replaceAll(",", "")).setScale(2, RoundingMode.HALF_UP);
        int wsYears = Integer.parseInt(yearsStr);

        // Determine bonus rate
        BigDecimal wsBonusRate = determineBonusRate(wsYears, wsSalary);

        // Compute bonus amount rounded to 2 decimal places
        BigDecimal wsBonusAmount = wsSalary.multiply(wsBonusRate).setScale(2, RoundingMode.HALF_UP);

        // Compute total pay rounded to 2 decimal places
        BigDecimal wsTotalPay = wsSalary.add(wsBonusAmount).setScale(2, RoundingMode.HALF_UP);

        // Prepare display strings
        String wsSalaryDisplay = formatDisplay(wsSalary);
        String wsBonusDisplay = formatDisplay(wsBonusAmount);
        String wsTotalDisplay = formatDisplay(wsTotalPay);

        // Output
        System.out.println("SALARY=" + wsSalaryDisplay);
        System.out.println("BONUS=" + wsBonusDisplay);
        System.out.println("TOTAL=" + wsTotalDisplay);
    }

    private static BigDecimal determineBonusRate(int years, BigDecimal salary) {
        if (years < 2) {
            return new BigDecimal("0.020");
        } else {
            if (years < 5) {
                return new BigDecimal("0.050");
            } else {
                if (years < 10) {
                    return new BigDecimal("0.100");
                } else {
                    if (salary.compareTo(new BigDecimal("1000000")) > 0) {
                        return new BigDecimal("0.120");
                    } else {
                        return new BigDecimal("0.150");
                    }
                }
            }
        }
    }

    private static String formatDisplay(BigDecimal value) {
        // Ensure exactly two decimal places
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        String plain = rounded.abs().toPlainString(); // no scientific notation
        String[] parts = plain.split("\\.");
        String intPart = parts[0];
        String fracPart = parts.length > 1 ? parts[1] : "00";
        // Pad integer part with spaces to required width
        if (intPart.length() > DISPLAY_INT_WIDTH) {
            // In COBOL this would overflow to asterisks; we mimic by truncating leftmost digits
            intPart = intPart.substring(intPart.length() - DISPLAY_INT_WIDTH);
        }
        String paddedInt = String.format("%" + DISPLAY_INT_WIDTH + "s", intPart);
        // Ensure fraction has exactly two digits
        if (fracPart.length() < 2) {
            fracPart = String.format("%-2s", fracPart).replace(' ', '0');
        } else if (fracPart.length() > 2) {
            fracPart = fracPart.substring(0, 2);
        }
        return paddedInt + "." + fracPart;
    }
}
