import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class StringTools_loop_a2 {
    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String rawInput = reader.readLine();
        if (rawInput == null) {
            rawInput = "";
        }
        // Truncate to 40 characters as COBOL field size
        if (rawInput.length() > 40) {
            rawInput = rawInput.substring(0, 40);
        }
        // WS-LINE: left-justified, space padded to length 40
        String wsLine = String.format("%-40s", rawInput);
        // WS-TEXT = TRIM(WS-LINE)
        String wsText = wsLine.trim();
        // WS-LEN = LENGTH(TRIM(WS-LINE))
        int wsLen = wsText.length();
        // WS-UPPER = UPPER-CASE(WS-TEXT)
        String wsUpper = wsText.toUpperCase();
        // WS-REV = REVERSE(TRIM(WS-LINE))
        String wsRev = new StringBuilder(wsText).reverse().toString();
        // WS-VOWELS tally
        int wsVowels = 0;
        for (int i = 0; i < wsUpper.length(); i++) {
            char c = wsUpper.charAt(i);
            if (c == 'A' || c == 'E' || c == 'I' || c == 'O' || c == 'U') {
                wsVowels++;
            }
        }
        // WS-DASHED = WS-TEXT (move, then pad to 40)
        String wsDashed = String.format("%-40s", wsText);
        // INSPECT WS-DASHED(1:WS-LEN) REPLACING ALL " " BY "-"
        if (wsLen > 0) {
            String firstPart = wsDashed.substring(0, wsLen).replace(' ', '-');
            wsDashed = firstPart + wsDashed.substring(wsLen);
        }
        // DISPLAY outputs (trim where specified) with proper numeric formatting
        System.out.println("UPPER=" + wsUpper.trim());
        System.out.println("REVERSED=" + wsRev.trim());
        System.out.println("LENGTH=" + String.format("%02d", wsLen));
        System.out.println("VOWELS=" + String.format("%02d", wsVowels));
        System.out.println("DASHED=" + wsDashed.trim());
    }
}
