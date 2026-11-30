package com.suam.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvTest {

    @Test
    void quotesCommasQuotesAndNewlines() {
        assertEquals("a,\"b,c\",\"say \"\"hi\"\"\"\r\n", Csv.row(List.of("a", "b,c", "say \"hi\"")));
        assertEquals("\"line1\nline2\"\r\n", Csv.row(List.of("line1\nline2")));
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertEquals("\"'=HYPERLINK(\"\"x\"\")\",'+1,'-2,'@SUM(A1)\r\n",
                Csv.row(List.of("=HYPERLINK(\"x\")", "+1", "-2", "@SUM(A1)")));
    }

    @Test
    void numbersAndNullsStayPlain() {
        assertEquals("-5,12.50,\r\n", Csv.row(Arrays.asList(-5, new BigDecimal("12.50"), null)));
    }
}
