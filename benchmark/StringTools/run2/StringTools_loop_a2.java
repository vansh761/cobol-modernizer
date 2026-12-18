import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class StringTools_loop_a2 {
    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String inputLine = reader.readLine();
        if (inputLine == null) {
            inputLine = "";
        }
        // Simulate COBOL fixed length PIC X(40) truncation
        if (inputLine.length() > 40) {
            inputLine = inputLine.substring(0, 40);
        }

        // WS-LINE equivalent
        String wsLine = inputLine;

        // MOVE FUNCTION TRIM(WS-LINE) TO WS-TEXT
        String wsText = wsLine.trim();

        // MOVE FUNCTION LENGTH(FUNCTION TRIM(WS-LINE)) TO WS-LEN
        int wsLen = wsText.length(); // PIC 99

        // MOVE FUNCTION UPPER-CASE(WS-TEXT) TO WS-UPPER
        String wsUpper = wsText.toUpperCase();

        // MOVE FUNCTION REVERSE(FUNCTION TRIM(WS-LINE)) TO WS-REV
        String wsRev = new StringBuilder(wsText).reverse().toString();

        // MOVE 0 TO WS-VOWELS
        int wsVowels = 0;

        // INSPECT WS-UPPER TALLYING WS-VOWELS
        // FOR ALL "A" ALL "E" ALL "I" ALL "O" ALL "U"
        for (int i = 0; i < wsUpper.length(); i++) {
            char c = wsUpper.charAt(i);
            if (c == 'A' || c == 'E' || c == 'I' || c == 'O' || c == 'U') {
                wsVowels++;
            }
        }

        // MOVE WS-TEXT TO WS-DASHED
        String wsDashed = wsText;

        // INSPECT WS-DASHED(1:WS-LEN) REPLACING ALL " " BY "-"
        // Since wsDashed length equals wsLen, replace spaces in the whole string
        wsDashed = wsDashed.replace(' ', '-');

        // DISPLAY statements with proper PIC formatting
        System.out.println("UPPER=" + wsUpper.trim());
        System.out.println("REVERSED=" + wsRev.trim());
        System.out.println("LENGTH=" + String.format("%02d", wsLen));
        System.out.println("VOWELS=" + String.format("%02d", wsVowels));
        System.out.println("DASHED=" + wsDashed.trim());
    }
}
