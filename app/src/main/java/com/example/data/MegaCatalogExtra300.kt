package com.example.data

/**
 * Additional 300+ curated important tools expanding Jarvis from 700 → 1,000 searchable,
 * genuinely executable features (native Studio / DevLab / ProCalc / Safety / Trackers or live AI).
 */
internal object MegaCatalogExtra300 {

    val nativeShortcuts: List<Triple<String, String, Int>> = listOf(
        // (title, category, suiteTabIndex)
        Triple("Teleprompter Auto-Scroll", "Media & Design", 21),
        Triple("Case Converter & Text Utils", "Lifestyle & Write", 21),
        Triple("Word & Reading-Time Counter", "Lifestyle & Write", 21),
        Triple("Duplicate Line Remover", "Study & Code", 21),
        Triple("Color HEX/RGB/HSL Converter", "Media & Design", 21),
        Triple("WCAG Contrast Checker", "Media & Design", 21),
        Triple("Line-by-Line Diff Checker", "Study & Code", 21),
        Triple("Android dp ↔ px Converter", "Study & Code", 21),
        Triple("Aspect Ratio Resize Calc", "Media & Design", 21),
        Triple("JWT Offline Decoder", "Safety & Privacy", 21),
        Triple("Cron Expression Explainer", "Study & Code", 21),
        Triple("CPR 110 BPM Metronome", "Safety & Privacy", 21),
        Triple("India Helpline Quick-Dial", "India Helpers", 21)
    )

    val topicBanks: List<Pair<String, List<String>>> = listOf(
        "AI & Chat" to listOf(
            "Personal Memory Vault Guide", "Project Chat Isolation Tips", "Slash Command Cheatsheet",
            "Structured Table Builder", "LaTeX Math Formatter", "Checklist from Paragraph",
            "Side-by-Side Draft Compare", "Devil's Advocate Risk Check", "First-Principles Breakdown",
            "Pre-Mortem Failure Analysis", "Decision Tree Builder", "Impact vs Effort Scorer",
            "Meeting Roleplay Simulator", "Negotiation Rehearsal Partner", "Cold-Message Critic",
            "Concept Merger Brainstorm", "Weekly Log Insight Digest", "Socratic Tutor Mode",
            "Context Summary TL;DR", "Hindi↔English Script Switcher"
        ),
        "Security & Privacy" to listOf(
            "UPI Collect Scam Checker", "Fake Job-Offer Analyzer", "Loan-App Harassment Help",
            "Cybercrime 1930 Report Script", "CEIR Lost Phone Guide", "Aadhaar Masked-Copy Tips",
            "Privacy Policy Red-Flag Scan", "Terms & Conditions Trap Check", "Rental Contract Clause Audit",
            "Account Deletion Email Draft", "Kids Online Safety Rules", "Phishing Quiz for Family",
            "SSL/HTTPS Debug Checklist", "Backup Codes Vault Checklist", "AirTag Tracker Safety Tips",
            "Watermark Text for ID Copy", "Camera/Mic Audit Checklist", "Document Metadata Strip Guide"
        ),
        "Safety & Privacy" to listOf(
            "Cab/Auto Plate Safety SMS", "72-Hour Survival Kit List", "Burns & Scalds First Aid",
            "Fractures & Sprains First Aid", "Snakebite Emergency Protocol", "Heatstroke Response Steps",
            "Allergic Reaction Guide", "Electric Shock Safety Steps", "Cyclone Prep Checklist",
            "Fire & Gas-Leak Protocol", "Blood-Donor Request Template", "Elderly Fall-Response Script",
            "Missing Person Info Poster", "Accident Evidence Checklist", "Roadside Breakdown Steps",
            "Car Jumper-Cable Guide", "Family Rally-Point Card", "Post-Emergency Safe Broadcast",
            "Hostel/PG Safety Checklist", "Monsoon Driving Safety Rules"
        ),
        "Finance & Tax" to listOf(
            "Section 80C/80D Tracker Guide", "HRA Exemption Calculator Info", "STCG/LTCG Capital Gains",
            "Form-16 / ITR Checklist", "PPF 15-Year Projection", "EPF + VPF Corpus Plan",
            "NPS Tier-1 Tax & Pension", "Sukanya Samriddhi (SSY) Plan", "SCSS Senior Income Est.",
            "Inflation Purchasing Power", "Real Post-Tax Return Calc", "No-Cost EMI Fee Checker",
            "Home Loan Prepayment Saver", "Credit Utilization 30% Tips", "Credit Score Boost Plan",
            "Term Insurance Cover Guide", "Health Insurance Copay Check", "Rent vs Buy 15-Year Plan",
            "Child Education Inflation", "Wedding Budget Blueprint", "Net Worth Quarterly Review",
            "Annual Subscription Audit"
        ),
        "Work & Career" to listOf(
            "Stock Average-Price Calc", "Position Sizing 1% Risk", "Risk-to-Reward Ratio Guide",
            "Brokerage & STT Estimator", "Dividend Yield Planner", "Portfolio Rebalance Guide",
            "Expense Ratio Drag Check", "Investment Thesis Journal", "Break-Even Revenue Calc",
            "CAC / LTV / Churn Guide", "Startup Runway & Burn Calc", "Discount Profit Impact",
            "Quotation & Estimate Draft", "Purchase Order (PO) Template", "Delivery Challan Draft",
            "Vendor Due-Date Tracker", "Daily Shop Galla Summary", "Sales Pipeline Stages",
            "Retainer Scope Checklist", "Lean Canvas 1-Page Plan", "Pitch Deck 10-Slide Outline",
            "FX Margin & Bank Fee Info", "Payroll Basic/HRA/PF Slip", "NPS Survey Score Calc",
            "ROI & Payback Period Info", "SaaS MRR/ARR Growth Plan", "E-Com Marketplace Fee Check",
            "COD Return-Loss (RTO) Calc", "Volumetric Weight Calc", "Daily Closing WA Report"
        ),
        "India Helpers" to listOf(
            "Inverter Backup Runtime Calc", "Solar ROI & Payback Est.", "RO Filter Change Reminder",
            "Monsoon Seepage Checklist", "Panchang & Tithi Explainer", "Muhurat Event Prep List",
            "Passport Renewal Docs List", "Driving License Renewal", "PAN-Aadhaar KYC Checklist",
            "Voter ID Update Guide", "Birth/Marriage Cert Guide", "Consumer Complaint Draft",
            "Bank Lost-Card Dispute Letter", "School Leave Letter Draft", "Tenant Verification Guide",
            "Rent Agreement Checklist", "Society NOC Template", "Wallpaper Roll Estimator",
            "Curtain Fabric Length Calc", "Unit-Price 500g vs 1kg Deal", "Flight Baggage Rule Check",
            "Train Berth/Coach Guide", "Long-Weekend 2026 Planner"
        ),
        "Study & Code" to listOf(
            "UPSC/SSC Daily Current Brief", "NEET/JEE Weak-Topic Plan", "OMR Negative-Marking Calc",
            "Syllabus % Progress Plan", "Periodic Table Quiz Mode", "Mental Math Speed Drill",
            "Matrix & Determinant Helper", "Permutation/Combination Calc", "Trig & Radian Solver",
            "Kinematics Physics Sheet", "Chemistry Molarity Helper", "Essay Grader & Structure",
            "Grammar Fix with Reasons", "Idioms & Synonyms Drill", "Spoken English Partner",
            "Spanish/French/German Basics", "Japanese Hiragana Guide", "Reading Comprehension Gen",
            "History Timeline Builder", "Research Paper Summarizer", "Viva Mock Questioner",
            "Lab Report Formatter", "CGPA/SGPA to % Converter", "75% Attendance Calculator",
            "Homework Hint-Only Mode", "Big-O Complexity Analyzer", "Unit Test Generator",
            "JSON to Kotlin/TS Mapper", "XML / YAML Validator Tips", "HTML Entity Escape Guide",
            "REST cURL Command Builder", "CSS Flexbox/Grid Sheet", "Compose M3 Modifier Sheet",
            "Conventional Commit Writer", "PR Review Checklist", "Dockerfile Best Practices",
            "Android ADB Cheatsheet", "CIDR / Subnet Calculator", "Port Numbers Reference",
            "ASCII / Unicode Reference", "README.md Template Gen", "OpenAPI Schema Sketch",
            "Mock JSON Dataset Gen", "Resistor Color-Band Decode", "Download Time Calculator",
            "Battery Wh ↔ mAh Converter", "DSA Pattern Cheatsheet", "Bug Ticket Template",
            "Release Notes Generator", "Incident Postmortem Template"
        ),
        "Health & Bio" to listOf(
            "BMR & TDEE Macro Calc", "Waist-to-Hip Ratio Guide", "One-Rep Max (1RM) Guide",
            "PPL / Upper-Lower Gym Split", "Running Pace Race Predictor", "Couch-to-5K Plan",
            "Yoga Asana Flow Builder", "Posture Check Cue Sheet", "Fever / Temp Log Advice",
            "SpO2 & Resting HR Guide", "Lab Report Plain Explainer", "Prescription Question Prep",
            "Vaccination History Guide", "Dental & Eye Checkup List", "Migraine Trigger Diary Tips",
            "Electrolyte/ORS Ratio Guide", "High-Protein Veg Food List", "Physio Rehab Rep Log Tips",
            "Preventive Health Checkup", "Medical Claim Checklist"
        ),
        "Travel & Maps" to listOf(
            "Budget vs Luxury Trip Cost", "Visa & Embassy Checklist", "Tipping Etiquette by Country",
            "Jet-Lag Sleep Shift Plan", "Carry-On Rule Checker", "EV Charging Cost-per-km",
            "Tyre Pressure Reminder Tips", "Oil & Chain-Lube Log Tips", "Road-Trip Pitstop Planner",
            "Golden-Hour Photo Shotlist", "Camping Gear Checklist", "Bike Long-Ride Toolkit",
            "World Plug-Type Lookup", "Post-Trip Summary Builder"
        ),
        "Family & Pets" to listOf(
            "Shared Family Chores Rota", "RSVP & Guest-List Plan", "Potluck Dish Assignment",
            "Kids Moral Story Custom", "Kids Reward-Stars Plan", "Child Growth Chart Guide",
            "School Timetable Notes", "PTM Questions Checklist", "Senior Big-Text Mode Tips",
            "Pet Toxic-Food Checker", "Kitchen Garden Calendar", "AC/Geyser Service Notes",
            "Fridge Expiry Audit Tips", "Moving-House Box Labels", "Guest Wi-Fi Welcome Card",
            "Renovation Budget Notes", "Laundry Symbol Decoder", "Stain Removal Rescue",
            "Fuse-Box Breaker Map Note", "Return Deadline Tracker", "Heirloom Recipe Book Plan",
            "Childproofing Checklist"
        ),
        "Cooking" to listOf(
            "Jain/Keto/Vegan Recipe Gen", "Baking Pan-Size Converter", "Oven ↔ Air-Fryer Convert",
            "Pressure-Cooker Whistles", "Rice-to-Water Ratio Guide", "Ingredient Swap Finder",
            "Tiffin 5-Day Lunch Planner", "Kids Healthy Snack Swaps", "Packaged Label Decoder",
            "Additive/E-Number Lookup", "Glycemic Index Reference", "Allergy Scanner Tips",
            "Homemade Masala Recipes", "Party Food Quantity Calc", "Freezer-Life Duration List",
            "Safe Defrosting Guide", "Seasonal Produce India"
        ),
        "Media & Design" to listOf(
            "Alt-Text Accessibility Gen", "Reel/Shorts Storyboarder", "B-Roll Creative Ideas",
            "Video Timestamp Planner", "ID-Photo Size Guide India", "SRT Subtitle Shift Guide",
            "Brand Brief Generator", "Poster Copy & Layout", "Wedding Photo Shotlist",
            "YouTube Chapter Formatter", "Thumbnail Hook Critic", "Podcast Pitch Template"
        ),
        "Music & Audio" to listOf(
            "A4=440Hz Tuning Guide", "Binaural Focus Drone Tips", "Song Lyric Rhyme Coach",
            "Music Mood Playlist Gen", "Audio Script Voice Cue", "Noise-Reduction Tips"
        ),
        "Sports & Games" to listOf(
            "Fantasy Cricket Team Tips", "Badminton Drills Plan", "Football Tactics Explainer",
            "Running Marathon Taper", "Table Tennis Serve Drills", "Board-Game Rules Explainer",
            "Interactive RPG Quest", "Team Splitter Generator", "Chess Endgame Puzzles",
            "Party Icebreaker Deck"
        ),
        "Lifestyle & Write" to listOf(
            "ATS Resume Bullet Upgrade", "Job Description Gap Match", "Cover Letter Tailored",
            "LinkedIn About Optimizer", "STAR Interview Answer", "Salary Negotiation Script",
            "Resignation Letter Draft", "Appraisal Achievement Log", "Promotion Case Builder",
            "Late-Payment Reminder", "Client Onboarding Email", "Case-Study Portfolio Draft",
            "Instagram Carousel Split", "X/Threads Viral Format", "WhatsApp Broadcast Copy",
            "Short-Form Hook Library", "30-Day Content Calendar", "Brand Sponsorship Pitch",
            "Audience Poll Questions", "Smart Comment Reply Gen", "Passive-to-Active Voice",
            "Readability Grade Check", "Press Release Template", "Event Invite & RSVP Copy",
            "Notice-Period Email Draft", "Self-Compassion Letter", "CBT Thought Reframe Sheet",
            "Burnout Check Worksheet", "Panic 5-4-3-2-1 Grounding", "90s Anger Cooldown Guide",
            "Sleep 90-Min Cycle Guide", "Quit-Habit Urge Surfing", "Sensory Calm Mode Guide"
        )
    )
}
