import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class FizzBuzz_loop_a1 {
    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = reader.readLine();
        if (wsLine == null) {
            return;
        }
        wsLine = wsLine.trim();
        int wsN;
        try {
            wsN = Integer.parseInt(wsLine);
        } catch (NumberFormatException e) {
            // If input is not a valid integer, exit without output as COBOL would likely raise an error.
            return;
        }
        for (int wsI = 1; wsI <= wsN; wsI++) {
            int wsRem3 = wsI % 3;
            int wsRem5 = wsI % 5;
            if (wsRem3 == 0 && wsRem5 == 0) {
                System.out.println("FizzBuzz");
            } else if (wsRem3 == 0) {
                System.out.println("Fizz");
            } else if (wsRem5 == 0) {
                System.out.println("Buzz");
            } else {
                // WS-I-DISP PIC Z(2)9 trimmed removes leading spaces, so just print the integer.
                System.out.println(Integer.toString(wsI));
            }
        }
    }
}
