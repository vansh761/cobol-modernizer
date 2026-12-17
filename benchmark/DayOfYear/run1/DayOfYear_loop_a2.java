import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;

public class DayOfYear_loop_a2 {
    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = br.readLine();
        if (wsLine == null) {
            return;
        }

        // Unstring by spaces into three tokens
        String[] tokens = wsLine.trim().split("\\s+");
        String wsT1 = tokens.length > 0 ? tokens[0] : "";
        String wsT2 = tokens.length > 1 ? tokens[1] : "";
        String wsT3 = tokens.length > 2 ? tokens[2] : "";

        // Move numeric values
        int wsYear = new BigDecimal(wsT1).intValueExact();
        int wsMonth = new BigDecimal(wsT2).intValueExact();
        int wsDay = new BigDecimal(wsT3).intValueExact();

        // Leap year calculations using DIVIDE ... REMAINDER
        BigDecimal yearBD = BigDecimal.valueOf(wsYear);
        int wsR4 = yearBD.remainder(BigDecimal.valueOf(4)).intValueExact();
        int wsR100 = yearBD.remainder(BigDecimal.valueOf(100)).intValueExact();
        int wsR400 = yearBD.remainder(BigDecimal.valueOf(400)).intValueExact();

        char wsLeap = 'N';
        if (wsR400 == 0) {
            wsLeap = 'Y';
        } else {
            if (wsR100 != 0 && wsR4 == 0) {
                wsLeap = 'Y';
            }
        }

        // Validate month
        if (wsMonth < 1 || wsMonth > 12) {
            System.out.println("INVALID DATE");
            return;
        }

        // Month days table (non‑leap year)
        int[] monthDays = {
            31, 28, 31, 30, 31, 30,
            31, 31, 30, 31, 30, 31
        };

        int wsLimit = monthDays[wsMonth - 1];
        if (wsMonth == 2 && wsLeap == 'Y') {
            wsLimit += 1;
        }

        // Validate day
        if (wsDay < 1 || wsDay > wsLimit) {
            System.out.println("INVALID DATE");
            return;
        }

        // Compute day‑of‑year
        int wsDoy = wsDay;
        for (int wsI = 1; wsI < wsMonth; wsI++) {
            wsDoy += monthDays[wsI - 1];
            if (wsI == 2 && wsLeap == 'Y') {
                wsDoy += 1;
            }
        }

        // Compute days left in year
        int wsLeft;
        if (wsLeap == 'Y') {
            wsLeft = 366 - wsDoy;
        } else {
            wsLeft = 365 - wsDoy;
        }

        // Display results with exact PIC formatting
        System.out.println("LEAP=" + wsLeap);
        System.out.println("DAY-OF-YEAR=" + String.format("%03d", wsDoy));
        System.out.println("DAYS-LEFT=" + String.format("%03d", wsLeft));
    }
}
