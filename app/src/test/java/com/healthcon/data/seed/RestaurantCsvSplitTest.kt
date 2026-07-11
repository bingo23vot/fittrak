package com.healthcon.data.seed

import org.junit.Assert.assertEquals
import org.junit.Test

class RestaurantCsvSplitTest {

    private fun split(line: String) = RestaurantSeedIngester.splitRfc4180Row(line)

    @Test
    fun unquoted_row_splits_on_comma_like_naive_splitter() {
        val cols = split("1,Plain Dosa,South Indian Tiffin,120 g,130,26,3.5,1.5,1.2,Folate 28 µg,Iron 0.8 mg,dosa|sada dosa")
        assertEquals(12, cols.size)
        assertEquals("1", cols[0])
        assertEquals("Plain Dosa", cols[1])
        assertEquals("dosa|sada dosa", cols[11])
    }

    @Test
    fun quoted_field_with_embedded_comma_is_kept_intact() {
        // Real example from the 1100-row CSV — naive split(',') would yield 13 fields here.
        val line = "1002,\"Tea (milk, no sugar)\",Beverage Tea,150 ml,38,3,2.2,1.8,0,Vit B2 0.1 mg,Calcium 80 mg; Potassium 90 mg,tea no sugar|unsweetened tea"
        val cols = split(line)
        assertEquals(12, cols.size)
        assertEquals("1002", cols[0])
        assertEquals("Tea (milk, no sugar)", cols[1])
        assertEquals("Beverage Tea", cols[2])
    }

    @Test
    fun doubled_quote_inside_quoted_field_yields_single_quote() {
        // RFC-4180 escape: "" inside a quoted field is a literal ".
        val cols = split("9,\"He said \"\"hi\"\" today\",Cat,100 g,50,1,1,1,1,,,a|b")
        assertEquals(12, cols.size)
        assertEquals("He said \"hi\" today", cols[1])
    }

    @Test
    fun empty_fields_are_preserved() {
        // Trailing empty vitamins/minerals columns must still produce 12 slots.
        val cols = split("1,X,Cat,100 g,50,1,1,1,1,,,a")
        assertEquals(12, cols.size)
        assertEquals("", cols[9])
        assertEquals("", cols[10])
    }
}
