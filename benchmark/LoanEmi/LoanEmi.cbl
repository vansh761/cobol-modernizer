      * LOANEMI: monthly installment with compound interest. The
      * monthly rate and the growth factor are stored in fields of
      * limited decimal places, so the legacy result depends on that
      * intermediate precision (truncation on store). Zero-rate loans
      * take a separate branch.
      * Input: "principal annual_rate_percent months".
       IDENTIFICATION DIVISION.
       PROGRAM-ID. LOANEMI.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(40).
       01 WS-T1          PIC X(15).
       01 WS-T2          PIC X(15).
       01 WS-T3          PIC X(15).
       01 WS-PRINCIPAL   PIC 9(8)V99.
       01 WS-RATE        PIC 99V99.
       01 WS-MONTHS      PIC 9(3).
       01 WS-R           PIC 9V9(8).
       01 WS-FACTOR      PIC 9(4)V9(8).
       01 WS-EMI         PIC 9(8)V99.
       01 WS-TOTAL       PIC 9(9)V99.
       01 WS-INTEREST    PIC 9(9)V99.
       01 WS-MONEY       PIC ZZZ,ZZZ,ZZ9.99.
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           UNSTRING WS-LINE DELIMITED BY ALL SPACE
               INTO WS-T1 WS-T2 WS-T3
           MOVE FUNCTION NUMVAL(WS-T1) TO WS-PRINCIPAL
           MOVE FUNCTION NUMVAL(WS-T2) TO WS-RATE
           MOVE FUNCTION NUMVAL(WS-T3) TO WS-MONTHS
           IF WS-RATE = 0
               COMPUTE WS-EMI ROUNDED = WS-PRINCIPAL / WS-MONTHS
           ELSE
               COMPUTE WS-R = WS-RATE / 1200
               COMPUTE WS-FACTOR = (1 + WS-R) ** WS-MONTHS
               COMPUTE WS-EMI ROUNDED =
                   WS-PRINCIPAL * WS-R * WS-FACTOR / (WS-FACTOR - 1)
           END-IF
           COMPUTE WS-TOTAL = WS-EMI * WS-MONTHS
           COMPUTE WS-INTEREST = WS-TOTAL - WS-PRINCIPAL
           MOVE WS-EMI TO WS-MONEY
           DISPLAY "EMI=" WS-MONEY
           MOVE WS-TOTAL TO WS-MONEY
           DISPLAY "TOTAL=" WS-MONEY
           MOVE WS-INTEREST TO WS-MONEY
           DISPLAY "INTEREST=" WS-MONEY
           STOP RUN.
