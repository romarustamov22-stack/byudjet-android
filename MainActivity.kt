package com.budget.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val DarkGreen = Color(0xFF102D29)
private val Emerald = Color(0xFF20A477)
private val Pale = Color(0xFFF3F6F4)
private val Red = Color(0xFFD65A51)
private val Gold = Color(0xFFD4B66B)

data class Entry(
    val id: Long, val kind: String, val amount: Double, val currency: String,
    val category: String, val source: String, val note: String, val business: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BudgetApp() }
    }
}

@Composable
fun BudgetApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("budget_data", 0) }
    var language by remember { mutableStateOf(prefs.getString("language", "ru") ?: "ru") }
    var page by remember { mutableStateOf("home") }
    var entries by remember {
        mutableStateOf(loadEntries(prefs.getString("entries", "[]") ?: "[]"))
    }
    var amount by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("income") }
    var currency by remember { mutableStateOf("UZS") }
    var source by remember { mutableStateOf("Наличные") }
    var category by remember { mutableStateOf("Зарплата") }
    var note by remember { mutableStateOf("") }
    var businessEntry by remember { mutableStateOf(false) }

    fun save() {
        val n = amount.replace(",", ".").toDoubleOrNull() ?: return
        if (n <= 0.0) return
        entries = listOf(Entry(System.currentTimeMillis(), kind, n, currency, category, source, note, businessEntry)) + entries
        prefs.edit().putString("entries", saveEntries(entries)).apply()
        amount = ""; note = ""; businessEntry = false
    }

    val ru = language == "ru"
    val title = if (ru) "БЮДЖЕТ" else "BYUDJET"
    val nav = if (ru) listOf("Главная", "Доходы", "Расходы", "Статистика", "Бизнес", "Настройки")
              else listOf("Bosh sahifa", "Kirim", "Chiqim", "Statistika", "Biznes", "Sozlamalar")

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Emerald, secondary = Gold, background = Pale, surface = Color.White
    )) {
        Scaffold(
            containerColor = Pale,
            bottomBar = {
                NavigationBar(containerColor = DarkGreen) {
                    val icons = listOf(Icons.Default.Home, Icons.Default.TrendingUp, Icons.Default.TrendingDown,
                        Icons.Default.BarChart, Icons.Default.Store, Icons.Default.Settings)
                    val ids = listOf("home", "income", "expense", "stats", "business", "settings")
                    ids.forEachIndexed { index, id ->
                        NavigationBarItem(
                            selected = page == id, onClick = { if (id == "income" || id == "expense") kind = id; page = id },
                            icon = { Icon(icons[index], contentDescription = nav[index]) },
                            label = { Text(nav[index], maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Emerald, selectedTextColor = Color.White,
                                unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray,
                                indicatorColor = Color(0xFF245448)
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    "home" -> HomePage(entries, ru, title)
                    "income", "expense" -> {
                        OperationPage(
                            ru, kind, amount, { amount = it }, currency, { currency = it },
                            source, { source = it }, category, { category = it },
                            note, { note = it }, businessEntry, { businessEntry = it },
                            { save() }, entries.filter { it.kind == kind }, { entry ->
                                entries = entries.filterNot { it.id == entry.id }
                                prefs.edit().putString("entries", saveEntries(entries)).apply()
                            }
                        )
                    }
                    "stats" -> StatsPage(entries, ru)
                    "business" -> BusinessPage(entries, ru)
                    "settings" -> SettingsPage(ru) {
                        language = it
                        prefs.edit().putString("language", it).apply()
                    }
                }
            }
        }
    }
}

@Composable
fun Header(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().background(DarkGreen).padding(20.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, color = Color(0xFFBFD8CE), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun HomePage(entries: List<Entry>, ru: Boolean, title: String) {
    val currencies = listOf("UZS", "USD", "RUB", "EUR")
    Column(Modifier.fillMaxSize()) {
        Header(title, if (ru) "Все деньги под контролем" else "Barcha pullar nazorat ostida")
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = DarkGreen), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text(if (ru) "ОБЩИЙ БАЛАНС" else "UMUMIY BALANS", color = Color.LightGray)
                        val totalUzs = balance(entries, "UZS")
                        Text("${money(totalUzs)} UZS", color = Emerald, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(if (ru) "Остаток в сумах" else "So‘mdagi qoldiq", color = Color.LightGray)
                    }
                }
            }
            item { Text(if (ru) "Баланс по валютам" else "Valyutalar bo‘yicha balans", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(currencies) { cur ->
                val income = entries.filter { it.currency == cur && it.kind == "income" }.sumOf { it.amount }
                val expense = entries.filter { it.currency == cur && it.kind == "expense" }.sumOf { it.amount }
                Card {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cur, fontWeight = FontWeight.Bold)
                        Text(money(income - expense), color = if (income - expense >= 0) Emerald else Red)
                    }
                }
            }
            item { Text(if (ru) "Последние операции" else "Oxirgi operatsiyalar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(entries.take(8)) { EntryRow(it, ru) }
        }
    }
}

@Composable
fun OperationPage(
    ru: Boolean, kind: String, amount: String, onAmount: (String) -> Unit,
    currency: String, onCurrency: (String) -> Unit, source: String, onSource: (String) -> Unit,
    category: String, onCategory: (String) -> Unit, note: String, onNote: (String) -> Unit,
    business: Boolean, onBusiness: (Boolean) -> Unit, onSave: () -> Unit,
    entries: List<Entry>, onDelete: (Entry) -> Unit
) {
    val income = kind == "income"
    Column(Modifier.fillMaxSize()) {
        Header(if (income) (if (ru) "Доходы" else "Kirim") else (if (ru) "Расходы" else "Chiqim"),
            if (ru) "Добавляй и контролируй операции" else "Operatsiyalarni kiriting va nazorat qiling")
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(if (ru) "Новая операция" else "Yangi operatsiya", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item {
                OutlinedTextField(amount, onAmount, label = { Text(if (ru) "Сумма" else "Miqdor") },
                    modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true)
            }
            item { ChoiceRow(if (ru) "Валюта" else "Valyuta", currency, listOf("UZS", "USD", "RUB", "EUR"), onCurrency) }
            item { ChoiceRow(if (ru) "Откуда / куда" else "Manba", source, listOf("Наличные", "Карта"), onSource) }
            item {
                val categories = if (income) listOf("Зарплата", "Бизнес", "Продажи", "Подарок", "Другое")
                                 else listOf("Продукты", "Транспорт", "Жильё", "Здоровье", "Покупки", "Другое")
                ChoiceRow(if (ru) "Категория" else "Toifa", category, categories, onCategory)
            }
            item { OutlinedTextField(note, onNote, label = { Text(if (ru) "Комментарий (необязательно)" else "Izoh (ixtiyoriy)") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(business, onBusiness)
                    Text(if (ru) "Отнести к бизнесу" else "Biznesga tegishli")
                }
            }
            item {
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth(), enabled = amount.toDoubleOrNull() != null && amount.toDoubleOrNull()!! > 0) {
                    Text(if (ru) "Сохранить операцию" else "Saqlash")
                }
            }
            item { Text(if (ru) "История" else "Tarix", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(entries) { EntryRow(it, ru, onDelete) }
        }
    }
}

@Composable
fun ChoiceRow(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                FilterChip(selected == option, onClick = { onSelect(option) }, label = { Text(option) })
            }
        }
    }
}

@Composable
fun EntryRow(entry: Entry, ru: Boolean, onDelete: ((Entry) -> Unit)? = null) {
    Card {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (entry.kind == "income") Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                contentDescription = null, tint = if (entry.kind == "income") Emerald else Red)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(entry.category, fontWeight = FontWeight.SemiBold)
                Text("${entry.source} · ${entry.currency}${if (entry.business) " · Бизнес" else ""}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                if (entry.note.isNotBlank()) Text(entry.note, style = MaterialTheme.typography.bodySmall)
            }
            Text("${if (entry.kind == "income") "+" else "−"}${money(entry.amount)} ${entry.currency}",
                color = if (entry.kind == "income") Emerald else Red, fontWeight = FontWeight.Bold)
            if (onDelete != null) IconButton(onClick = { onDelete(entry) }) {
                Icon(Icons.Default.Delete, contentDescription = if (ru) "Удалить" else "O‘chirish")
            }
        }
    }
}

@Composable
fun StatsPage(entries: List<Entry>, ru: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Header(if (ru) "Статистика" else "Statistika")
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(listOf("UZS", "USD", "RUB", "EUR")) { cur ->
                val inc = entries.filter { it.currency == cur && it.kind == "income" }.sumOf { it.amount }
                val exp = entries.filter { it.currency == cur && it.kind == "expense" }.sumOf { it.amount }
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text(cur, fontWeight = FontWeight.Bold)
                        Text("${if (ru) "Доходы" else "Kirim"}: ${money(inc)}", color = Emerald)
                        Text("${if (ru) "Расходы" else "Chiqim"}: ${money(exp)}", color = Red)
                        Text("${if (ru) "Разница" else "Farq"}: ${money(inc-exp)}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessPage(entries: List<Entry>, ru: Boolean) {
    val business = entries.filter { it.business }
    val inc = business.filter { it.kind == "income" }.sumOf { it.amount }
    val exp = business.filter { it.kind == "expense" }.sumOf { it.amount }
    Column(Modifier.fillMaxSize()) {
        Header(if (ru) "Бизнес" else "Biznes", if (ru) "Отдельный учёт бизнес-операций" else "Biznes operatsiyalarining alohida hisobi")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card { Column(Modifier.padding(16.dp)) {
                Text(if (ru) "Доходы бизнеса" else "Biznes kirimi", color = Emerald)
                Text(money(inc), style = MaterialTheme.typography.headlineSmall)
            } }
            Card { Column(Modifier.padding(16.dp)) {
                Text(if (ru) "Расходы бизнеса" else "Biznes chiqimi", color = Red)
                Text(money(exp), style = MaterialTheme.typography.headlineSmall)
            } }
            Card { Column(Modifier.padding(16.dp)) {
                Text(if (ru) "Результат (сумма по всем валютам отдельно не пересчитана)" else "Natija (valyutalar alohida hisoblanadi)")
                Text(money(inc-exp), style = MaterialTheme.typography.headlineSmall, color = Emerald)
            } }
            Text(if (ru) "Чтобы операция попала сюда, включи «Отнести к бизнесу» при её добавлении." else "Operatsiya bu yerda ko‘rinishi uchun uni kiritishda biznesga tegishli deb belgilang.")
        }
    }
}

@Composable
fun SettingsPage(ru: Boolean, onLanguage: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(if (ru) "Настройки" else "Sozlamalar")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (ru) "Язык приложения" else "Ilova tili", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(ru, { onLanguage("ru") }, label = { Text("Русский") })
                FilterChip(!ru, { onLanguage("uz") }, label = { Text("O‘zbekcha") })
            }
            Text(if (ru) "Валюты: UZS, USD, RUB, EUR" else "Valyutalar: UZS, USD, RUB, EUR")
            Text(if (ru) "Данные хранятся локально на телефоне." else "Ma’lumotlar telefonda saqlanadi.")
            Text(if (ru) "Резервное копирование добавим в следующей версии." else "Zaxira nusxalash keyingi versiyada qo‘shiladi.")
        }
    }
}

fun balance(entries: List<Entry>, currency: String): Double =
    entries.filter { it.currency == currency }.sumOf { if (it.kind == "income") it.amount else -it.amount }

fun money(value: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US)
    return DecimalFormat("#,##0.##", symbols).format(value)
}

fun saveEntries(entries: List<Entry>): String {
    val array = JSONArray()
    entries.forEach {
        array.put(JSONObject().apply {
            put("id", it.id); put("kind", it.kind); put("amount", it.amount)
            put("currency", it.currency); put("category", it.category); put("source", it.source)
            put("note", it.note); put("business", it.business)
        })
    }
    return array.toString()
}

fun loadEntries(raw: String): List<Entry> = try {
    val array = JSONArray(raw)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        Entry(o.optLong("id"), o.optString("kind"), o.optDouble("amount"),
            o.optString("currency", "UZS"), o.optString("category"), o.optString("source"),
            o.optString("note"), o.optBoolean("business"))
    }
} catch (_: Exception) { emptyList() }
