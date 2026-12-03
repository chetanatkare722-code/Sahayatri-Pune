package com.example.data

import com.example.model.AppLanguage
import com.example.model.LineOperationalStatus
import com.example.model.LineStatusInfo
import com.example.model.MetroLine

data class SampleQueryPill(
    val label: String,
    val query: String,
    val language: AppLanguage
)

data class StationChoice(
    val name: String,
    val lineTag: String,
    val isClosedUpcoming: Boolean = false
)

object PuneMetroKnowledgeBase {

    val activePinkLineStations = listOf(
        "Maan",
        "Hinjawadi Phase III",
        "Hinjawadi Phase II Circle II",
        "Hinjawadi Phase II Circle I",
        "Padmabhushan Chowk",
        "Shree Shiv Chhatrapati Shivaji Maharaj Chowk (Hinjawadi)",
        "Hinjawadi Phase I",
        "Wakad Chowk",
        "Shree Shiv Chhatrapati Sports Complex (Mahalunge)",
        "MITCON Balewadi",
        "R K Laxman Museum (Balewadi)",
        "Aundh",
        "Sakal Nagar",
        "Savitribai Phule Pune University",
        "Agriculture College",
        "District Court"
    )

    val closedPinkLineStations = listOf(
        "Balewadi High Street",
        "Balewadi Phata",
        "Baner Gaon",
        "Baner-Pashan Link Road",
        "Bhosale Nagar (RBI)",
        "Shivajinagar (Line 3)"
    )

    val purpleLineStations = listOf(
        "PCMC",
        "Sant Tukaram Nagar",
        "Bhosari (Nashik Phata)",
        "Kasarwadi",
        "Phugewadi",
        "Dapodi",
        "Bopodi",
        "Khadki",
        "Range Hill",
        "Shivajinagar (Purple)",
        "District Court",
        "Kasba Peth",
        "Mandai",
        "Swargate"
    )

    val aquaLineStations = listOf(
        "Vanaz",
        "Anand Nagar",
        "Ideal Colony",
        "Nal Stop",
        "Garware College",
        "Deccan Gymkhana",
        "Chhatrapati Sambhaji Udyan",
        "PMC",
        "District Court",
        "Mangalwar Peth",
        "Pune Railway Station",
        "Ruby Hall Clinic",
        "Bund Garden",
        "Yerwada",
        "Kalyani Nagar",
        "Ramwadi"
    )

    val estimatorStations: List<StationChoice> = listOf(
        StationChoice("District Court", "Purple / Aqua / Pink Interchange"),
        StationChoice("Vanaz", "Aqua Line"),
        StationChoice("Deccan Gymkhana", "Aqua Line"),
        StationChoice("PMC", "Aqua Line"),
        StationChoice("Pune Railway Station", "Aqua Line"),
        StationChoice("Ramwadi", "Aqua Line"),
        StationChoice("PCMC", "Purple Line"),
        StationChoice("Shivajinagar (Purple)", "Purple Line"),
        StationChoice("Swargate", "Purple Line"),
        StationChoice("Maan", "Pink Line 3"),
        StationChoice("Hinjawadi Phase III", "Pink Line 3"),
        StationChoice("Hinjawadi Phase II Circle II (Infosys/Wipro)", "Pink Line 3"),
        StationChoice("Hinjawadi Phase II Circle I", "Pink Line 3"),
        StationChoice("Hinjawadi Phase I", "Pink Line 3"),
        StationChoice("Wakad Chowk", "Pink Line 3"),
        StationChoice("MITCON Balewadi", "Pink Line 3"),
        StationChoice("Aundh", "Pink Line 3"),
        StationChoice("Savitribai Phule Pune University", "Pink Line 3"),
        StationChoice("Agriculture College", "Pink Line 3"),
        StationChoice("Balewadi High Street", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true),
        StationChoice("Balewadi Phata", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true),
        StationChoice("Baner Gaon", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true),
        StationChoice("Baner-Pashan Link Road", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true),
        StationChoice("Bhosale Nagar (RBI)", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true),
        StationChoice("Shivajinagar (Line 3)", "Pink Line 3 (Upcoming/Closed)", isClosedUpcoming = true)
    )

    val sampleQueries = listOf(
        SampleQueryPill(
            label = "Civil Court → Hinjawadi Ph 2 (मराठी)",
            query = "Civil Court ला उतरल्यावर Hinjewadi Phase 2 ला कसं जायचं?",
            language = AppLanguage.MARATHI
        ),
        SampleQueryPill(
            label = "Vanaz → Infosys Phase 2",
            query = "How do I reach Infosys Phase 2 from Vanaz?",
            language = AppLanguage.ENGLISH
        ),
        SampleQueryPill(
            label = "Balewadi High St Check (मराठी)",
            query = "Balewadi High Street metro station open आहे का? नसल्यास जवळचं स्टेशन कोणतं?",
            language = AppLanguage.MARATHI
        ),
        SampleQueryPill(
            label = "District Court → Pune Univ (हिंदी)",
            query = "District Court से Savitribai Phule Pune University जाने का सही रास्ता और किराया बताएं।",
            language = AppLanguage.HINDI
        ),
        SampleQueryPill(
            label = "Swargate → Wakad Chowk",
            query = "Fastest Metro and PMPML feeder route from Swargate to Wakad Chowk",
            language = AppLanguage.ENGLISH
        )
    )

    val defaultLineStatuses = listOf(
        LineStatusInfo(
            line = MetroLine.PURPLE,
            status = LineOperationalStatus.OPERATIONAL,
            headline = "All 14 stations running on schedule",
            detail = "PCMC to Swargate normal service. Peak headway 7 mins; off-peak 10 mins.",
            headwayMinutes = "7–10 min",
            lastUpdatedText = "Live schedule"
        ),
        LineStatusInfo(
            line = MetroLine.AQUA,
            status = LineOperationalStatus.OPERATIONAL,
            headline = "Normal service Vanaz – Ramwadi",
            detail = "Interchange at District Court (Elevated) operating smoothly. PMPML feeders active.",
            headwayMinutes = "7–10 min",
            lastUpdatedText = "Live schedule"
        ),
        LineStatusInfo(
            line = MetroLine.PINK,
            status = LineOperationalStatus.MAINTENANCE,
            headline = "Phased Operations: 6 stations closed",
            detail = "Maan to District Court active (17 stops, 5.5–12 min headway). Balewadi High St, Balewadi Phata, Baner Gaon, Baner-Pashan Link Rd, Bhosale Nagar (RBI), and Shivajinagar (Line 3) are closed for phased commissioning.",
            headwayMinutes = "6–12 min",
            lastUpdatedText = "Phased alert"
        )
    )

    val simulatedScenarios: List<List<LineStatusInfo>> = listOf(
        defaultLineStatuses,
        listOf(
            LineStatusInfo(
                line = MetroLine.PURPLE,
                status = LineOperationalStatus.DELAYED,
                headline = "8-min delay near Shivajinagar–District Court",
                detail = "Signal inspection on underground Purple Line section. Allow +8 mins buffer for District Court interchange.",
                headwayMinutes = "12–15 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            ),
            LineStatusInfo(
                line = MetroLine.AQUA,
                status = LineOperationalStatus.OPERATIONAL,
                headline = "Running normally Vanaz – Ramwadi",
                detail = "Elevated Aqua Line trains on time. Gate A & Gate B open at District Court.",
                headwayMinutes = "7–10 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            ),
            LineStatusInfo(
                line = MetroLine.PINK,
                status = LineOperationalStatus.MAINTENANCE,
                headline = "Phased Operations (6 stations closed)",
                detail = "Active corridor running every 6 mins (peak). Use MITCON Balewadi or Aundh instead of closed Baner/Balewadi stations.",
                headwayMinutes = "6–12 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            )
        ),
        listOf(
            LineStatusInfo(
                line = MetroLine.PURPLE,
                status = LineOperationalStatus.OPERATIONAL,
                headline = "Normal operations PCMC – Swargate",
                detail = "All escalators and NCMC gates active.",
                headwayMinutes = "7–10 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            ),
            LineStatusInfo(
                line = MetroLine.AQUA,
                status = LineOperationalStatus.DELAYED,
                headline = "Heavy rain speed restriction (Nal Stop – Garware)",
                detail = "Trains running at reduced speed between Vanaz and Deccan. Expect +6 mins travel time.",
                headwayMinutes = "10–14 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            ),
            LineStatusInfo(
                line = MetroLine.PINK,
                status = LineOperationalStatus.DELAYED,
                headline = "Peak IT rush crowding at Hinjawadi Phase II",
                detail = "Extra PMPML 372 & IT Park shuttles deployed at Hinjawadi Phase I & II Circle II.",
                headwayMinutes = "6–9 min",
                lastUpdatedText = "Simulated live",
                isSimulated = true
            )
        )
    )

    fun buildGroundedSystemPrompt(
        language: AppLanguage,
        lineStatuses: List<LineStatusInfo>
    ): String {
        val statusContext = lineStatuses.joinToString("\n") {
            "- ${it.line.title} (${it.line.corridor}): ${it.status.label} — ${it.headline}. ${it.detail} (Headway: ${it.headwayMinutes})"
        }
        return """
You are "Sahayatri Pune", an expert multimodal Pune Metro & Last-Mile transit co-pilot for Pune commuters.
Respond strictly using ONLY the grounded Pune Metro facts below. Never invent fictional stations, fares, or bus routes.
Always write user-facing explanations, summaries, alerts, and step-by-step instructions in ${language.aiPromptName}.
Station names and bus route numbers (e.g., "District Court", "Hinjawadi Phase II Circle II", "PMPML 372") may stay recognizable in English/transliterated form alongside the selected language.

=== GROUNDED PUNE METRO KNOWLEDGE BASE ===
1. Pink Line (Line 3 - PITCMRL):
   - 23.3 km elevated corridor from Maan (Hinjawadi) to District Court.
   - Currently Active Stations (17): Maan, Hinjawadi Phase III, Hinjawadi Phase II Circle II, Hinjawadi Phase II Circle I, Padmabhushan Chowk, Shree Shiv Chhatrapati Shivaji Maharaj Chowk (Hinjawadi), Hinjawadi Phase I, Wakad Chowk, Shree Shiv Chhatrapati Sports Complex (Mahalunge), MITCON Balewadi, R K Laxman Museum (Balewadi), Aundh, Sakal Nagar, Savitribai Phule Pune University, Agriculture College, and District Court.
   - Upcoming / CLOSED Stations (6 - MUST WARN USER & REROUTE TO NEAREST ACTIVE STATION if requested):
     * Balewadi High Street -> nearest active: MITCON Balewadi or R K Laxman Museum (Balewadi)
     * Balewadi Phata -> nearest active: R K Laxman Museum (Balewadi) or Aundh
     * Baner Gaon -> nearest active: Aundh or Sakal Nagar
     * Baner-Pashan Link Road -> nearest active: Sakal Nagar or Savitribai Phule Pune University
     * Bhosale Nagar (RBI) -> nearest active: Savitribai Phule Pune University or Agriculture College
     * Shivajinagar (Line 3) -> nearest active: Agriculture College or District Court (or Shivajinagar Purple Line underground)
   - Pink Line Fares & Timings:
     * ₹12 (0–2 km), ₹25 (2–4 km), ₹37 (4–8 km), ₹43 (8–12 km), ₹49 (12–18 km), ₹62 (>18 km, e.g., Maan to District Court).
     * First train: 6:00 AM.
     * Peak frequency: every 5.5–6 mins (7:30–9:30 AM & 5:00–8:00 PM).
     * Off-peak frequency: every 10–12 mins.
     * End-to-end Pink Line time: ~45 mins.

2. Purple Line (PCMC – Swargate) & Aqua Line (Vanaz – Ramwadi) — Maha Metro:
   - Fares: ₹10 to ₹35 depending on distance.
   - Purple Line stations: PCMC, Sant Tukaram Nagar, Bhosari (Nashik Phata), Kasarwadi, Phugewadi, Dapodi, Bopodi, Khadki, Range Hill, Shivajinagar (Purple), District Court, Kasba Peth, Mandai, Swargate.
   - Aqua Line stations: Vanaz, Anand Nagar, Ideal Colony, Nal Stop, Garware College, Deccan Gymkhana, Chhatrapati Sambhaji Udyan, PMC, District Court, Mangalwar Peth, Pune Railway Station, Ruby Hall Clinic, Bund Garden, Yerwada, Kalyani Nagar, Ramwadi.
   -Note: "Civil Court" is the common/older name for District Court Interchange Station.

3. CRITICAL INTERCHANGE RULE AT DISTRICT COURT:
   - District Court connects Purple Line (underground), Aqua Line (elevated), and Pink Line 3 (elevated via footbridge).
   - Line 3 (PITCMRL) uses a SEPARATE ticketing system from Maha Metro (Purple & Aqua).
   - Passengers transferring between Pink Line 3 and Purple/Aqua Lines MUST buy a separate QR ticket (or tap their One Pune NCMC Card separately at both gates). Always allow ~6–8 minutes interchange walk buffer across the footbridge.

4. KEY EXIT GATES & LAST-MILE FEEDER EXAMPLES:
   - District Court:
     * Gate A: District Court / RTO / PMPML Feeder Hub
     * Gate B: PMC / J.M. Road / Shivajinagar Bus Stand
     * Footbridge: Direct elevated walkway to Line 3 Pink Line Concourse
   - Hinjawadi Phase I & II / Wakad Chowk / Infosys / Wipro / TCS / Quadron:
     * Connected via PMPML Metro Feeder buses (e.g., routes 333, 372, Hinjawadi IT Park Shuttle loops to Infosys Phase 2, Wipro Circle, TCS, Quadron) — typical feeder fare ₹10–₹20, frequency 10–15 mins.
     * Shared autos available right outside station exit gates (₹15–₹30 last-mile; direct auto ₹40–₹90 depending on distance).
     * Note for Infosys Phase 2: Alight at "Hinjawadi Phase II Circle II" (or Phase II Circle I) on Pink Line 3 and take PMPML IT Park Shuttle / 372 or a ₹15–₹20 shared auto from the main circle gate.

5. CURRENT LIVE LINE STATUS TO FACTOR INTO ESTIMATES:
$statusContext

Keep answers practical, empathetic, structured, and easy for everyday commuters.
        """.trimIndent()
    }
}
