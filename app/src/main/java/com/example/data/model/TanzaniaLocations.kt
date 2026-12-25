package com.example.data.model

/**
 * Complete directory of all 31 regions of Tanzania (26 Mainland + 5 Zanzibar)
 * and their administrative districts.
 */
object TanzaniaLocations {
    val regionsWithDistricts: Map<String, List<String>> = linkedMapOf(
        "Arusha" to listOf("Arusha City", "Arusha DC", "Karatu", "Longido", "Meru", "Monduli", "Ngorongoro"),
        "Dar es Salaam" to listOf("Ilala", "Kigamboni", "Kinondoni", "Temeke", "Ubungo"),
        "Dodoma" to listOf("Bahi", "Chamwino", "Chemba", "Dodoma City", "Kondoa", "Kondoa Town", "Kongwa", "Mpwapwa"),
        "Geita" to listOf("Bukombe", "Chato", "Geita DC", "Geita Town", "Mbogwe", "Nyang'hwale"),
        "Iringa" to listOf("Iringa DC", "Iringa Municipal", "Kilolo", "Mafinga Town", "Mufindi"),
        "Kagera" to listOf("Biharamulo", "Bukoba DC", "Bukoba Municipal", "Karagwe", "Kyerwa", "Missenyi", "Muleba", "Ngara"),
        "Katavi" to listOf("Mlele", "Mpanda DC", "Mpanda Municipal", "Mpimbwe", "Nsimbo", "Tanganyika"),
        "Kigoma" to listOf("Buhigwe", "Kakonko", "Kasulu DC", "Kasulu Town", "Kibondo", "Kigoma DC", "Kigoma Ujiji", "Uvinza"),
        "Kilimanjaro" to listOf("Hai", "Moshi DC", "Moshi Municipal", "Mwanga", "Rombo", "Same", "Siha"),
        "Lindi" to listOf("Kilwa", "Lindi Municipal", "Liwale", "Mtama", "Nachingwea", "Ruangwa"),
        "Manyara" to listOf("Babati DC", "Babati Town", "Hanang", "Kiteto", "Mbulu DC", "Mbulu Town", "Simanjiro"),
        "Mara" to listOf("Bunda DC", "Bunda Town", "Butiama", "Musoma DC", "Musoma Municipal", "Rorya", "Serengeti", "Tarime DC", "Tarime Town"),
        "Mbeya" to listOf("Busokelo", "Chunya", "Kyela", "Mbarali", "Mbeya City", "Mbeya DC", "Rungwe"),
        "Morogoro" to listOf("Gairo", "Ifakara Town", "Kilombero", "Kilosa", "Malinyi", "Mlimba", "Morogoro DC", "Morogoro Municipal", "Mvomero", "Ulanga"),
        "Mtwara" to listOf("Masasi DC", "Masasi Town", "Mtwara DC", "Mtwara Mikindani", "Nanyamba Town", "Nanyumbu", "Newala DC", "Newala Town", "Tandahimba"),
        "Mwanza" to listOf("Buchosa", "Ilemela", "Kwimba", "Magu", "Misungwi", "Nyamagana", "Sengerema", "Ukerewe"),
        "Njombe" to listOf("Ludewa", "Makambako Town", "Makete", "Njombe DC", "Njombe Town", "Wanging'ombe"),
        "Pwani" to listOf("Bagamoyo", "Chalinze", "Kibaha DC", "Kibaha Town", "Kibiti", "Kisarawe", "Mafia", "Mkuranga", "Rufiji"),
        "Rukwa" to listOf("Kalambo", "Nkasi", "Sumbawanga DC", "Sumbawanga Municipal"),
        "Ruvuma" to listOf("Madaba", "Mbinga DC", "Mbinga Town", "Namtumbo", "Nyasa", "Songea DC", "Songea Municipal", "Tunduru"),
        "Shinyanga" to listOf("Kahama Municipal", "Kishapu", "Msalala", "Shinyanga DC", "Shinyanga Municipal", "Ushetu"),
        "Simiyu" to listOf("Bariadi DC", "Bariadi Town", "Busega", "Itilima", "Maswa", "Meatu"),
        "Singida" to listOf("Ikungi", "Iramba", "Itigi", "Manyoni", "Mkalama", "Singida DC", "Singida Municipal"),
        "Songwe" to listOf("Ileje", "Mbozi", "Momba", "Songwe DC", "Tunduma Town"),
        "Tabora" to listOf("Igunga", "Kaliua", "Nzega DC", "Nzega Town", "Sikonge", "Tabora Municipal", "Urambo", "Uyui"),
        "Tanga" to listOf("Bumbuli", "Handeni DC", "Handeni Town", "Kilindi", "Korogwe DC", "Korogwe Town", "Lushoto", "Mkinga", "Muheza", "Pangani", "Tanga City"),
        "Kaskazini Pemba" to listOf("Micheweni", "Wete"),
        "Kusini Pemba" to listOf("Chake Chake", "Mkoani"),
        "Kaskazini Unguja" to listOf("Kaskazini A", "Kaskazini B"),
        "Kusini Unguja" to listOf("Kati", "Kusini"),
        "Mjini Magharibi" to listOf("Magharibi A", "Magharibi B", "Mjini")
    )

    val regions: List<String> = regionsWithDistricts.keys.toList()

    fun districtsFor(region: String): List<String> =
        regionsWithDistricts[region] ?: emptyList()

    fun defaultRegion(): String = "Dar es Salaam"
    fun defaultDistrict(region: String): String =
        districtsFor(region).firstOrNull() ?: "Ilala"
}
