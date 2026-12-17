      * FIZZBUZZ: loop with PERFORM VARYING, DIVIDE ... REMAINDER and
      * EVALUATE. Numbers are shown without leading zeros (edited
      * picture + TRIM). Input: one integer N (1-999).
       IDENTIFICATION DIVISION.
       PROGRAM-ID. FIZZBUZZ.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(20).
       01 WS-N           PIC 9(3).
       01 WS-I           PIC 9(3).
       01 WS-I-DISP      PIC Z(2)9.
       01 WS-REM3        PIC 9.
       01 WS-REM5        PIC 9.
       01 WS-QUOT        PIC 9(3).
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           MOVE FUNCTION NUMVAL(WS-LINE) TO WS-N
           PERFORM VARYING WS-I FROM 1 BY 1 UNTIL WS-I > WS-N
               DIVIDE WS-I BY 3 GIVING WS-QUOT REMAINDER WS-REM3
               DIVIDE WS-I BY 5 GIVING WS-QUOT REMAINDER WS-REM5
               EVALUATE TRUE
                   WHEN WS-REM3 = 0 AND WS-REM5 = 0
                       DISPLAY "FizzBuzz"
                   WHEN WS-REM3 = 0
                       DISPLAY "Fizz"
                   WHEN WS-REM5 = 0
                       DISPLAY "Buzz"
                   WHEN OTHER
                       MOVE WS-I TO WS-I-DISP
                       DISPLAY FUNCTION TRIM(WS-I-DISP)
               END-EVALUATE
           END-PERFORM
           STOP RUN.
