import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class DayOfYear_loop_a2 {
    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = reader.readLine();
        if (wsLine == null) {
            return;
        }

        // Unstring by spaces into three tokens
        String[] parts = wsLine.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "";
        String wsT2 = parts.length > 1 ? parts[1] : "";
        String wsT3 = parts.length > 2 ? parts[2] : "";

        int wsYear = 0;
        int wsMonth = 0;
        int wsDay = 0;
        try {
            wsYear = Integer.parseInt(wsT1);
            wsMonth = Integer.parseInt(wsT2);
            wsDay = Integer.parseInt(wsT3);
        } catch (NumberFormatException e) {
            System.out.println("INVALID DATE");
            return;
        }

        // Leap year calculation
        int wsR4 = wsYear % 4;
        int wsR100 = wsYear % 100;
        int wsR400 = wsYear % 400;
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

        // Month days table (non‑leap year) derived from COBOL literal "312831303130313130313031"
        int[] monthDays = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};

        int wsLimit = monthDays[wsMonth - 1];
        if (wsMonth == 2 && wsLeap == 'Y') {
            wsLimit += 1;
        }

        // Validate day
        if (wsDay < 1 || wsDay > wsLimit) {
            System.out.println("INVALID DATE");
            return;
        }

        // Compute day of year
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

        // Output results with exact COBOL picture formatting (3 digits, zero‑padded)
        System.out.println("LEAP=" + wsLeap);
        System.out.println("DAY-OF-YEAR=" + String.format("%03d", wsDoy));
        System.out.println("DAYS-LEFT=" + String.format("%03d", wsLeft));
    }
}
