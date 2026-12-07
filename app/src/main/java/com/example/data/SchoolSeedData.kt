package com.example.data

object SchoolSeedData {

    private val clusters = listOf(
        "North Cluster" to "வடக்கு குறுவளம்",
        "South Cluster" to "தெற்கு குறுவளம்",
        "East Cluster" to "கிழக்கு குறுவளம்",
        "West Cluster" to "மேற்கு குறுவளம்",
        "Central Cluster" to "மையக் குறுவளம்"
    )

    private val localities = listOf(
        "Anna Nagar" to "அண்ணா நகர்",
        "Gandhi Road" to "காந்தி சாலை",
        "Bharathi Puram" to "பாரதிபுரம்",
        "Kamaraj Nagar" to "காமராஜ் நகர்",
        "Thiruvalluvar Colony" to "திருவள்ளுவர் காலனி",
        "Periyar Street" to "பெரியார் தெரு",
        "Marudham Village" to "மருதம் கிராமம்",
        "Kurinji Colony" to "குறிஞ்சி காலனி",
        "Mullai Nagar" to "முல்லை நகர்",
        "Neithal East" to "நெய்தல் கிழக்கு",
        "Kaveri Bank" to "காவிரி கரை",
        "Vaigai Puram" to "வைகைபுரம்",
        "Tamirabarani West" to "தாமிரபரணி மேற்கு",
        "Palar Junction" to "பாலாறு சந்திப்பு",
        "Vellalar Street" to "வேளாளர் தெரு",
        "Sengunthar Nagar" to "செங்குந்தர் நகர்",
        "Cholan Puram" to "சோழன்புரம்",
        "Pandian Nagar" to "பாண்டியன் நகர்",
        "Cheran Colony" to "சேரன் காலனி",
        "Pallavan Road" to "பல்லவன் சாலை"
    )

    private val schoolTypes = listOf(
        Triple("PUPS", "PUPS", "ஊராட்சி ஒன்றிய தொடக்கப்பள்ளி"),
        Triple("PUPS", "PUPS", "ஊராட்சி ஒன்றிய தொடக்கப்பள்ளி"),
        Triple("PUMS", "PUMS", "ஊராட்சி ஒன்றிய நடுநிலைப்பள்ளி"),
        Triple("GHS", "GHS", "அரசு உயர்நிலைப்பள்ளி"),
        Triple("GHSS", "GHSS", "அரசு மேல்நிலைப்பள்ளி")
    )

    private val hmNames = listOf(
        "K. Selvi", "M. Murugan", "S. Anitha", "R. Karthikeyan", "P. Lakshmi",
        "V. Senthil", "T. Revathi", "N. Balasubramanian", "A. Meenakshi", "G. Prakash",
        "D. Kavitha", "B. Subramani", "L. Gayathri", "C. Natarajan", "E. Saranya",
        "J. Rajeshwari", "H. Aravind", "K. Sundar", "M. Deepa", "S. Venkatesh"
    )

    data class SchoolSeed(
        val schoolCode: String,
        val permanentSchoolNo: String,
        val udiseCode: String,
        val schoolName: String,
        val schoolNameTa: String,
        val clusterName: String,
        val beoZone: String,
        val schoolType: String,
        val headmasterName: String,
        val studentCount: Long,
        val teacherCount: Long
    )

    /**
     * Generates 100 schools cleanly split across 2 BEO zones:
     * - Schools 1..50  -> BEO_1 (Permanent School Numbers TN-B1-001 .. TN-B1-050)
     * - Schools 51..100 -> BEO_2 (Permanent School Numbers TN-B2-051 .. TN-B2-100)
     */
    fun generate100Schools(): List<SchoolSeed> {
        return (1..100).map { index ->
            val zone = if (index <= 50) "BEO_1" else "BEO_2"
            val zoneTag = if (index <= 50) "B1" else "B2"
            val code = "SCH%03d".format(index)
            val permanentNo = "TN-$zoneTag-%03d".format(index)
            val udise = "330101%05d".format(10000 + index)
            val clusterPair = clusters[(index - 1) / 20]
            val localityPair = localities[(index - 1) % localities.size]
            val typeTriple = schoolTypes[(index - 1) % schoolTypes.size]
            val sectorSuffix = when ((index - 1) / 20) {
                0 -> "North"
                1 -> "South"
                2 -> "East"
                3 -> "West"
                else -> "Central"
            }
            val sectorSuffixTa = when ((index - 1) / 20) {
                0 -> "வடக்கு"
                1 -> "தெற்கு"
                2 -> "கிழக்கு"
                3 -> "மேற்கு"
                else -> "மையம்"
            }
            val schoolNameEn = "${typeTriple.second} ${localityPair.first} ($sectorSuffix)"
            val schoolNameTa = "${typeTriple.third}, ${localityPair.second} ($sectorSuffixTa)"
            val baseStudents = when (typeTriple.first) {
                "PUPS" -> 85L + (index % 70)
                "PUMS" -> 165L + (index % 110)
                "GHS" -> 310L + (index % 180)
                else -> 540L + (index % 260)
            }
            val baseTeachers = when (typeTriple.first) {
                "PUPS" -> 4L + (index % 4)
                "PUMS" -> 7L + (index % 6)
                "GHS" -> 14L + (index % 8)
                else -> 24L + (index % 12)
            }
            SchoolSeed(
                schoolCode = code,
                permanentSchoolNo = permanentNo,
                udiseCode = udise,
                schoolName = schoolNameEn,
                schoolNameTa = schoolNameTa,
                clusterName = clusterPair.first,
                beoZone = zone,
                schoolType = typeTriple.first,
                headmasterName = hmNames[(index - 1) % hmNames.size],
                studentCount = baseStudents,
                teacherCount = baseTeachers
            )
        }
    }
}
