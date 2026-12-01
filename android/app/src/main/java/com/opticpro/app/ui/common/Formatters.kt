package com.opticpro.app.ui.common

import java.util.Locale

private val ID = Locale.forLanguageTag("id-ID")

// 1450000 -> "Rp 1.450.000"
fun formatRupiah(value: Int): String = "Rp " + String.format(ID, "%,d", value)