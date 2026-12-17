      * PACKEDCALC: packed-decimal (COMP-3) arithmetic with explicit
      * ON SIZE ERROR handling, rounded multiply/divide, and a
      * floating-minus edited picture for signed results.
      * Input: "a b" (signed decimals, e.g. -123.45 67.8).
       IDENTIFICATION DIVISION.
       PROGRAM-ID. PACKEDCALC.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(40).
       01 WS-T1          PIC X(15).
       01 WS-T2          PIC X(15).
       01 WS-A           PIC S9(5)V99 COMP-3.
       01 WS-B           PIC S9(5)V99 COMP-3.
       01 WS-RES         PIC S9(5)V99 COMP-3.
       01 WS-OUT         PIC ---,--9.99.
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           UNSTRING WS-LINE DELIMITED BY ALL SPACE
               INTO WS-T1 WS-T2
           COMPUTE WS-A = FUNCTION NUMVAL(WS-T1)
           COMPUTE WS-B = FUNCTION NUMVAL(WS-T2)
           COMPUTE WS-RES = WS-A + WS-B
               ON SIZE ERROR
                   DISPLAY "SUM=OVERFLOW"
               NOT ON SIZE ERROR
                   MOVE WS-RES TO WS-OUT
                   DISPLAY "SUM=" WS-OUT
           END-COMPUTE
           COMPUTE WS-RES = WS-A - WS-B
               ON SIZE ERROR
                   DISPLAY "DIFF=OVERFLOW"
               NOT ON SIZE ERROR
                   MOVE WS-RES TO WS-OUT
                   DISPLAY "DIFF=" WS-OUT
           END-COMPUTE
           COMPUTE WS-RES ROUNDED = WS-A * WS-B
               ON SIZE ERROR
                   DISPLAY "PROD=OVERFLOW"
               NOT ON SIZE ERROR
                   MOVE WS-RES TO WS-OUT
                   DISPLAY "PROD=" WS-OUT
           END-COMPUTE
           COMPUTE WS-RES ROUNDED = WS-A / WS-B
               ON SIZE ERROR
                   DISPLAY "QUOT=OVERFLOW"
               NOT ON SIZE ERROR
                   MOVE WS-RES TO WS-OUT
                   DISPLAY "QUOT=" WS-OUT
           END-COMPUTE
           STOP RUN.
