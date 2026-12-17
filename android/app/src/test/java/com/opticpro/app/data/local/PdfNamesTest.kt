package com.opticpro.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class PdfNamesTest {
    @Test fun nama_kartu_resep() = assertEquals("KartuResep_5_20261110.pdf", PdfNames.kartuResep(5, "2026-11-10"))
    @Test fun nama_nota() = assertEquals("Nota_OPT-20261201-0001.pdf", PdfNames.nota("OPT-20261201-0001"))
}