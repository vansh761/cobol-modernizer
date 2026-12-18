import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class DayOfYear_loop_a2 {
    public static void main(String[] args) throws IOException {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }
        String[] parts = line.trim().split("\\s+");
        if (parts.length < 3) {
            System.out.println("INVALID DATE");
            return;
        }

        int year;
        int month;
        int day;
        try {
            year = Integer.parseInt(parts[0]);
            month = Integer.parseInt(parts[1]);
            day = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            System.out.println("INVALID DATE");
            return;
        }

        // Leap year calculation (exactly as COBOL logic)
        boolean isLeap = false;
        if (year % 400 == 0) {
            isLeap = true;
        } else if (year % 100 != 0 && year % 4 == 0) {
            isLeap = true;
        }

        // Month days table (non‑leap year)
        int[] monthDays = {
            31, // Jan
            28, // Feb
            31, // Mar
            30, // Apr
            31, // May
            30, // Jun
            31, // Jul
            31, // Aug
            30, // Sep
            31, // Oct
            30, // Nov
            31  // Dec
        };

        // Validate month
        if (month < 1 || month > 12) {
            System.out.println("INVALID DATE");
            return;
        }

        // Determine limit for the given month
        int limit = monthDays[month - 1];
        if (month == 2 && isLeap) {
            limit += 1;
        }

        // Validate day
        if (day < 1 || day > limit) {
            System.out.println("INVALID DATE");
            return;
        }

        // Compute day of year (WS-DOY)
        int doy = day;
        for (int i = 1; i < month; i++) {
            doy += monthDays[i - 1];
            if (i == 2 && isLeap) {
                doy += 1;
            }
        }

        // Compute days left in year (WS-LEFT)
        int left = (isLeap ? 366 : 365) - doy;

        // Output results with exact COBOL formatting (zero‑padded to 3 digits)
        System.out.println("LEAP=" + (isLeap ? "Y" : "N"));
        System.out.println("DAY-OF-YEAR=" + String.format("%03d", doy));
        System.out.println("DAYS-LEFT=" + String.format("%03d", left));
    }
}
