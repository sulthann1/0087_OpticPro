package com.opticpro.app.ui.common

import org.junit.Test
import org.junit.Assert.assertEquals

class FormattersTest {
    @Test fun ukuran_negatif_memakai_koma() = assertEquals("-2,25", formatUkuran(-2.25))
    @Test fun ukuran_positif_diberi_tanda_plus() = assertEquals("+1,50", formatUkuran(1.5))
    @Test fun ukuran_nol() = assertEquals("0,00", formatUkuran(0.0))
    @Test fun rupiah_memakai_titik_ribuan() = assertEquals("Rp 1.450.000", formatRupiah(1450000))
    @Test fun tanggal_tidak_valid_dikembalikan_apa_adanya() = assertEquals("bukan-tanggal", formatTanggal("bukan-tanggal"))
}