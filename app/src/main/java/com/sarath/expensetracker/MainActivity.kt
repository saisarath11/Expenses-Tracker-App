package com.sarath.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sarath.expensetracker.ui.theme.ExpenseTrackerTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import android.view.ViewGroup
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import androidx.compose.foundation.layout.height

data class Transaction(
    val id: String = "",
    val type: String = "",
    val amount: Int = 0,
    val date: String = "",
    val category: String = ""
)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ExpenseTrackerTheme {
                LoginScreen()
            }
        }
    }
}

@Composable
fun LoginScreen() {
    val auth = FirebaseAuth.getInstance()
    var message by remember { mutableStateOf("") }
    var isLoggedIn by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    if (isLoggedIn) {
        DashboardScreen(
            onLogout = {
                FirebaseAuth.getInstance().signOut()
                isLoggedIn = false
            }
        )
    } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Expense Tracker",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            message = if (task.isSuccessful) {
                                "Registration Successful!"
                            } else {
                                task.exception?.message ?: "Registration Failed"
                            }
                        }
                }
            ) {
                Text("Register")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                isLoggedIn = true
                                message = "Login Successful!"
                            } else {
                                message = task.exception?.message ?: "Login Failed"
                            }
                        }
                }
            ) {
                Text("Login")
            }
            Spacer(modifier = Modifier.height(20.dp))

            Text(text = message)
        }
    }
}
@Composable
fun DashboardScreen(onLogout: () -> Unit) {

    var income by remember { mutableStateOf(0) }
    var expense by remember { mutableStateOf(0) }
    var amount by remember { mutableStateOf("") }
    var selectedFilter by remember {
        mutableStateOf("All Time")
    }
    var filter by remember {
        mutableStateOf("All")
    }
    var editingId by remember {
        mutableStateOf("")
    }
    var editAmount by remember {
        mutableStateOf("")
    }
    var darkMode by remember {
        mutableStateOf(false)
    }
    var category by remember {
        mutableStateOf("options")
    }
    var expanded by remember {
        mutableStateOf(false)
    }
    var transactions by remember {
        mutableStateOf(listOf<Transaction>())
    }
    var searchText by remember {
        mutableStateOf("")
    }
    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser
    val userEmail = currentUser?.email ?: "Unknown User"

    LaunchedEffect(Unit) {

        db.collection("transactions")
            .get()
            .addOnSuccessListener { result ->

                val loadedTransactions = mutableListOf<Transaction>()

                var totalIncome = 0
                var totalExpense = 0
                for (document in result) {

                    val type = document.getString("type") ?: ""
                    val amount = document.getLong("amount")?.toInt() ?: 0
                    val date = document.getString("date") ?: ""
                    val category = document.getString("category") ?: ""

                    loadedTransactions.add(
                        Transaction(
                            id = document.id,
                            type = type,
                            amount = amount,
                            date = date,
                            category = category
                        )
                    )

                    if (type == "Income") {
                        totalIncome += amount
                    } else {
                        totalExpense += amount
                    }
                }
                income = totalIncome
                expense = totalExpense
                transactions = loadedTransactions

            }
    }
    val balance = income - expense
    val totalTransactions = transactions.size
    val achievements = mutableListOf<String>()

    if (totalTransactions >= 1) {
        achievements.add("🏅 First Transaction")
    }

    if (totalTransactions >= 10) {
        achievements.add("🏅 10 Transactions Completed")
    }

    if (income - expense >= 5000) {
        achievements.add("🏅 Saved More Than ₹5000")
    }

    val healthScore = if (income > 0) {
        ((balance.toFloat() / income) * 100).toInt()
            .coerceIn(0, 100)
    } else {
        0
    }
    if (healthScore >= 80) {
        achievements.add("🏅 Excellent Financial Health")
    }

    val expenseSummary = mutableMapOf<String, Int>()

    transactions.forEach { transaction ->

        if (transaction.type == "Expense") {

            expenseSummary[transaction.category] =
                (expenseSummary[transaction.category] ?: 0) +
                        transaction.amount
        }
    }
    val totalExpenseAmount =
        expenseSummary.values.sum()

    val topCategory = expenseSummary.maxByOrNull { it.value }
    val monthlyIncome = income
    val monthlyExpense = expense
    val monthlyBalance = balance
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (darkMode)
                    Color.DarkGray
                else
                    Color.White
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "💰 Expense Tracker Dashboard",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "👤 User Profile",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("Email: $userEmail")

                Spacer(modifier = Modifier.height(5.dp))

                Text("Transactions: $totalTransactions")

                Spacer(modifier = Modifier.height(5.dp))

                Text("Total Income: ₹$income")

                Spacer(modifier = Modifier.height(5.dp))

                Text("Total Expense: ₹$expense")
            }
        }

        Button(
            onClick = {
                darkMode = !darkMode
            }
        ) {
            Text(
                if (darkMode)
                    "☀ Light Mode"
                else
                    "🌙 Dark Mode"
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Achievements",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))
        achievements.forEach { achievement ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {

                Text(
                    text = achievement,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Enter Amount") }
        )
        Box {

            Button(
                onClick = {
                    expanded = true
                }
            ) {
                Text(category)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {

                DropdownMenuItem(
                    text = { Text("Salary") },
                    onClick = {
                        category = "Salary"
                        expanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("Food") },
                    onClick = {
                        category = "Food"
                        expanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("Travel") },
                    onClick = {
                        category = "Travel"
                        expanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("Shopping") },
                    onClick = {
                        category = "Shopping"
                        expanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("Bills") },
                    onClick = {
                        category = "Bills"
                        expanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("Other") },
                    onClick = {
                        category = "Other"
                        expanded = false
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "Balance: ₹$balance",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Financial Analytics",
                    style = MaterialTheme.typography.titleLarge
                )
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text("Income : ₹$income")
                        Spacer(modifier = Modifier.height(5.dp))

                        Text("Expense : ₹$expense")
                        Spacer(modifier = Modifier.height(5.dp))

                        Text("Balance : ₹$balance")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFDFFFE0)
                    )
                ) {
                    Text(
                        text = "Income: ₹$income",
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFE0E0)
                    )
                ) {
                    Text(
                        text = "Expense: ₹$expense",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (amount.isNotEmpty()) {
                    val value = amount.toInt()

                    income += value
                    val currentDate = SimpleDateFormat(
                        "dd-MM-yyyy HH:mm",
                        Locale.getDefault()
                    ).format(Date())

                    val docRef = db.collection("transactions").document()

                    docRef.set(
                        hashMapOf(
                            "type" to "Income",
                            "amount" to value,
                            "date" to currentDate,
                            "category" to category
                        )
                    )
                    transactions = transactions + Transaction(
                        id = docRef.id,
                        type = "Income",
                        amount = value,
                        date = currentDate,
                        category = category
                    )
                    amount = ""
                }
            }
        ) {
            Text("Add Income")
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                if (amount.isNotEmpty()) {
                    val value = amount.toInt()

                    expense += value
                    val currentDate = SimpleDateFormat(
                        "dd-MM-yyyy HH:mm",
                        Locale.getDefault()
                    ).format(Date())

                    val docRef = db.collection("transactions").document()

                    docRef.set(
                        hashMapOf(
                            "type" to "Expense",
                            "amount" to value,
                            "date" to currentDate,
                            "category" to category
                        )
                    )

                    transactions = transactions + Transaction(
                        id = docRef.id,
                        type = "Expense",
                        amount = value,
                        date = currentDate,
                        category = category
                    )

                    amount = ""
                }
            }
        ) {
            Text("Add Expense")
        }
        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Search Transaction") }
        )
        if (editingId.isNotEmpty()) {

            OutlinedTextField(
                value = editAmount,
                onValueChange = {
                    editAmount = it
                },
                label = {
                    Text("New Amount")
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {

                    val newAmount = editAmount.toInt()

                    db.collection("transactions")
                        .document(editingId)
                        .update(
                            "amount",
                            newAmount
                        )

                    transactions = transactions.map {

                        if (it.id == editingId) {

                            it.copy(amount = newAmount)

                        } else {

                            it
                        }
                    }

                    editingId = ""
                    editAmount = ""
                }
            ) {
                Text("Save Changes")
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
        Text(
            text = "Filter Transactions",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Button(
                onClick = { filter = "All" }
            ) {
                Text("All")
            }

            Button(
                onClick = { filter = "Income" }
            ) {
                Text("Income")
            }

            Button(
                onClick = { filter = "Expense" }
            ) {
                Text("Expense")
            }
        }
        Text(
            text = "Filter Day/Month",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {

            Button(
                onClick = {
                    selectedFilter = "All Time"
                }
            ) {
                Text("All")
            }

            Button(
                onClick = {
                    selectedFilter = "Today"
                }
            ) {
                Text("Today")
            }

            Button(
                onClick = {
                    selectedFilter = "Month"
                }
            ) {
                Text("Month")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Recent Transactions",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))
        val filteredTransactions = when (filter) {

            "Income" -> transactions.filter {
                it.type == "Income"
            }

            "Expense" -> transactions.filter {
                it.type == "Expense"
            }

            else -> transactions
        }

        val displayTransactions = when (selectedFilter) {

            "Today" -> {

                val today = SimpleDateFormat(
                    "dd-MM-yyyy",
                    Locale.getDefault()
                ).format(Date())

                filteredTransactions.filter {
                    it.date.startsWith(today)
                }
            }

            "Month" -> {

                val currentMonth = SimpleDateFormat(
                    "MM-yyyy",
                    Locale.getDefault()
                ).format(Date())

                filteredTransactions.filter {

                    val transactionMonth =
                        it.date.substring(3, 10)

                    transactionMonth == currentMonth
                }
            }

            else -> filteredTransactions
        }


        displayTransactions
            .filter {
                it.type.contains(
                    searchText,
                    ignoreCase = true
                )
            }
            .forEachIndexed { index, item ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {

                    Text(
                        text = "${item.category} - ₹${item.amount}"
                    )

                    Text(
                        text = item.date,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = {
                        editingId = item.id
                        editAmount = item.amount.toString()
                    }
                ) {
                    Text("Edit")
                }

                Button(
                    onClick = {

                        if (item.type == "Income") {
                            income -= item.amount
                        } else {
                            expense -= item.amount
                        }

                        db.collection("transactions")
                            .document(item.id)
                            .delete()

                        transactions =
                            transactions.filterIndexed { i, _ ->
                                i != index
                            }
                    }
                ) {
                    Text("Delete")
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Financial Health Score",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "$healthScore / 100",
                    style = MaterialTheme.typography.headlineMedium
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = when {
                        healthScore >= 80 ->
                            "Excellent Saving Habits"

                        healthScore >= 60 ->
                            "Good Financial Management"

                        healthScore >= 40 ->
                            "Needs Improvement"

                        else ->
                            "High Spending Detected"
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Top Spending Category",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (topCategory != null) {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(16.dp)
                ) {

                    Text(
                        text = "🏆 ${topCategory.key}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "₹${topCategory.value}"
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Expense Summary",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))
        expenseSummary.forEach { (category, total) ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(category)

                    Text("₹$total")
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Monthly Report",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text("Income : ₹$monthlyIncome")

                Spacer(modifier = Modifier.height(5.dp))

                Text("Expense : ₹$monthlyExpense")

                Spacer(modifier = Modifier.height(5.dp))

                Text("Balance : ₹$monthlyBalance")

                Spacer(modifier = Modifier.height(10.dp))

                if (topCategory != null) {

                    Text(
                        text = "Top Category : ${topCategory.key}"
                    )

                    Text(
                        text = "Amount : ₹${topCategory.value}"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Expense Analytics",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))

        expenseSummary.forEach { (category, amount) ->

            val percentage =
                if (totalExpenseAmount > 0)
                    (amount * 100) / totalExpenseAmount
                else
                    0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(category)

                    Text(
                        "₹$amount ($percentage%)"
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Pie Chart Analytics",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text("Categories: ${expenseSummary.size}")

        PieChartScreen(expenseSummary)

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {

                db.collection("transactions")
                    .get()
                    .addOnSuccessListener { result ->

                        for (document in result) {

                            db.collection("transactions")
                                .document(document.id)
                                .delete()
                        }

                        transactions = emptyList()
                        income = 0
                        expense = 0
                    }
            }
        ) {
            Text("Clear All Transactions")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                onLogout()
            }
        ) {
            Text("Logout")
        }
    }
}
@Composable
fun PieChartScreen(
    expenseSummary: Map<String, Int>
) {

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        factory = { context ->
            PieChart(context)
        },
        update = { chart ->

            val entries = ArrayList<PieEntry>()

            expenseSummary.forEach { (category, amount) ->
                entries.add(
                    PieEntry(
                        amount.toFloat(),
                        category
                    )
                )
            }

            val dataSet = PieDataSet(entries, "Expenses")
            dataSet.valueTextColor = android.graphics.Color.BLACK
            dataSet.valueTextSize = 16f

            dataSet.colors = listOf(
                android.graphics.Color.GREEN,
                android.graphics.Color.BLUE,
                android.graphics.Color.RED,
                android.graphics.Color.MAGENTA
            )

            val pieData = PieData(dataSet)

            pieData.setValueTextSize(14f)

            chart.data = pieData
            chart.setEntryLabelColor(android.graphics.Color.BLACK)
            chart.setEntryLabelTextSize(14f)
            chart.setUsePercentValues(true)

            chart.centerText = "Expenses"
            chart.setCenterTextColor(android.graphics.Color.BLACK)
            chart.setCenterTextSize(18f)


            chart.animateY(1000)

            chart.description.isEnabled = false

            chart.legend.isEnabled = true

            chart.setEntryLabelTextSize(12f)

            dataSet.valueTextColor = android.graphics.Color.BLACK
            dataSet.valueTextSize = 16f

            chart.setEntryLabelColor(android.graphics.Color.BLACK)
            chart.setEntryLabelTextSize(14f)

            chart.setCenterTextColor(android.graphics.Color.BLACK)
            chart.setCenterTextSize(18f)

            chart.description.isEnabled = false
            chart.legend.isEnabled = true

            chart.invalidate()
        }
    )
}