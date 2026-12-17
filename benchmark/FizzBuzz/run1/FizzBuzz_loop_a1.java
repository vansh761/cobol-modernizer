public class FizzBuzz_loop_a1 {
    public static void main(String[] args) throws Exception {
        java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
        String wsLine = reader.readLine();
        if (wsLine == null) {
            return;
        }
        wsLine = wsLine.trim();
        int wsN;
        try {
            wsN = Integer.parseInt(wsLine);
        } catch (NumberFormatException e) {
            // If the input is not a valid integer, exit silently as COBOL would likely raise an error.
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
                // WS-I-DISP PIC Z(2)9, then TRIM removes leading spaces.
                System.out.println(Integer.toString(wsI));
            }
        }
    }
}
