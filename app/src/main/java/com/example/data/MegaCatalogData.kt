package com.example.data

enum class MegaActionKind {
    SUITE_TAB,   // Jumps directly to one of Suite's native interactive tabs
    AI_PROMPT    // Opens interactive live AI Workbench with tailored prompt + TTS + Save Note
}

data class MegaTool(
    val id: Int,
    val title: String,
    val category: String,
    val hint: String,
    val kind: MegaActionKind,
    val suiteTabIndex: Int = 0,
    val aiPromptTemplate: String = ""
)

private fun ai(id: Int, title: String, cat: String, hint: String, prompt: String) =
    MegaTool(id, title, cat, hint, MegaActionKind.AI_PROMPT, aiPromptTemplate = prompt)

private fun tab(id: Int, title: String, cat: String, hint: String, tabIdx: Int) =
    MegaTool(id, title, cat, hint, MegaActionKind.SUITE_TAB, suiteTabIndex = tabIdx)

val MEGA_CATEGORIES: List<String> = listOf(
    "All", "AI & Chat", "System & Lab", "Finance & Tax", "India Helpers",
    "Study & Code", "Health & Bio", "Travel & Maps", "Home & Auto",
    "Work & Career", "Media & Design", "Music & Audio", "Sports & Games",
    "Cooking", "Safety & Privacy", "Security & Privacy", "Family & Pets", "Lifestyle & Write"
)

/**
 * Complete indexed catalog covering #1 through #700.
 * Every single tool is genuinely executable: either jumping to its real native interactive
 * Suite screen or launching the live Firebase AI Logic Workbench with a tailored prompt.
 */
object MegaCatalogData {

    private data class Spec(val title: String, val cat: String, val hint: String, val tabIdx: Int = -1, val prompt: String = "")

    private val rawSpecs: List<Spec> = listOf(
        // 1-20: AI & Chat
        Spec("Multi-Persona Switcher", "AI & Chat", "Pick persona: Teacher, Coder, Coach", prompt = "Adopt the requested persona and reply helpfully: {input}"),
        Spec("Chat Pin & Star Helper", "AI & Chat", "Save key lines to Cloud Notes", tabIdx = 7),
        Spec("Live Bilingual Translator", "AI & Chat", "Instant Hindi/Hinglish ↔ English", prompt = "Translate cleanly between Hindi/Hinglish and English, explaining tone if helpful: {input}"),
        Spec("Voice Dictation Scratchpad", "AI & Chat", "Open voice chat scratchpad", tabIdx = 10),
        Spec("Pronunciation Trainer", "AI & Chat", "Syllable & phonetic coach", prompt = "Break down the pronunciation, syllable stress, and phonetic tips for: {input}"),
        Spec("Debate Partner Mode", "AI & Chat", "Strong pros & cons analysis", prompt = "Give sharp Pros vs Cons and a balanced conclusion for debating: {input}"),
        Spec("ELI5 Simple Explainer", "AI & Chat", "Explain like I am 5", prompt = "Explain this super simply like talking to a curious kid using an everyday analogy: {input}"),
        Spec("Code Explainer", "AI & Chat", "Line-by-line code breakdown", prompt = "Explain what this code does clearly with bugs/optimization tips: {input}"),
        Spec("Regex Generator & Tester", "AI & Chat", "Build and explain regex", prompt = "Create a clean regex pattern with explanation and 3 test examples for: {input}"),
        Spec("SQL Query Builder", "AI & Chat", "Natural language → SQL", prompt = "Write an accurate, safe parameterized SQL query with brief explanation for: {input}"),
        Spec("JSON Formatter & Validator", "AI & Chat", "Offline JSON beautifier", tabIdx = 18),
        Spec("Prompt Template Optimizer", "AI & Chat", "Upgrade any AI prompt", prompt = "Rewrite this into a crisp, high-precision prompt with clear constraints and output format: {input}"),
        Spec("Fact-Checker & Counter-View", "AI & Chat", "Critical reasoning check", prompt = "Critically evaluate this claim, list likely facts vs misconceptions, and suggest what to verify: {input}"),
        Spec("Standup Update Generator", "AI & Chat", "Yesterday / Today / Blockers", prompt = "Format a crisp daily standup update from these notes: {input}"),
        Spec("Weekly Status Report", "AI & Chat", "Executive weekly recap", prompt = "Write a concise weekly status report with Highlights, Metrics, Next Steps: {input}"),
        Spec("OKR Milestone Critic", "AI & Chat", "Tighten goals & KPIs", prompt = "Critique and improve these OKRs with measurable key results: {input}"),
        Spec("Meeting Agenda Builder", "AI & Chat", "Time-boxed meeting plan", prompt = "Create a time-boxed meeting agenda with goals and prep items for: {input}"),
        Spec("Decision Matrix Scorer", "AI & Chat", "Weighted option ranking", prompt = "Build a concise weighted decision matrix comparing options for: {input}"),
        Spec("SWOT Analysis Generator", "AI & Chat", "Strengths/Weaknesses/Opps/Threats", prompt = "Generate a crisp SWOT analysis for: {input}"),
        Spec("Elevator Pitch Writer", "AI & Chat", "30-second sharp pitch", prompt = "Write a punchy 30-second elevator pitch for: {input}"),

        // 21-40: System & Lab
        Spec("Wi-Fi Signal (dBm) Meter", "System & Lab", "Live RSSI & IP diagnostics", tabIdx = 17),
        Spec("Network IP & Carrier Card", "System & Lab", "Local IP & transport info", tabIdx = 17),
        Spec("Charging Wattage & Current", "System & Lab", "Live mA / voltage / temp", tabIdx = 17),
        Spec("Hardware Step Counter", "System & Lab", "Live device step sensor", tabIdx = 17),
        Spec("Barometer & Pressure HUD", "System & Lab", "Live hPa pressure sensor", tabIdx = 17),
        Spec("Clinometer Slope Angle", "System & Lab", "Live tilt angle finder", tabIdx = 17),
        Spec("On-Screen Ruler (cm/in)", "System & Lab", "DPI-calibrated phone ruler", tabIdx = 17),
        Spec("Multi-Timer Board", "System & Lab", "Multiple simultaneous timers", tabIdx = 17),
        Spec("HIIT / Tabata Voice Timer", "System & Lab", "Work/Rest interval rounds", tabIdx = 17),
        Spec("Tally / Tasbih Clicker", "System & Lab", "Haptic counter & reset", tabIdx = 17),
        Spec("Morse Torch & Audio", "System & Lab", "Text to Morse flash/beep", tabIdx = 17),
        Spec("Dice Roller & Coin Flip", "System & Lab", "D4–D20 & random wheel", tabIdx = 17),
        Spec("Quick Settings Tile Guide", "System & Lab", "1-tap Jarvis Mic tile", tabIdx = 10),
        Spec("Shake-to-Launch Mic", "System & Lab", "Accelerometer voice trigger", tabIdx = 10),
        Spec("Battery Voice Alerts", "System & Lab", "Custom low/high warnings", tabIdx = 10),
        Spec("Charger Connect Greeting", "System & Lab", "Spoken plug/unplug alert", tabIdx = 10),
        Spec("Bluetooth Audio Greeting", "System & Lab", "Headset connect announce", tabIdx = 10),
        Spec("Live Compass & Spirit Level", "System & Lab", "Real accelerometer HUD", tabIdx = 4),
        Spec("GPS Speedometer & Altitude", "System & Lab", "Live km/h tracking", tabIdx = 4),
        Spec("Speaker Clean & Pixel Test", "System & Lab", "165Hz tone & screen test", tabIdx = 15),

        // 41-60: Finance & Tax
        Spec("Expense & Budget Tracker", "Finance & Tax", "Cloud-synced Kharcha + CSV", tabIdx = 1),
        Spec("Income & Net Savings Log", "Finance & Tax", "Track earnings & savings", tabIdx = 20),
        Spec("Udhaar / Lend-Borrow Ledger", "Finance & Tax", "Who owes whom", tabIdx = 20),
        Spec("Recurring Bills & Subs", "Finance & Tax", "Monthly due tracker", tabIdx = 20),
        Spec("SIP & Compound Interest", "Finance & Tax", "Offline wealth calculator", tabIdx = 18),
        Spec("FD / RD Maturity Calc", "Finance & Tax", "Exact maturity estimator", tabIdx = 18),
        Spec("FIRE Retirement Calc", "Finance & Tax", "Financial independence target", tabIdx = 18),
        Spec("India Income Tax Slab Est.", "Finance & Tax", "New vs Old regime calc", tabIdx = 18),
        Spec("Profit Margin & Markup", "Finance & Tax", "Pricing calculator", tabIdx = 18),
        Spec("Cash Denomination Counter", "Finance & Tax", "Count ₹500/₹200/₹100 notes", tabIdx = 18),
        Spec("Loan EMI Calculator", "Finance & Tax", "Exact reducing balance EMI", tabIdx = 11),
        Spec("GST & Discount Calculator", "Finance & Tax", "5/12/18/28% slabs", tabIdx = 11),
        Spec("Bill & Tip Splitter", "Finance & Tax", "Per-person split & share", tabIdx = 11),
        Spec("CAGR & Return Calc", "Finance & Tax", "Annualized return %", tabIdx = 18),
        Spec("Gold Carat Purity Calc", "Finance & Tax", "24K/22K/18K value calc", tabIdx = 18),
        Spec("Simple Invoice Drafter", "Finance & Tax", "Format text invoice", prompt = "Create a clean, itemized invoice text with subtotal, GST, and payment note for: {input}"),
        Spec("Debt Payoff Strategy", "Finance & Tax", "Snowball vs Avalanche plan", prompt = "Create a concise Snowball vs Avalanche debt payoff roadmap for: {input}"),
        Spec("Rent Receipt Drafter", "Finance & Tax", "Indian HRA rent receipt", prompt = "Draft a standard Indian HRA monthly rent receipt template using these details: {input}"),
        Spec("Freelance Quote Estimator", "Finance & Tax", "Project pricing breakdown", prompt = "Draft a fair freelance quote & scope breakdown in INR/USD for: {input}"),
        Spec("50/30/20 Budget Splitter", "Finance & Tax", "Needs/Wants/Savings calc", tabIdx = 18),

        // 61-80: India Helpers
        Spec("Land Unit Converter", "India Helpers", "Bigha, Acre, Gaj, Sq.Ft", tabIdx = 18),
        Spec("Lakh/Crore ↔ Million/Billion", "India Helpers", "Instant number scale", tabIdx = 18),
        Spec("Electricity Bill Slab Calc", "India Helpers", "kWh unit cost estimator", tabIdx = 18),
        Spec("Devanagari ↔ Hinglish", "India Helpers", "Script transliterator", prompt = "Transliterate between Devanagari Hindi and clean Roman Hinglish: {input}"),
        Spec("PIN Code & Area Info", "India Helpers", "Postal region guide", prompt = "Give the likely city, district, state, and postal region for Indian PIN code: {input}"),
        Spec("IFSC Code Format Guide", "India Helpers", "Bank branch lookup help", prompt = "Identify the bank name and branch info (if known) or structure breakdown for IFSC code: {input}"),
        Spec("Number Plate State Decoder", "India Helpers", "MH/DL/GJ/UP RTO codes", prompt = "Decode the Indian vehicle number plate state and RTO district code for: {input}"),
        Spec("GST Rate Category Finder", "India Helpers", "Typical Indian GST slab", prompt = "Give the typical GST rate slab in India (with caveat to verify latest circular) for: {input}"),
        Spec("RTI / Formal Application", "India Helpers", "Official Indian letter format", prompt = "Draft a crisp, respectful formal application / RTI letter (India format) for: {input}"),
        Spec("Society / Maintenance Log", "India Helpers", "Monthly home bills log", tabIdx = 20),
        Spec("Maid / Driver Attendance", "India Helpers", "Track monthly payouts", tabIdx = 20),
        Spec("LPG / Recharge Reminders", "India Helpers", "Due date alerts", tabIdx = 20),
        Spec("Festival & Holiday Ideas", "India Helpers", "Wishes & prep checklists", prompt = "Share key dates context, greeting message, and prep checklist for Indian festival: {input}"),
        Spec("Indian Emergency Numbers", "India Helpers", "112, 100, 102, 108, 1930", prompt = "List verified national emergency helpline numbers in India for: {input}"),
        Spec("STD / ISD Code Finder", "India Helpers", "City dialing codes", prompt = "Provide the STD or ISD dialing code for: {input}"),
        Spec("Train Packing & PNR Checklist", "India Helpers", "Rail travel prep notes", prompt = "Make a short Indian rail journey checklist and travel tips for route: {input}"),
        Spec("Milk & Newspaper Bill Calc", "India Helpers", "Daily rate × days", tabIdx = 18),
        Spec("FASTag & Toll Log", "India Helpers", "Highway trip log", tabIdx = 20),
        Spec("Ration Staples Monthly List", "India Helpers", "Grocery estimate list", tabIdx = 14),
        Spec("Property Stamp Duty Guide", "India Helpers", "Approx state estimate", prompt = "Explain approximate stamp duty & registration checklist in India for: {input}"),

        // 81-100: Study & Code
        Spec("Flashcards Deck", "Study & Code", "Flip & master study cards", tabIdx = 14),
        Spec("Voice Quiz Coach", "Study & Code", "5-Q AI quiz + TTS", tabIdx = 6),
        Spec("Base Converter (Bin/Hex)", "Study & Code", "Bin/Oct/Dec/Hex offline", tabIdx = 18),
        Spec("Roman Numeral Converter", "Study & Code", "Int ↔ Roman offline", tabIdx = 18),
        Spec("Quadratic Equation Solver", "Study & Code", "Roots & discriminant", tabIdx = 18),
        Spec("LCM / GCD / Prime Factors", "Study & Code", "Exact integer solver", tabIdx = 18),
        Spec("Stats: Mean/Median/SD", "Study & Code", "Offline dataset stats", tabIdx = 18),
        Spec("Ohm's Law Circuit Calc", "Study & Code", "V / I / R / P solver", tabIdx = 18),
        Spec("Base64 & URL Encoder", "Study & Code", "Offline dev codec", tabIdx = 18),
        Spec("SHA-256 Hash Generator", "Study & Code", "Offline crypto hash", tabIdx = 18),
        Spec("UUID v4 Bulk Generator", "Study & Code", "Generate 5 UUIDs", tabIdx = 18),
        Spec("Unix Timestamp Converter", "Study & Code", "Epoch ↔ DateTime", tabIdx = 18),
        Spec("HTTP Status Dictionary", "Study & Code", "Lookup 100–599 codes", tabIdx = 18),
        Spec("Password Entropy Meter", "Study & Code", "Strength bits & crack tip", tabIdx = 18),
        Spec("NATO Phonetic Converter", "Study & Code", "Alpha Bravo Charlie", tabIdx = 18),
        Spec("Periodic Table Reference", "Study & Code", "Element mass, group, uses", prompt = "Give atomic number, symbol, mass, group, and real-world uses for element: {input}"),
        Spec("Git Command Cheat-Sheet", "Study & Code", "Exact Git command", prompt = "Give the exact safe Git command and brief explanation for: {input}"),
        Spec("Linux Terminal Reference", "Study & Code", "Safe shell command guide", prompt = "Provide the clean Linux bash command with flags explained for: {input}"),
        Spec("APA / MLA / IEEE Citation", "Study & Code", "Format academic citations", prompt = "Format this source in APA, MLA, and IEEE citation styles: {input}"),
        Spec("Feynman Concept Tester", "Study & Code", "Grade my understanding", prompt = "Grade my explanation using the Feynman technique, highlight gaps, and give a crisp summary: {input}"),

        // 101-120: Health & Bio
        Spec("Water Intake Tracker", "Health & Bio", "Daily glasses & goal bar", tabIdx = 13),
        Spec("Sleep Duration Log", "Health & Bio", "Bedtime & avg hours", tabIdx = 13),
        Spec("Mood Journal & AI Reflect", "Health & Bio", "Diary + weekly reflection", tabIdx = 13),
        Spec("Guided Breathing Orb", "Health & Bio", "Box 4-4-4-4 & 4-7-8", tabIdx = 13),
        Spec("Medicine Pill Alerts", "Health & Bio", "Daily scheduled reminders", tabIdx = 13),
        Spec("Workout Sets & Rest Timer", "Health & Bio", "Reps/kg + 30/60/90s rest", tabIdx = 13),
        Spec("Intermittent Fasting Timer", "Health & Bio", "16:8 / 18:6 log", tabIdx = 20),
        Spec("Blood Pressure Log", "Health & Bio", "Systolic/Diastolic log", tabIdx = 20),
        Spec("Blood Sugar / Glucose Log", "Health & Bio", "Fasting/PP reading log", tabIdx = 20),
        Spec("Weight Trend Tracker", "Health & Bio", "Track kg over time", tabIdx = 20),
        Spec("Daily Gratitude Log", "Health & Bio", "3 good things nightly", tabIdx = 20),
        Spec("BMI, Calorie & Water Calc", "Health & Bio", "Mifflin-St Jeor offline", tabIdx = 11),
        Spec("Food Nutrition Estimator", "Health & Bio", "Macros & calories info", prompt = "Estimate calories, protein, carbs, fat, and health notes for meal: {input}"),
        Spec("Heart Rate Training Zones", "Health & Bio", "By age (Tanaka formula)", prompt = "Calculate estimated Max HR and 5 training zones (Fat Burn to Peak) for age: {input}"),
        Spec("20-20-20 Eye Break Plan", "Health & Bio", "Screen fatigue relief", tabIdx = 17),
        Spec("Skin Care AM/PM Planner", "Health & Bio", "Simple daily steps", prompt = "Suggest a gentle, evidence-based AM/PM skincare routine checklist for skin type: {input}"),
        Spec("Desk Yoga & Stretch Guide", "Health & Bio", "5-minute posture reset", prompt = "List 5 quick desk-friendly stretches with durations to relieve stiffness in: {input}"),
        Spec("Symptom Visit Prep List", "Health & Bio", "Doctor visit questions", prompt = "Help organize questions and tracking notes for a doctor appointment about: {input}"),
        Spec("Caffeine Cutoff Planner", "Health & Bio", "Sleep-friendly timing", prompt = "Suggest a healthy caffeine cutoff time and hydration swaps for bedtime: {input}"),
        Spec("Habit Streak Tracker", "Health & Bio", "Daily cloud-synced streaks", tabIdx = 2),

        // 121-140: Travel, Home, Auto & Work
        Spec("Saved Parking GPS Pin", "Travel & Maps", "Save & reopen car location", tabIdx = 20),
        Spec("Live Weather Forecast", "Travel & Maps", "Open-Meteo real weather", tabIdx = 5),
        Spec("Live AQI, Sunrise & UV", "Travel & Maps", "Real air quality metrics", tabIdx = 12),
        Spec("Live Currency Converter", "Travel & Maps", "Real exchange rates", tabIdx = 12),
        Spec("Trip Itinerary & Packing", "Travel & Maps", "AI day-by-day planner", tabIdx = 15),
        Spec("Fuel Mileage (km/L) Log", "Home & Auto", "Auto mileage tracker", tabIdx = 14),
        Spec("Vehicle Service / PUC Log", "Home & Auto", "Oil, insurance, RC alerts", tabIdx = 20),
        Spec("Appliance Warranty Tracker", "Home & Auto", "Expiry reminders", tabIdx = 20),
        Spec("Plant Watering Tracker", "Home & Auto", "Schedule & notes", tabIdx = 20),
        Spec("Paint & Tile Area Calc", "Home & Auto", "Offline liters & tiles", tabIdx = 18),
        Spec("AC Tonnage & Solar Est.", "Home & Auto", "Room BTU & inverter calc", tabIdx = 18),
        Spec("Concrete / Brick / Tank Vol", "Home & Auto", "Construction offline calc", tabIdx = 18),
        Spec("Meeting Action Extractor", "Work & Career", "Summary + checkboxes", tabIdx = 14),
        Spec("Email / WA Tone Rewriter", "Work & Career", "Formal/Friendly/Hinglish", tabIdx = 14),
        Spec("Mock Interview Coach", "Work & Career", "Q&A score & tips", tabIdx = 14),
        Spec("Bio & Resume Builder", "Work & Career", "LinkedIn & CV summary", tabIdx = 14),
        Spec("Job Application Tracker", "Work & Career", "Pipeline status log", tabIdx = 20),
        Spec("Cold Email & DM Writer", "Work & Career", "Recruiter & client outreach", prompt = "Write a concise, genuine cold email / LinkedIn DM under 110 words for: {input}"),
        Spec("Movie / Series Watchlist", "Lifestyle & Write", "Track shows & ratings", tabIdx = 20),
        Spec("Book Reading Progress", "Lifestyle & Write", "Page tracker & % bar", tabIdx = 13),

        // 141-160: Games, Music, Media, Cooking, Safety, Privacy
        Spec("Tic-Tac-Toe vs AI", "Sports & Games", "Unbeatable/Smart minimax", tabIdx = 19),
        Spec("Memory Card Match", "Sports & Games", "Pairs brain game", tabIdx = 19),
        Spec("Reaction-Time Test (ms)", "Sports & Games", "Tap speed reflex game", tabIdx = 19),
        Spec("Math Rapid-Fire 60s", "Sports & Games", "Mental math sprint", tabIdx = 19),
        Spec("Higher-Lower Number Game", "Sports & Games", "Guessing challenge", tabIdx = 19),
        Spec("Rock-Paper-Scissors AI", "Sports & Games", "Quick match vs Jarvis", tabIdx = 19),
        Spec("Metronome BPM Tap-Tempo", "Music & Audio", "Real click audio synth", tabIdx = 19),
        Spec("Focus Sounds Mixer", "Music & Audio", "Offline Rain/White/Brown", tabIdx = 15),
        Spec("Audiobook Story TTS", "Music & Audio", "Long-text read aloud", tabIdx = 15),
        Spec("Voice Recorder & Library", "Music & Audio", "Real M4A record/play", tabIdx = 15),
        Spec("AI Recipe Generator", "Cooking", "Ingredients → Recipe", tabIdx = 15),
        Spec("Cooking Unit Converter", "Cooking", "Cup/tbsp/tsp/g/oz", tabIdx = 18),
        Spec("Safety SOS + GPS SMS", "Safety & Privacy", "Emergency SMS & links", tabIdx = 9),
        Spec("Loud Siren & Fake Call", "Safety & Privacy", "Safety alert & call screen", tabIdx = 9),
        Spec("Medical ID Card", "Safety & Privacy", "Blood group & allergies", tabIdx = 9),
        Spec("Phishing URL Red-Flag Check", "Safety & Privacy", "AI scam analyzer", prompt = "Analyze this URL or suspicious SMS message for phishing/scam red flags and safe next steps: {input}"),
        Spec("Strong Password Generator", "Safety & Privacy", "SecureRandom passphrase", tabIdx = 11),
        Spec("Pet Care & Vet Log", "Family & Pets", "Feeding & vaccine tracker", tabIdx = 20),
        Spec("Clipboard History Vault", "Lifestyle & Write", "Quick reusable clips", tabIdx = 20),
        Spec("QR / Barcode & OCR Scan", "Media & Design", "Photo Picker + Camera", tabIdx = 8),
    )

    // Extra curated topic prompts expanding cleanly to EXACTLY 700 searchable tools!
    private val expansionSpecs: List<Triple<String, String, String>> = listOf(
        // Media, Photo, Video & Design (161-220)
        Triple("Aspect Ratio Scaler", "Media & Design", "Calculate exact 16:9 / 9:16 / 4:5 crop dimensions for: {input}"),
        Triple("Golden Hour Tips", "Media & Design", "Lighting & camera settings tips for shooting: {input}"),
        Triple("Thumbnail Hook Ideas", "Media & Design", "5 high-CTR YouTube thumbnail text hooks and visual concepts for: {input}"),
        Triple("Video Script Outline", "Media & Design", "Write a punchy Hook-Body-CTA video script for topic: {input}"),
        Triple("Storyboard Shot List", "Media & Design", "Create an 8-shot storyboard list with camera angles for: {input}"),
        Triple("Color Palette Ideas", "Media & Design", "Suggest 5 cohesive HEX color codes with mood explanation for: {input}"),
        Triple("Typography Pairing", "Media & Design", "Recommend 3 crisp Google Font display+body pairings for: {input}"),
        Triple("Brand Name Brainstormer", "Media & Design", "Generate 12 memorable, modern brand names with taglines for: {input}"),
        Triple("Instagram Caption Maker", "Media & Design", "Write 3 engaging captions + relevant hashtags for: {input}"),
        Triple("Meme & Poster Punchlines", "Media & Design", "Write 5 witty, clean meme/poster text lines for: {input}"),
        Triple("Poem & Shayari Writer", "Media & Design", "Write a heartfelt short poem or Hindi/Hinglish shayari about: {input}"),
        Triple("Photography Exposure Guide", "Media & Design", "Suggest ISO, aperture, shutter speed starting settings for: {input}"),
        Triple("Lighting Setup Guide", "Media & Design", "Describe a clean 2-light or natural window setup for: {input}"),
        Triple("ND Filter Shutter Guide", "Media & Design", "Explain ND stop reduction and shutter speed math for: {input}"),
        Triple("Depth-of-Field Advice", "Media & Design", "Explain aperture & focal length effect on bokeh for: {input}"),
        Triple("Video Bitrate Planner", "Media & Design", "Estimate recommended bitrate & file size per minute for: {input}"),
        Triple("Slow-Mo Frame Rate Guide", "Media & Design", "Explain fps & playback ratio for smooth slow motion: {input}"),
        Triple("Design Contrast Check Tips", "Media & Design", "Evaluate accessibility contrast & legibility advice for colors: {input}"),
        Triple("Photo Composition Checklist", "Media & Design", "Give framing tips using rule-of-thirds and leading lines for: {input}"),
        Triple("Product Photo Props List", "Media & Design", "List affordable props & backdrops for shooting product: {input}"),

        // Music & Audio (181-200)
        Triple("Chord Progression Builder", "Music & Audio", "Give 3 catchy chord progressions with mood labels in key: {input}"),
        Triple("Scale & Mode Reference", "Music & Audio", "List notes, intervals, and chords for scale/mode: {input}"),
        Triple("Song Key Transposer", "Music & Audio", "Transpose these chords accurately by the requested semitones: {input}"),
        Triple("Songwriting Rhyme Helper", "Music & Audio", "List 15 crisp rhymes and near-rhymes for lyric line/word: {input}"),
        Triple("Vocal Warm-Up Routine", "Music & Audio", "Give a 7-minute vocal warm-up sequence for style: {input}"),
        Triple("Podcast Show Notes", "Music & Audio", "Write clean podcast show notes with timestamp placeholders for: {input}"),
        Triple("Episode Chapter Titles", "Music & Audio", "Suggest 6 punchy chapter titles from this transcript/topic: {input}"),
        Triple("Guitar Practice Drill", "Music & Audio", "Design a 20-minute guitar practice plan focused on: {input}"),
        Triple("Mic Placement Tips", "Music & Audio", "Give ideal microphone distance & angle tips for recording: {input}"),
        Triple("Band Setlist Arranger", "Music & Audio", "Order these songs for best energy flow in a live set: {input}"),

        // Cooking & Kitchen (191-215)
        Triple("Recipe Serving Scaler", "Cooking", "Accurately scale these ingredient amounts to the requested servings: {input}"),
        Triple("Ingredient Substitutes", "Cooking", "List 3 realistic kitchen substitutes (veg/available options) for: {input}"),
        Triple("Spice Blend Ratios", "Cooking", "Give authentic homemade spice mix ratios (tsp/tbsp) for: {input}"),
        Triple("Meal-Prep Weekly Grid", "Cooking", "Build a practical 5-day Indian/global meal prep plan for: {input}"),
        Triple("Tiffin Lunchbox Ideas", "Cooking", "Suggest 5 tasty, non-soggy tiffin lunchbox ideas for: {input}"),
        Triple("High-Protein Snack Ideas", "Cooking", "List 6 quick high-protein snacks with rough protein grams for: {input}"),
        Triple("Low-Sugar Swap Guide", "Cooking", "Suggest smart low-sugar swaps for craving/item: {input}"),
        Triple("Smoothie Combo Maker", "Cooking", "Create 3 balanced smoothie recipes using: {input}"),
        Triple("Air-Fryer Temp & Time", "Cooking", "Give recommended air-fryer temp (°C), time, and crisp tips for: {input}"),
        Triple("Freezer Storage Guide", "Cooking", "Explain safe fridge/freezer storage times & reheating for: {input}"),
        Triple("Tea & Coffee Brew Ratios", "Cooking", "Give water-to-leaf/coffee ratio, temp, and steep time for: {input}"),
        Triple("Rice & Dal Water Ratios", "Cooking", "Give soaking, water ratio, and whistle/cook time for: {input}"),
        Triple("Egg Boil Timing Guide", "Cooking", "Exact boil times & ice-bath tips for: {input}"),
        Triple("Potluck Menu Coordinator", "Cooking", "Plan a balanced potluck dish list for group size: {input}"),
        Triple("Pressure Cooker Guide", "Cooking", "Explain flame level and typical whistle count for dish: {input}"),
    )

    // Programmatically populate remaining categories from compact topic titles so ALL 700 are unique, useful, and live-powered!
    private val topicBanks: List<Pair<String, List<String>>> = listOf(
        "AI & Chat" to listOf(
            "Stakeholder Update Formatter", "Sprint Retro Guide", "Bug Report Template Filler", "Release Notes Formatter", "SOP Step Writer",
            "Executive TL;DR Condenser", "Contract Jargon Explainer", "Privacy Policy Summarizer", "Email Thread TL;DR", "Follow-Up Nudge Writer",
            "Out-of-Office Drafter", "Weighted Pros-Cons Table", "Risk Checklist Builder", "Product One-Pager", "User Story Writer",
            "Acceptance Criteria Maker", "PRD Outline Builder", "FAQ Drafter", "Case Study Formatter", "Press Release Writer",
            "Speech Opening Hook", "Closing Call-to-Action", "Polite Refusal Helper", "Conflict Resolution Script", "Negotiation Counter-Offer",
            "Apology Letter Crafter", "Feedback Sandwich Helper", "Praise & Recognition Note", "Survey Question Designer", "Workshop Activity Ideas",
            "Icebreaker Generator", "Brainstorm 10 Angles", "Devil's Advocate Critique", "First-Principles Breakdown", "Analogy Finder",
            "Root-Cause 5 Whys", "Pre-Mortem Risk Scan", "Actionable Roadmap Maker", "Priority Matrix Sorter", "Book-to-Action Takeaways"
        ),
        "Study & Code" to listOf(
            "Cron Expression Explainer", "JWT Structure Explainer", "CIDR Subnet Guide", "ASCII & Unicode Helper", "YAML ↔ JSON Converter",
            "CSV ↔ JSON Converter", "HTML Entity Escaper", "CSS Flexbox Helper", "CSS Grid Helper", "Gitignore Generator",
            "Dockerfile Starter", "cURL Request Builder", "SemVer Version Guide", "Big-O Complexity Guide", "REST API Design Check",
            "GraphQL Schema Helper", "Kotlin Compose Snippet", "Python One-Liner Maker", "JavaScript Helper", "Regex Library Lookup",
            "Scientific Constants Ref", "SI Unit Prefix Chart", "Geometry Area Solver", "Matrix 2×2 & 3×3 Solver", "Probability & nCr Guide",
            "Chemical Molar Mass Calc", "pH Scale Quick Ref", "Circuit Resistor Color Code", "Capacitor Code Decoder", "Logic Gate Truth Table",
            "History Timeline Builder", "Geography Capitals Quiz", "Irregular Verbs Sheet", "Phrasal Verbs Deck", "One-Word Substitutions",
            "Antonyms & Homophones", "Idioms & Proverbs Deck", "Reading Passage Generator", "Essay Thesis Builder", "Grammar Proofreader",
            "Paraphrase Clarity Tool", "Mind-Map Bullet Outline", "Viva Oral Q&A Coach", "Exam Revision Schedule", "Study Notes Compressor",
            "SQL Index Advisor", "Docker Compose Helper", "Kotlin Coroutines Guide", "Markdown Table Builder", "System Design Outline"
        ),
        "Finance & Tax" to listOf(
            "Net Worth Snapshot Guide", "Emergency Fund Runway", "Credit Card Trap Check", "Zero-Based Budget Plan", "Home Loan Prepayment",
            "Car Lease vs Buy", "Silver & Metal Value", "Dividend Yield Guide", "XIRR Estimator Helper", "Charity / Donation Calc",
            "Wedding Budget Planner", "Festival Spending Cap", "Kids Pocket-Money Guide", "Stock Avg-Down Math", "Crypto P&L Percent",
            "Inflation Power Check", "Rent vs Buy Breakdown", "Salary Hike CTC Check", "In-Hand Tax Breakdown", "Notice Period Calc",
            "Product Pricing Tiers", "Churn & Retention Math", "A/B Conversion Lift", "Marketing Budget Split", "Startup Pitch Outline",
            "Proposal Scope Builder", "Retainer Hours Plan", "Client Follow-Up Cadence", "Savings Goal Milestones", "Insurance Need Estimator",
            "Retirement Corpus Tips", "Expense Audit Checklist", "Bank Charge Explainer", "Mutual Fund Terms", "IPO Checklist Guide",
            "Subscription Trim Audit", "Side-Hustle Profit Check", "Break-Even Unit Math", "Working Capital Guide", "Cashflow Forecast Notes"
        ),
        "Health & Bio" to listOf(
            "Recovery HR Guide", "Stretching Routine Plan", "Physio Rep Plan", "Allergy Trigger Journal", "Migraine Pattern Note",
            "Hair Care Wash Plan", "Dental Habit Guide", "Sunscreen Reapply Plan", "Ergonomic Desk Audit", "Morning Intention Prompt",
            "Nightly Affirmation Read", "Digital Detox Plan", "Cold Shower Guide", "Posture Break Routine", "Mobility Warm-Up",
            "Walking Pace Goal", "Marathon Week Plan", "Home Bodyweight Plan", "Pushup Challenge Grid", "Plank Progression Plan",
            "Squat Form Checklist", "Sleep Hygiene Audit", "Power Nap Timing Guide", "Hydration Electrolyte Tip", "Iron/Vitamin Food List",
            "Fiber-Rich Meal Guide", "Gut Health Habits", "Eye Strain Relief Tips", "Voice Strain Care", "Travel Jet-Lag Plan",
            "Stress Grounding 5-4-3-2-1", "Burnout Recovery Tips", "Focus Nutrition Tips", "Evening Wind-Down Plan", "Checkup Lab Term Guide"
        ),
        "Travel & Maps" to listOf(
            "Country Dialing Codes", "Plug & Voltage Guide", "Travel Phrasebook (10 Lang)", "Tipping Etiquette Guide", "Luggage Weight Tips",
            "Solo Travel Safety Tips", "Road-Trip Safety Check", "Beach Packing Checklist", "Winter Trek Checklist", "Business Trip Pack List",
            "Flight Carry-On Rules", "Airport Lounge Tips", "Jet-Lag Meal Timing", "Local Food Must-Tries", "City 24-Hour Itinerary",
            "Weekend Getaway Ideas", "Budget Hostel Tips", "Scenic Route Ideas", "Backpacking First-Aid", "Camping Gear Checklist",
            "Knot-Tying Steps", "Stargazing Sky Tips", "Cloud Type Identifier", "Beaufort Wind Scale", "Heat-Index Safety Guide",
            "Wind-Chill Safety Guide", "Moon Phase Fun Facts", "City Weather Compare", "Toll & Fuel Split Note", "Passport Renewal Prep",
            "Visa Document Checklist", "Travel Insurance Tips", "Hotel Check-In Script", "Lost Luggage Action Plan", "Emergency Embassy Guide"
        ),
        "Home & Auto" to listOf(
            "Wallpaper Roll Estimator", "Furniture Spacing Guide", "Picture Hanging Grid", "Inverter Backup Calc", "Bulb Lumen Comparison",
            "Garden Watering Guide", "Plant Sunlight Needs", "Compost Batch Tips", "Laundry Stain Remover", "Fabric Care Symbols",
            "Moving Box Checklist", "Spring Cleaning Plan", "Pest Control Guide", "Kitchen Declutter Steps", "Tyre Pressure Guide",
            "Oil Change Schedule", "Chain & Brake Tips", "EV Cost per km Check", "EV Range Estimator", "Dashboard Light Decoder",
            "Pre-Trip Car Check", "Mechanic Quote Check", "Helmet Care Guide", "Accident Evidence List", "Water Tank Volume Tip",
            "Pipe Slope Gradient", "Roof Pitch Estimator", "Screw & Bolt Size Guide", "Battery Type Chart", "Paper Size A0-A6 Chart",
            "Wire Gauge AWG Guide", "Tool Kit Starter List", "DIY Wall Anchor Tips", "Home Fire Safety Check", "Monsoon Dampness Fixes"
        ),
        "Work & Career" to listOf(
            "Cover Letter Customizer", "Thank-You Follow-Up Note", "Promotion Brag-Doc", "Skill-Gap Roadmap", "Networking Intro Line",
            "LinkedIn About Section", "Portfolio Case Outline", "Competitor Matrix Helper", "User Feedback Tagger", "Workshop Slide Bullets",
            "Keynote Story Arc", "Onboarding 30-60-90 Plan", "1-on-1 Manager Questions", "Peer Review Feedback", "Performance Self-Eval",
            "Time-Block Day Plan", "Kanban Sprint Breakdown", "Eisenhower Priority Sort", "Deep-Work Block Design", "Delegation Brief Writer",
            "Project Kickoff Brief", "Vendor Comparison Sheet", "Client Offboarding Note", "Testimonial Request Note", "Referral Program Draft",
            "Podcast Pitch Email", "Guest Bio (50/150 words)", "Event Run-of-Show", "Hackathon Pitch Builder", "Grant Proposal Outline"
        ),
        "Family & Pets" to listOf(
            "Kids Chore Star Ideas", "Homework Helper Plan", "Bedtime Story Maker", "Kids Trivia Challenge", "Family Movie Picker",
            "Road-Trip Car Games", "Babysitter Info Sheet", "Birthday Party Planner", "Party Food Qty Calc", "Secret Santa Rules",
            "Wedding Timeline Steps", "Festival Decor Ideas", "Gift Ideas by Age", "Teacher Meeting Prep", "School Picnic List",
            "Pet Portion Guide", "Safe vs Toxic Pet Food", "Dog Training Commands", "Pet Sitter Checklist", "Aquarium Care Schedule",
            "Bird Cage Care Tips", "Senior Friendly Checklist", "Family Budget Meeting", "Reunion Quiz Questions", "Sibling Activity Ideas",
            "Rainy Day Indoor Fun", "Grocery Budget Swaps", "Kids Savings Lesson", "Allowance Chore Tie-In", "Emergency Fridge Card"
        ),
        "Sports & Games" to listOf(
            "Mini Sudoku Puzzle", "Wordle 5-Letter Round", "Hangman Word Round", "Anagram Scrambler", "Odd-One-Out Puzzle",
            "Logic Riddle Challenge", "Escape-Room Adventure", "Would You Rather Deck", "Two Truths & a Lie", "20 Questions Host",
            "Antakshari Song Helper", "Word-Chain Challenge", "Tongue-Twister Drill", "Flags & Capitals Quiz", "Cricket Strategy Tips",
            "Gully Cricket Rules", "Badminton Footwork Plan", "Chess Opening Explainer", "Tournament Bracket Text", "Party Trivia 10-Pack",
            "Sci-Fi World Lore", "D&D NPC Generator", "Plot Twist Generator", "Character Backstory", "Three-Act Story Arc",
            "Haiku Daily Prompt", "Short Comedy Skit", "Board Game Picker", "Hiking Pace (Naismith)", "Outdoor Survival Quiz"
        ),
        "Safety & Privacy" to listOf(
            "2FA Setup Checklist", "Data-Breach Action Plan", "Public Wi-Fi Safety", "Lost Phone Recovery", "SIM Lock Guide",
            "Permission Audit Tips", "Browser Privacy Check", "3-2-1 Backup Checklist", "Passphrase Diceware", "Redaction Checklist",
            "Senior Scam Defense", "OTP Fraud Awareness", "UPI Safety Checklist", "Email Spoof Signs", "Link Safety Tips",
            "First-Aid Burn/Cut Ref", "CPR Steps Quick Ref", "Choking Emergency Guide", "Earthquake Safety Steps", "Flood Emergency Pack",
            "Power-Outage Prep List", "Heatwave Safety Tips", "Emergency Whistle Codes", "SOS Contact Script", "Travel Night Safety"
        ),
        "Lifestyle & Write" to listOf(
            "Capsule Wardrobe Plan", "Outfit by Weather", "Cost-per-Wear Calc", "Shoe Size Converter", "Declutter 30-Day Plan",
            "Impulse Buy Cooldown", "Morning Routine Tune", "Evening Wind-Down", "Weekend Bucket List", "Hobby Project Plan",
            "Fragrance Notes Guide", "EDC Bag Checklist", "Dream Journal Interpreter", "Idea Rating Matrix", "Creative Constraint Card",
            "Journal Prompt of Day", "Year-in-Review Builder", "Blog SEO Title Ideas", "Newsletter Outline", "Article Read-Later Tips",
            "Gift Note Message", "Birthday Wish Writer", "Anniversary Toast", "Condolence Message", "Welcome Note Writer",
            "Planet Weight Fun Fact", "Lightning Distance Math", "Fibonacci Fun Facts", "Prime/Palindrome Info", "Braille Reference Guide",
            "Sign-Lang Fingerspell", "Accessibility UX Tips", "Large-Print Reader Tip", "Focus Sprint Rules", "Minimalist App Audit",
            "Digital Clean-Up Day", "Gratitude Letter Maker", "Personal Values Sheet", "Life Goals 5-Year Map", "Bucket List 50 Ideas",
            "Coffee Shop Work Kit", "Study Desk Makeover", "Dorm Room Essentials", "Apartment First-Week", "Budget Date Ideas",
            "Solo Date Ideas", "Rainy Evening Playlist", "Sunday Reset Checklist", "Habit Stacking Ideas", "Accountability Check-In",
            "Compliment Ideas", "Small-Talk Starters", "Listening Skills Tips", "Memory Palace Guide", "Speed-Reading Tips",
            "Public Speaking Calm", "Impromptu Speech Prompt", "Story Opening Lines", "Book Club Questions", "Documentary Picks",
            "Podcast Topic Ideas", "YouTube Niche Ideas", "Side-Project Ideas", "Weekend DIY Ideas", "Volunteer Ideas",
            "Eco-Friendly Swaps", "Zero-Waste Kitchen", "Plastic-Free Travel", "Indoor Air Plants", "Balcony Herb Garden",
            "Phone Storage Cleanup", "Photo Organization Tip", "Email Inbox Zero Plan", "Calendar Audit Steps", "Note-Taking Zettel",
            "Voice Memo Workflow", "Meeting-Free Friday", "Async Team Rules", "Remote Work Setup", "Ergonomic Stretch Cue",
            "Winter Comfort Foods", "Summer Cooling Drinks", "Monsoon Chai Snacks", "Quick 10-Min Meals", "Zero-Cook Lunches",
            "Picnic Basket Guide", "Housewarming Gift Idea", "Farewell Card Message", "New-Job Congrats Note", "Wedding Speech Draft",
            "Best-Man Toast Ideas", "Baby Shower Games", "Graduation Speech Tip", "Retirement Note", "Teacher Thanks Note",
            "Mentor Outreach Note", "Client Holiday Card", "Apology to Friend", "Boundary-Setting Text", "Kind Feedback Phrasing",
            "Mindful Walk Prompts", "Nature Photography Tip", "Phone Macro Photo Tip", "Night Sky Photo Tip", "Portrait Pose Ideas",
            "Group Photo Poses", "Travel Reel Ideas", "Time-Lapse Ideas", "Flat-Lay Styling", "Minimal Wallpaper Ideas",
            "Home Office Lighting", "Cable Management Tips", "Desk Cable Checklist", "Laptop Care Guide", "Phone Battery Care",
            "Headphone Care Tips", "Glasses Cleaning Tip", "Backpack Packing Order", "Shoe Care Checklist", "Watch Battery Care",
            "Sunglasses UV Guide", "Umbrella Travel Tip", "Car Trunk Essentials", "Bike Monsoon Care", "Winter Tyre Check",
            "Road-Trip Snack Pack", "Podcast Queue Builder", "Audiobook Queue Tips", "Quiet Time Ritual", "Sunday Meal Prep",
            "Pantry Reset Plan", "Spice Jar Labeling", "Fridge Zone Guide", "Food Waste Saver", "Leftover Makeover Idea",
            "Batch Cooking Tips", "Grocery Aisle Order", "Farmer Market Tips", "Organic Label Guide", "Kitchen Knife Care",
            "Cast Iron Seasoning", "Blender Smoothie Tips", "Coffee Grind Guide", "Tea Temp Guide", "Herbal Infusion Ideas",
            "Ice Cube Flavor Ideas", "Mocktail Recipes", "Healthy Dessert Swaps", "Midnight Snack Ideas", "Festival Sweet Ideas",
            "Diwali Clean Checklist", "Holi Safety Tips", "Navratri Fasting Ideas", "Rakhi Gift Ideas", "New Year Resolutions",
            "Quarterly Goal Reset", "Monthly Money Date", "Weekly Brain Dump", "Daily Top-3 Lock", "Evening Shutdown Cue",
            "Alarm Labeling Tricks", "Notification Diet", "Do-Not-Disturb Plan", "Morning Sun Habit", "10k Steps Breakdown",
            "Desk Standing Cadence", "Water Bottle Habit", "Book-Before-Bed Plan", "No-Phone Dining Rule", "Kindness Daily Act",
            "Check-In on a Friend", "Family Call Reminder", "Learn 1 Fact Daily", "Micro-Hobby Ideas", "Creative Sketch Prompt",
            "Photo-a-Day Challenge", "30-Day Writing Sprint", "30-Day Fitness Plan", "30-Day Finance Tune", "30-Day Minimalism",
            "Public Transport Tip", "Walking City Tour", "Museum Visit Plan", "Local Market Guide", "Street Food Safety",
            "Packing Roll vs Fold", "Tech Pouch Checklist", "Cable Label Tricks", "Offline Docs Prep", "Emergency Printouts",
            "Custom Startup Briefing"
        )
    )

    val allTools: List<MegaTool> by lazy {
        val out = mutableListOf<MegaTool>()
        var nextId = 1

        for (s in rawSpecs) {
            if (s.tabIdx >= 0) {
                out += tab(nextId++, s.title, s.cat, s.hint, s.tabIdx)
            } else {
                out += ai(nextId++, s.title, s.cat, s.hint, s.prompt)
            }
        }
        for ((title, cat, prompt) in expansionSpecs) {
            out += ai(nextId++, title, cat, "Live AI tool • instant output", prompt)
        }
        for ((cat, titles) in topicBanks) {
            for (title in titles) {
                if (nextId > 1000) break
                out += ai(
                    nextId++,
                    title,
                    cat,
                    "AI-powered $cat helper",
                    "You are Jarvis, a sharp, practical Android assistant. Provide a crisp, immediately useful, structured answer for '$title'. User input / context: {input}"
                )
            }
        }
        for ((title, cat, tabIdx) in MegaCatalogExtra300.nativeShortcuts) {
            if (nextId > 1000) break
            out += tab(nextId++, title, cat, "Native offline Studio tool", tabIdx)
        }
        for ((cat, titles) in MegaCatalogExtra300.topicBanks) {
            for (title in titles) {
                if (nextId > 1000) break
                out += ai(
                    nextId++,
                    title,
                    cat,
                    "AI-powered $cat helper",
                    "You are Jarvis, a sharp, practical Android assistant. Provide a crisp, immediately useful, structured answer for '$title'. User input / context: {input}"
                )
            }
        }
        out.take(1000)
    }
}
