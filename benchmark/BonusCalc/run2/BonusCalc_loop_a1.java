import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Scanner;

public class BonusCalc_loop_a1 {
    private static final int DISPLAY_INTEGER_WIDTH = 7; // number of positions before decimal in PIC ZZZZZZ9.99

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String inputLine = "";
        if (scanner.hasNextLine()) {
            inputLine = scanner.nextLine();
        }
        scanner.close();

        String[] parts = inputLine.trim().split("\\s+");
        if (parts.length < 2) {
            // Not enough input; exit silently as COBOL would wait for proper input.
            return;
        }

        String salaryDisplayInput = parts[0];
        String yearsInput = parts[1];

        // Convert edited salary string to numeric value (NUMVAL equivalent)
        BigDecimal wsSalary = new BigDecimal(salaryDisplayInput.replaceAll("[^0-9.-]", "")).setScale(2, RoundingMode.HALF_UP);
        int wsYears = Integer.parseInt(yearsInput);

        // Determine bonus rate
        BigDecimal wsBonusRate = determineBonusRate(wsYears, wsSalary);

        // Compute bonus amount rounded to two decimal places
        BigDecimal wsBonusAmount = wsSalary.multiply(wsBonusRate).setScale(2, RoundingMode.HALF_UP);

        // Compute total pay rounded to two decimal places
        BigDecimal wsTotalPay = wsSalary.add(wsBonusAmount).setScale(2, RoundingMode.HALF_UP);

        // Prepare display strings according to PIC ZZZZZZ9.99
        String wsSalaryDisplay = formatDisplay(wsSalary);
        String wsBonusDisplay = formatDisplay(wsBonusAmount);
        String wsTotalDisplay = formatDisplay(wsTotalPay);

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
        // Ensure value has exactly two decimal places
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        String[] parts = rounded.abs().toPlainString().split("\\.");
        String integerPart = parts[0];
        String decimalPart = parts.length > 1 ? parts[1] : "00";
        if (decimalPart.length() < 2) {
            decimalPart = (decimalPart + "00").substring(0, 2);
        }

        // Pad integer part with spaces to width 7 (leading zeros become spaces)
        String paddedInteger = integerPart;
        if (paddedInteger.length() > DISPLAY_INTEGER_WIDTH) {
            // In case of overflow, keep the full number (COBOL would overflow)
            paddedInteger = integerPart;
        } else {
            paddedInteger = " ".repeat(DISPLAY_INTEGER_WIDTH - integerPart.length()) + integerPart;
        }

        String result = paddedInteger + "." + decimalPart;
        // Ensure total length matches picture (7 + 1 + 2 = 10)
        if (result.length() < 10) {
            result = " ".repeat(10 - result.length()) + result;
        }
        return result;
    }
}
