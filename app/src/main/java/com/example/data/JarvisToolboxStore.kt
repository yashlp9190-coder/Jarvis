package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FavContact(val id: String, val name: String, val phone: String, val relation: String)
data class MedicalId(
    val bloodGroup: String = "",
    val allergies: String = "",
    val conditions: String = "",
    val medications: String = "",
    val emergencyNote: String = ""
)
data class SleepLog(val id: String, val bedTime: String, val wakeTime: String, val hours: Float, val date: String)
data class MoodEntry(val id: String, val mood: String, val note: String, val date: String)
data class MedicineItem(val id: String, val name: String, val dose: String, val hour: Int, val minute: Int, val lastTakenDay: String = "")
data class WorkoutLog(val id: String, val exercise: String, val sets: Int, val reps: Int, val weightKg: Float, val date: String)
data class BookItem(val id: String, val title: String, val totalPages: Int, val currentPage: Int)
data class Flashcard(val id: String, val front: String, val back: String, val mastered: Boolean = false)
data class GroceryItem(val id: String, val name: String, val qty: String, val price: Double, val checked: Boolean = false)
data class FuelLog(val id: String, val vehicle: String, val odoKm: Double, val liters: Double, val cost: Double, val date: String)
data class SystemAlertsConfig(
    val shakeEnabled: Boolean = false,
    val batteryVoiceAlert: Boolean = false,
    val lowBatteryPct: Int = 20,
    val highBatteryPct: Int = 95,
    val chargerGreeting: Boolean = false,
    val bluetoothGreeting: Boolean = false
)

class JarvisToolboxStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_toolbox_v1", Context.MODE_PRIVATE)

    private val _contacts = MutableStateFlow(loadContacts())
    val contacts: StateFlow<List<FavContact>> = _contacts.asStateFlow()

    private val _medicalId = MutableStateFlow(loadMedicalId())
    val medicalId: StateFlow<MedicalId> = _medicalId.asStateFlow()

    private val _waterGlasses = MutableStateFlow(loadWaterGlasses())
    val waterGlasses: StateFlow<Int> = _waterGlasses.asStateFlow()

    private val _waterGoal = MutableStateFlow(prefs.getInt("water_goal", 8).coerceIn(1, 30))
    val waterGoal: StateFlow<Int> = _waterGoal.asStateFlow()

    private val _sleepLogs = MutableStateFlow(loadSleepLogs())
    val sleepLogs: StateFlow<List<SleepLog>> = _sleepLogs.asStateFlow()

    private val _moods = MutableStateFlow(loadMoods())
    val moods: StateFlow<List<MoodEntry>> = _moods.asStateFlow()

    private val _medicines = MutableStateFlow(loadMedicines())
    val medicines: StateFlow<List<MedicineItem>> = _medicines.asStateFlow()

    private val _workouts = MutableStateFlow(loadWorkouts())
    val workouts: StateFlow<List<WorkoutLog>> = _workouts.asStateFlow()

    private val _books = MutableStateFlow(loadBooks())
    val books: StateFlow<List<BookItem>> = _books.asStateFlow()

    private val _flashcards = MutableStateFlow(loadFlashcards())
    val flashcards: StateFlow<List<Flashcard>> = _flashcards.asStateFlow()

    private val _groceries = MutableStateFlow(loadGroceries())
    val groceries: StateFlow<List<GroceryItem>> = _groceries.asStateFlow()

    private val _fuelLogs = MutableStateFlow(loadFuelLogs())
    val fuelLogs: StateFlow<List<FuelLog>> = _fuelLogs.asStateFlow()

    private val _alertsConfig = MutableStateFlow(loadAlertsConfig())
    val alertsConfig: StateFlow<SystemAlertsConfig> = _alertsConfig.asStateFlow()

    private val _tripPlan = MutableStateFlow(prefs.getString("trip_plan", "").orEmpty())
    val tripPlan: StateFlow<String> = _tripPlan.asStateFlow()

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun shortDate(): String = SimpleDateFormat("dd MMM", Locale.US).format(Date())

    // Contacts
    fun addContact(name: String, phone: String, relation: String) {
        val next = listOf(FavContact(UUID.randomUUID().toString(), name.trim(), phone.trim(), relation.trim())) + _contacts.value
        _contacts.value = next
        val arr = JSONArray()
        next.forEach { c -> arr.put(JSONObject().put("id", c.id).put("name", c.name).put("phone", c.phone).put("rel", c.relation)) }
        prefs.edit().putString("contacts", arr.toString()).apply()
    }

    fun deleteContact(id: String) {
        val next = _contacts.value.filterNot { it.id == id }
        _contacts.value = next
        val arr = JSONArray()
        next.forEach { c -> arr.put(JSONObject().put("id", c.id).put("name", c.name).put("phone", c.phone).put("rel", c.relation)) }
        prefs.edit().putString("contacts", arr.toString()).apply()
    }

    private fun loadContacts(): List<FavContact> = parseArray("contacts") { o ->
        FavContact(o.optString("id"), o.optString("name"), o.optString("phone"), o.optString("rel"))
    }

    // Medical ID
    fun saveMedicalId(id: MedicalId) {
        _medicalId.value = id
        val o = JSONObject()
            .put("blood", id.bloodGroup)
            .put("allergies", id.allergies)
            .put("cond", id.conditions)
            .put("meds", id.medications)
            .put("note", id.emergencyNote)
        prefs.edit().putString("medical_id", o.toString()).apply()
    }

    private fun loadMedicalId(): MedicalId = try {
        val raw = prefs.getString("medical_id", null) ?: return MedicalId()
        val o = JSONObject(raw)
        MedicalId(o.optString("blood"), o.optString("allergies"), o.optString("cond"), o.optString("meds"), o.optString("note"))
    } catch (_: Exception) { MedicalId() }

    // Water Intake
    private fun loadWaterGlasses(): Int {
        val savedDay = prefs.getString("water_day", "")
        return if (savedDay == todayKey()) prefs.getInt("water_count", 0) else 0
    }

    fun addWater(delta: Int) {
        val next = (_waterGlasses.value + delta).coerceIn(0, 30)
        _waterGlasses.value = next
        prefs.edit().putString("water_day", todayKey()).putInt("water_count", next).apply()
    }

    fun setWaterGoal(goal: Int) {
        val g = goal.coerceIn(1, 30)
        _waterGoal.value = g
        prefs.edit().putInt("water_goal", g).apply()
    }

    // Sleep Logs
    fun addSleepLog(bed: String, wake: String, hours: Float) {
        val next = listOf(SleepLog(UUID.randomUUID().toString(), bed, wake, hours, shortDate())) + _sleepLogs.value.take(29)
        _sleepLogs.value = next
        val arr = JSONArray()
        next.forEach { s -> arr.put(JSONObject().put("id", s.id).put("bed", s.bedTime).put("wake", s.wakeTime).put("hrs", s.hours.toDouble()).put("date", s.date)) }
        prefs.edit().putString("sleep", arr.toString()).apply()
    }

    fun deleteSleepLog(id: String) {
        val next = _sleepLogs.value.filterNot { it.id == id }
        _sleepLogs.value = next
        val arr = JSONArray()
        next.forEach { s -> arr.put(JSONObject().put("id", s.id).put("bed", s.bedTime).put("wake", s.wakeTime).put("hrs", s.hours.toDouble()).put("date", s.date)) }
        prefs.edit().putString("sleep", arr.toString()).apply()
    }

    private fun loadSleepLogs(): List<SleepLog> = parseArray("sleep") { o ->
        SleepLog(o.optString("id"), o.optString("bed"), o.optString("wake"), o.optDouble("hrs", 0.0).toFloat(), o.optString("date"))
    }

    // Mood Journal
    fun addMood(mood: String, note: String) {
        val next = listOf(MoodEntry(UUID.randomUUID().toString(), mood, note.trim(), shortDate())) + _moods.value.take(49)
        _moods.value = next
        saveMoods(next)
    }

    fun deleteMood(id: String) {
        val next = _moods.value.filterNot { it.id == id }
        _moods.value = next
        saveMoods(next)
    }

    private fun saveMoods(list: List<MoodEntry>) {
        val arr = JSONArray()
        list.forEach { m -> arr.put(JSONObject().put("id", m.id).put("mood", m.mood).put("note", m.note).put("date", m.date)) }
        prefs.edit().putString("moods", arr.toString()).apply()
    }

    private fun loadMoods(): List<MoodEntry> = parseArray("moods") { o ->
        MoodEntry(o.optString("id"), o.optString("mood"), o.optString("note"), o.optString("date"))
    }

    // Medicines
    fun addMedicine(name: String, dose: String, hour: Int, minute: Int): MedicineItem {
        val item = MedicineItem(UUID.randomUUID().toString(), name.trim(), dose.trim(), hour, minute)
        val next = listOf(item) + _medicines.value
        _medicines.value = next
        saveMedicines(next)
        return item
    }

    fun toggleMedicineTaken(id: String) {
        val today = todayKey()
        val next = _medicines.value.map {
            if (it.id == id) it.copy(lastTakenDay = if (it.lastTakenDay == today) "" else today) else it
        }
        _medicines.value = next
        saveMedicines(next)
    }

    fun deleteMedicine(id: String) {
        val next = _medicines.value.filterNot { it.id == id }
        _medicines.value = next
        saveMedicines(next)
    }

    private fun saveMedicines(list: List<MedicineItem>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("name", m.name).put("dose", m.dose).put("h", m.hour).put("m", m.minute).put("day", m.lastTakenDay))
        }
        prefs.edit().putString("medicines", arr.toString()).apply()
    }

    private fun loadMedicines(): List<MedicineItem> = parseArray("medicines") { o ->
        MedicineItem(o.optString("id"), o.optString("name"), o.optString("dose"), o.optInt("h", 9), o.optInt("m", 0), o.optString("day"))
    }

    // Workouts
    fun addWorkout(exercise: String, sets: Int, reps: Int, weightKg: Float) {
        val next = listOf(WorkoutLog(UUID.randomUUID().toString(), exercise.trim(), sets, reps, weightKg, shortDate())) + _workouts.value.take(49)
        _workouts.value = next
        saveWorkouts(next)
    }

    fun deleteWorkout(id: String) {
        val next = _workouts.value.filterNot { it.id == id }
        _workouts.value = next
        saveWorkouts(next)
    }

    private fun saveWorkouts(list: List<WorkoutLog>) {
        val arr = JSONArray()
        list.forEach { w -> arr.put(JSONObject().put("id", w.id).put("ex", w.exercise).put("s", w.sets).put("r", w.reps).put("kg", w.weightKg.toDouble()).put("d", w.date)) }
        prefs.edit().putString("workouts", arr.toString()).apply()
    }

    private fun loadWorkouts(): List<WorkoutLog> = parseArray("workouts") { o ->
        WorkoutLog(o.optString("id"), o.optString("ex"), o.optInt("s", 3), o.optInt("r", 10), o.optDouble("kg", 0.0).toFloat(), o.optString("d"))
    }

    // Books
    fun addBook(title: String, totalPages: Int) {
        val next = listOf(BookItem(UUID.randomUUID().toString(), title.trim(), totalPages.coerceAtLeast(1), 0)) + _books.value
        _books.value = next
        saveBooks(next)
    }

    fun updateBookPage(id: String, page: Int) {
        val next = _books.value.map { if (it.id == id) it.copy(currentPage = page.coerceIn(0, it.totalPages)) else it }
        _books.value = next
        saveBooks(next)
    }

    fun deleteBook(id: String) {
        val next = _books.value.filterNot { it.id == id }
        _books.value = next
        saveBooks(next)
    }

    private fun saveBooks(list: List<BookItem>) {
        val arr = JSONArray()
        list.forEach { b -> arr.put(JSONObject().put("id", b.id).put("t", b.title).put("tot", b.totalPages).put("cur", b.currentPage)) }
        prefs.edit().putString("books", arr.toString()).apply()
    }

    private fun loadBooks(): List<BookItem> = parseArray("books") { o ->
        BookItem(o.optString("id"), o.optString("t"), o.optInt("tot", 100), o.optInt("cur", 0))
    }

    // Flashcards
    fun addFlashcard(front: String, back: String) {
        val next = listOf(Flashcard(UUID.randomUUID().toString(), front.trim(), back.trim())) + _flashcards.value
        _flashcards.value = next
        saveFlashcards(next)
    }

    fun toggleFlashcardMastered(id: String) {
        val next = _flashcards.value.map { if (it.id == id) it.copy(mastered = !it.mastered) else it }
        _flashcards.value = next
        saveFlashcards(next)
    }

    fun deleteFlashcard(id: String) {
        val next = _flashcards.value.filterNot { it.id == id }
        _flashcards.value = next
        saveFlashcards(next)
    }

    private fun saveFlashcards(list: List<Flashcard>) {
        val arr = JSONArray()
        list.forEach { f -> arr.put(JSONObject().put("id", f.id).put("f", f.front).put("b", f.back).put("m", f.mastered)) }
        prefs.edit().putString("flashcards", arr.toString()).apply()
    }

    private fun loadFlashcards(): List<Flashcard> = parseArray("flashcards") { o ->
        Flashcard(o.optString("id"), o.optString("f"), o.optString("b"), o.optBoolean("m", false))
    }

    // Groceries
    fun addGrocery(name: String, qty: String, price: Double) {
        val next = listOf(GroceryItem(UUID.randomUUID().toString(), name.trim(), qty.trim().ifBlank { "1" }, price.coerceAtLeast(0.0))) + _groceries.value
        _groceries.value = next
        saveGroceries(next)
    }

    fun toggleGrocery(id: String) {
        val next = _groceries.value.map { if (it.id == id) it.copy(checked = !it.checked) else it }
        _groceries.value = next
        saveGroceries(next)
    }

    fun deleteGrocery(id: String) {
        val next = _groceries.value.filterNot { it.id == id }
        _groceries.value = next
        saveGroceries(next)
    }

    private fun saveGroceries(list: List<GroceryItem>) {
        val arr = JSONArray()
        list.forEach { g -> arr.put(JSONObject().put("id", g.id).put("n", g.name).put("q", g.qty).put("p", g.price).put("c", g.checked)) }
        prefs.edit().putString("groceries", arr.toString()).apply()
    }

    private fun loadGroceries(): List<GroceryItem> = parseArray("groceries") { o ->
        GroceryItem(o.optString("id"), o.optString("n"), o.optString("q"), o.optDouble("p", 0.0), o.optBoolean("c", false))
    }

    // Fuel Logs
    fun addFuelLog(vehicle: String, odoKm: Double, liters: Double, cost: Double) {
        val next = listOf(FuelLog(UUID.randomUUID().toString(), vehicle.trim().ifBlank { "Vehicle" }, odoKm, liters, cost, shortDate())) + _fuelLogs.value.take(49)
        _fuelLogs.value = next
        saveFuelLogs(next)
    }

    fun deleteFuelLog(id: String) {
        val next = _fuelLogs.value.filterNot { it.id == id }
        _fuelLogs.value = next
        saveFuelLogs(next)
    }

    private fun saveFuelLogs(list: List<FuelLog>) {
        val arr = JSONArray()
        list.forEach { f -> arr.put(JSONObject().put("id", f.id).put("v", f.vehicle).put("o", f.odoKm).put("l", f.liters).put("c", f.cost).put("d", f.date)) }
        prefs.edit().putString("fuel", arr.toString()).apply()
    }

    private fun loadFuelLogs(): List<FuelLog> = parseArray("fuel") { o ->
        FuelLog(o.optString("id"), o.optString("v"), o.optDouble("o", 0.0), o.optDouble("l", 0.0), o.optDouble("c", 0.0), o.optString("d"))
    }

    // System Alerts Config
    fun saveAlertsConfig(cfg: SystemAlertsConfig) {
        _alertsConfig.value = cfg
        val o = JSONObject()
            .put("shake", cfg.shakeEnabled)
            .put("batAlert", cfg.batteryVoiceAlert)
            .put("lowBat", cfg.lowBatteryPct)
            .put("highBat", cfg.highBatteryPct)
            .put("charger", cfg.chargerGreeting)
            .put("bt", cfg.bluetoothGreeting)
        prefs.edit().putString("sys_alerts", o.toString()).apply()
    }

    private fun loadAlertsConfig(): SystemAlertsConfig = try {
        val raw = prefs.getString("sys_alerts", null) ?: return SystemAlertsConfig()
        val o = JSONObject(raw)
        SystemAlertsConfig(
            shakeEnabled = o.optBoolean("shake", false),
            batteryVoiceAlert = o.optBoolean("batAlert", false),
            lowBatteryPct = o.optInt("lowBat", 20),
            highBatteryPct = o.optInt("highBat", 95),
            chargerGreeting = o.optBoolean("charger", false),
            bluetoothGreeting = o.optBoolean("bt", false)
        )
    } catch (_: Exception) { SystemAlertsConfig() }

    // Trip Plan
    fun saveTripPlan(text: String) {
        _tripPlan.value = text
        prefs.edit().putString("trip_plan", text).apply()
    }

    fun reloadAll() {
        _contacts.value = loadContacts()
        _medicalId.value = loadMedicalId()
        _waterGlasses.value = loadWaterGlasses()
        _waterGoal.value = prefs.getInt("water_goal", 8).coerceIn(1, 30)
        _sleepLogs.value = loadSleepLogs()
        _moods.value = loadMoods()
        _medicines.value = loadMedicines()
        _workouts.value = loadWorkouts()
        _books.value = loadBooks()
        _flashcards.value = loadFlashcards()
        _groceries.value = loadGroceries()
        _fuelLogs.value = loadFuelLogs()
        _alertsConfig.value = loadAlertsConfig()
        _tripPlan.value = prefs.getString("trip_plan", "").orEmpty()
    }

    private fun <T> parseArray(key: String, mapper: (JSONObject) -> T): List<T> = try {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            arr.optJSONObject(idx)?.let(mapper)
        }
    } catch (_: Exception) { emptyList() }
}
