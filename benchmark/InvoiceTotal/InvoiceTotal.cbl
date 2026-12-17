      * INVOICETOTAL: quantity x price with a bulk-discount rule,
      * rounded discount and tax, and currency-edited output with a
      * floating dollar sign and thousands separators.
      * Input: "qty unit_price discount_pct tax_pct".
       IDENTIFICATION DIVISION.
       PROGRAM-ID. INVOICETOTAL.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(60).
       01 WS-T1          PIC X(15).
       01 WS-T2          PIC X(15).
       01 WS-T3          PIC X(15).
       01 WS-T4          PIC X(15).
       01 WS-QTY         PIC 9(4).
       01 WS-PRICE       PIC 9(5)V99.
       01 WS-DISC-PCT    PIC 9(3)V99.
       01 WS-TAX-PCT     PIC 9(3)V99.
       01 WS-SUBTOTAL    PIC 9(7)V99.
       01 WS-DISCOUNT    PIC 9(7)V99.
       01 WS-TAXABLE     PIC 9(7)V99.
       01 WS-TAX         PIC 9(7)V99.
       01 WS-TOTAL       PIC 9(7)V99.
       01 WS-MONEY       PIC $$$,$$$,$$9.99.
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           UNSTRING WS-LINE DELIMITED BY ALL SPACE
               INTO WS-T1 WS-T2 WS-T3 WS-T4
           MOVE FUNCTION NUMVAL(WS-T1) TO WS-QTY
           MOVE FUNCTION NUMVAL(WS-T2) TO WS-PRICE
           MOVE FUNCTION NUMVAL(WS-T3) TO WS-DISC-PCT
           MOVE FUNCTION NUMVAL(WS-T4) TO WS-TAX-PCT
           IF WS-QTY >= 100
               ADD 5 TO WS-DISC-PCT
           END-IF
           COMPUTE WS-SUBTOTAL = WS-QTY * WS-PRICE
           COMPUTE WS-DISCOUNT ROUNDED = WS-SUBTOTAL * WS-DISC-PCT / 100
           COMPUTE WS-TAXABLE = WS-SUBTOTAL - WS-DISCOUNT
           COMPUTE WS-TAX ROUNDED = WS-TAXABLE * WS-TAX-PCT / 100
           COMPUTE WS-TOTAL = WS-TAXABLE + WS-TAX
           MOVE WS-SUBTOTAL TO WS-MONEY
           DISPLAY "SUBTOTAL=" WS-MONEY
           MOVE WS-DISCOUNT TO WS-MONEY
           DISPLAY "DISCOUNT=" WS-MONEY
           MOVE WS-TAX TO WS-MONEY
           DISPLAY "TAX=" WS-MONEY
           MOVE WS-TOTAL TO WS-MONEY
           DISPLAY "TOTAL=" WS-MONEY
           STOP RUN.
