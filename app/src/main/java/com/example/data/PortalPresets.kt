package com.example.data

enum class PresetType { PHOTO, SIGNATURE }

enum class OutputFormat(val extension: String, val mimeType: String, val label: String) {
    JPG("jpg", "image/jpeg", "JPG"),
    PNG("png", "image/png", "PNG"),
    PDF("pdf", "application/pdf", "PDF"),
}

enum class DimensionUnit(val label: String) {
    PX("px"),
    CM("cm"),
    MM("mm");

    fun toPixels(value: Double, dpi: Double = 300.0): Int {
        val raw = when (this) {
            PX -> value
            CM -> (value / 2.54) * dpi
            MM -> (value / 25.4) * dpi
        }
        return raw.toInt().coerceAtLeast(16)
    }

    fun fromPixels(px: Int, dpi: Double = 300.0): Double = when (this) {
        PX -> px.toDouble()
        CM -> (px / dpi) * 2.54
        MM -> (px / dpi) * 25.4
    }
}

data class PortalPreset(
    val id: String,
    val portalName: String,
    val portalNameMr: String,
    val portalNameHi: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val subtitleHi: String,
    val type: PresetType,
    val widthPx: Int,
    val heightPx: Int,
    val minKb: Int,
    val maxKb: Int,
    val targetKb: Int,
    val isUnderOnly: Boolean = false,
    val format: OutputFormat = OutputFormat.JPG,
    val keywords: String = "",
    val badgeTag: String = "",
) {
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()

    fun displayName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> portalName
        AppLanguage.MARATHI -> portalNameMr
        AppLanguage.HINDI -> portalNameHi
    }

    fun displaySubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> subtitleEn
        AppLanguage.MARATHI -> subtitleMr
        AppLanguage.HINDI -> subtitleHi
    }

    fun sizeSpecLabel(lang: AppLanguage): String = if (isUnderOnly) {
        when (lang) {
            AppLanguage.ENGLISH -> "< $maxKb KB"
            AppLanguage.MARATHI -> "$maxKb KB खाली"
            AppLanguage.HINDI -> "< $maxKb KB"
        }
    } else {
        "$minKb–$maxKb KB"
    }

    fun dimensionLabel(): String = "${widthPx}×${heightPx} px"
}

object PortalPresetsCatalog {
    val all: List<PortalPreset> = listOf(
        // MahaDBT / Aaple Sarkar
        PortalPreset(
            id = "mahadbt_photo",
            portalName = "MahaDBT / Aaple Sarkar",
            portalNameMr = "महाडीबीटी / आपले सरकार",
            portalNameHi = "महाडीबीटी / आपले सरकार",
            subtitleEn = "Passport Photo • Scholarship & e-Seva",
            subtitleMr = "पासपोर्ट फोटो • शिष्यवृत्ती व ई-सेवा",
            subtitleHi = "पासपोर्ट फोटो • छात्रवृत्ति व ई-सेवा",
            type = PresetType.PHOTO,
            widthPx = 160,
            heightPx = 200,
            minKb = 5,
            maxKb = 20,
            targetKb = 14,
            keywords = "mahadbt aaple sarkar maharashtra scholarship caste domicile income e-seva",
            badgeTag = "MH",
        ),
        PortalPreset(
            id = "mahadbt_sig",
            portalName = "MahaDBT / Aaple Sarkar",
            portalNameMr = "महाडीबीटी / आपले सरकार",
            portalNameHi = "महाडीबीटी / आपले सरकार",
            subtitleEn = "Signature • Scholarship & e-Seva",
            subtitleMr = "सही • शिष्यवृत्ती व ई-सेवा",
            subtitleHi = "हस्ताक्षर • छात्रवृत्ति व ई-सेवा",
            type = PresetType.SIGNATURE,
            widthPx = 256,
            heightPx = 64,
            minKb = 5,
            maxKb = 20,
            targetKb = 13,
            keywords = "mahadbt aaple sarkar signature sign maharashtra scholarship",
            badgeTag = "MH",
        ),

        // Parivahan / Sarathi (RTO)
        PortalPreset(
            id = "parivahan_photo",
            portalName = "Parivahan / Sarathi (RTO)",
            portalNameMr = "परिवहन / सारथी (RTO)",
            portalNameHi = "परिवहन / सारथी (RTO)",
            subtitleEn = "Applicant Photo • Driving Licence",
            subtitleMr = "अर्जदार फोटो • ड्रायव्हिंग लायसन्स",
            subtitleHi = "आवेदक फोटो • ड्राइविंग लाइसेंस",
            type = PresetType.PHOTO,
            widthPx = 200,
            heightPx = 230,
            minKb = 10,
            maxKb = 20,
            targetKb = 15,
            keywords = "parivahan sarathi rto dl driving licence learner",
            badgeTag = "RTO",
        ),
        PortalPreset(
            id = "parivahan_sig",
            portalName = "Parivahan / Sarathi (RTO)",
            portalNameMr = "परिवहन / सारथी (RTO)",
            portalNameHi = "परिवहन / सारथी (RTO)",
            subtitleEn = "Signature • Driving Licence",
            subtitleMr = "सही • ड्रायव्हिंग लायसन्स",
            subtitleHi = "हस्ताक्षर • ड्राइविंग लाइसेंस",
            type = PresetType.SIGNATURE,
            widthPx = 140,
            heightPx = 60,
            minKb = 10,
            maxKb = 20,
            targetKb = 14,
            keywords = "parivahan sarathi rto signature sign driving licence",
            badgeTag = "RTO",
        ),

        // MPSC / Police Bharti
        PortalPreset(
            id = "mpsc_photo",
            portalName = "MPSC / Police Bharti",
            portalNameMr = "MPSC / पोलीस भरती",
            portalNameHi = "MPSC / पुलिस भर्ती",
            subtitleEn = "Candidate Photo • State Exams",
            subtitleMr = "उमेदवार फोटो • राज्य परीक्षा",
            subtitleHi = "उम्मीदवार फोटो • राज्य परीक्षा",
            type = PresetType.PHOTO,
            widthPx = 200,
            heightPx = 230,
            minKb = 20,
            maxKb = 50,
            targetKb = 34,
            keywords = "mpsc police bharti talathi saral seva maharashtra exam",
            badgeTag = "EXAM",
        ),
        PortalPreset(
            id = "mpsc_sig",
            portalName = "MPSC / Police Bharti",
            portalNameMr = "MPSC / पोलीस भरती",
            portalNameHi = "MPSC / पुलिस भर्ती",
            subtitleEn = "Signature • State Exams",
            subtitleMr = "सही • राज्य परीक्षा",
            subtitleHi = "हस्ताक्षर • राज्य परीक्षा",
            type = PresetType.SIGNATURE,
            widthPx = 140,
            heightPx = 60,
            minKb = 10,
            maxKb = 20,
            targetKb = 14,
            keywords = "mpsc police bharti talathi signature sign exam",
            badgeTag = "EXAM",
        ),

        // SSC / IBPS / Railway
        PortalPreset(
            id = "ssc_photo",
            portalName = "SSC / IBPS / Railway",
            portalNameMr = "SSC / IBPS / रेल्वे",
            portalNameHi = "SSC / IBPS / रेलवे",
            subtitleEn = "Candidate Photo • Central Exams",
            subtitleMr = "उमेदवार फोटो • केंद्रीय परीक्षा",
            subtitleHi = "उम्मीदवार फोटो • केंद्रीय परीक्षा",
            type = PresetType.PHOTO,
            widthPx = 200,
            heightPx = 230,
            minKb = 20,
            maxKb = 50,
            targetKb = 34,
            keywords = "ssc cgl chsl gd ibps bank sbi rrb railway ntpc",
            badgeTag = "GOV",
        ),
        PortalPreset(
            id = "ssc_sig",
            portalName = "SSC / IBPS / Railway",
            portalNameMr = "SSC / IBPS / रेल्वे",
            portalNameHi = "SSC / IBPS / रेलवे",
            subtitleEn = "Signature • Central Exams",
            subtitleMr = "सही • केंद्रीय परीक्षा",
            subtitleHi = "हस्ताक्षर • केंद्रीय परीक्षा",
            type = PresetType.SIGNATURE,
            widthPx = 140,
            heightPx = 60,
            minKb = 10,
            maxKb = 20,
            targetKb = 14,
            keywords = "ssc ibps bank rrb railway signature sign",
            badgeTag = "GOV",
        ),

        // PAN Card (NSDL / UTIITSL)
        PortalPreset(
            id = "pan_photo",
            portalName = "PAN Card (NSDL / UTIITSL)",
            portalNameMr = "पॅन कार्ड (NSDL / UTIITSL)",
            portalNameHi = "पैन कार्ड (NSDL / UTIITSL)",
            subtitleEn = "Square Photo • 213×213 px",
            subtitleMr = "चौरस फोटो • 213×213 px",
            subtitleHi = "चौकोर फोटो • 213×213 px",
            type = PresetType.PHOTO,
            widthPx = 213,
            heightPx = 213,
            minKb = 5,
            maxKb = 30,
            targetKb = 22,
            isUnderOnly = true,
            keywords = "pan card nsdl uti utiitsl protean photo",
            badgeTag = "PAN",
        ),
        PortalPreset(
            id = "pan_sig",
            portalName = "PAN Card (NSDL / UTIITSL)",
            portalNameMr = "पॅन कार्ड (NSDL / UTIITSL)",
            portalNameHi = "पैन कार्ड (NSDL / UTIITSL)",
            subtitleEn = "Wide Signature • 400×200 px",
            subtitleMr = "सही • 400×200 px",
            subtitleHi = "हस्ताक्षर • 400×200 px",
            type = PresetType.SIGNATURE,
            widthPx = 400,
            heightPx = 200,
            minKb = 5,
            maxKb = 60,
            targetKb = 40,
            isUnderOnly = true,
            keywords = "pan card nsdl uti utiitsl protean signature sign",
            badgeTag = "PAN",
        ),
    )

    val signaturePresets: List<PortalPreset>
        get() = all.filter { it.type == PresetType.SIGNATURE }
}
