
package com.example.take_meds
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.take_meds.ui.theme.Take_MedsTheme

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import kotlinx.coroutines.launch
import com.example.take_meds.data.AppDatabase
import com.example.take_meds.data.Patient
import com.example.take_meds.data.PatientRepository

import com.example.take_meds.data.DoseScheduler
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.take_meds.data.Medicine
import com.example.take_meds.data.MedicineRepository
import com.example.take_meds.data.DoseSchedule
import com.example.take_meds.data.DoseScheduleRepository
import com.example.take_meds.data.IntakeRecord
import com.example.take_meds.data.DoseTask
import com.example.take_meds.data.MedicineDao
import com.example.take_meds.data.PatientDao
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


import android.app.TimePickerDialog

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.take_meds.notifications.NotificationHelper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import android.widget.Toast

import android.content.Context
import com.example.take_meds.data.DoseTaskDao
import com.example.take_meds.notifications.AlarmScheduler
import java.util.Calendar

private val Green = Color(0xFF287A59)
private val LightGreen = Color(0xFFEAF4EE)
private val Dark = Color(0xFF20352C)
private val Muted = Color(0xFF78877E)
private val Page = Color(0xFFF7F9F7)

private val SurfaceColor = Color.White



class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) {
            // Permission result handled by Android.
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create notification channel.
        NotificationHelper.createNotificationChannel(this)

        // Request notification permission on Android 13+.
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        setContent {
            Take_MedsTheme {
                MedicineApp()
            }
        }
    }

    private val exactAlarmPermissionLauncher =
        registerForActivityResult(
            StartActivityForResult()
        ) {
            if (AlarmScheduler.canScheduleExactAlarms(this)) {
                Toast.makeText(
                    this,
                    "Exact alarm permission granted",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Exact alarm permission not granted",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !AlarmScheduler.canScheduleExactAlarms(this)
        ) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:$packageName")
            )

            exactAlarmPermissionLauncher.launch(intent)
        }
    }
}


private suspend fun schedulePendingReminders(
    context: Context,
    taskDao: DoseTaskDao,
    patientId: Int
): Int {

    val startCalendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val startOfDay = startCalendar.timeInMillis

    val endCalendar = startCalendar.clone() as Calendar
    endCalendar.add(Calendar.DAY_OF_YEAR, 1)

    val endOfDay = endCalendar.timeInMillis

    val tasks = taskDao.getTasksForDay(
        patientId,
        startOfDay,
        endOfDay
    )

    var scheduledCount = 0

    tasks.forEach { task ->

        if (task.status == "PENDING") {

            val success =
                AlarmScheduler.scheduleTaskReminder(
                    context = context,
                    task = task
                )

            if (success) {
                scheduledCount++
            }
        }
    }

    return scheduledCount
}

@Composable
fun MedicineApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "Home", "Patients", "Medicines", "Schedule", "History"
    )

    Scaffold(
        containerColor = Page,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White
            ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Text(
                                listOf("⌂", "♙", "✚", "▦", "◷")[index],
                                fontSize = 21.sp
                            )
                        },
                        label = {
                            Text(title, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Green,
                            selectedTextColor = Green,
                            indicatorColor = LightGreen,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    onPatientsClick = { selectedTab = 1 },
                    onHistoryClick = { selectedTab = 4 }
                )
                1 -> PatientsScreen()
                2 -> MedicinesScreen()
                3 -> ScheduleScreen()
                4 -> HistoryScreen()
            }
        }
    }
}


@Composable
fun DashboardScreen(
    onPatientsClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val taskDao = database.doseTaskDao()
    val patientRepository = remember { PatientRepository(database.patientDao()) }
    val medicineRepository = remember { MedicineRepository(database.medicineDao()) }
    val pendingTasks by taskDao.observeAllPendingTasks().collectAsState(initial = emptyList())
    val patients by patientRepository.allPatients.collectAsState(initial = emptyList())
    val medicines by medicineRepository.getAllMedicines().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var taskForCompletion by remember { mutableStateOf<DoseTask?>(null) }

    val completedToday = remember { mutableIntStateOf(0) }
    val todayTasks = pendingTasks.filter {
        val cal = Calendar.getInstance().apply { timeInMillis = it.originalScheduledAt }
        val now = Calendar.getInstance()
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MEDI ORGANIZER", color = Green, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Good morning!", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Dark)
                    Text("Manage your family's medicine routine", color = Muted, fontSize = 13.sp)
                }
                Surface(shape = CircleShape, color = Color.White) {
                    Text("🔔", modifier = Modifier.padding(13.dp), fontSize = 20.sp)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Green)) {
                Column(Modifier.padding(20.dp)) {
                    Text("PENDING DOSES", color = Color.White.copy(alpha = .8f), fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(14.dp))
                    Text("${pendingTasks.size}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("doses waiting to be recorded", color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                }
            }
        }
        item {
            SectionHeader("Pending doses", "History", onHistoryClick)
            Spacer(Modifier.height(8.dp))
            if (pendingTasks.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Text("No pending doses. Your scheduled doses will appear here.",
                        modifier = Modifier.padding(16.dp), color = Muted, fontSize = 13.sp)
                }
            }
        }
        items(pendingTasks.size) { index ->
            val task = pendingTasks[index]
            val patientName = patients.firstOrNull { it.id == task.patientId }?.name ?: "Patient"
            Card(colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    BottleCircle(Color(0xFF287A59))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("$patientName · ${task.scheduledBottleName}", color = Dark, fontWeight = FontWeight.Bold)
                        Text("${task.globulesRequired} globules · ${formatDoseTime(task.scheduledAt)}",
                            color = Muted, fontSize = 12.sp)
                        Text("Round ${task.roundNumber} · Dose ${task.sequenceNumber}", color = Muted, fontSize = 11.sp)
                    }
                    Button(onClick = { taskForCompletion = task },
                        colors = ButtonDefaults.buttonColors(containerColor = Green), contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Taken", fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            SectionHeader("Patient profiles", "View all", onPatientsClick)
            Spacer(Modifier.height(10.dp))
            if (patients.isEmpty()) Text("Add a patient to get started.", color = Muted)
            patients.forEach { patient ->
                val count = medicines.count { it.patientId == patient.id }
                PatientCard(patient.name.take(1).uppercase(), patient.name,
                    "$count medicine bottles", Color(0xFFE7B936))
                Spacer(Modifier.height(8.dp))
            }
        }
        item {
            Text("Your family's health routine, organized.", color = Muted, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }

    taskForCompletion?.let { task ->
        val patientMedicines = medicines.filter { it.patientId == task.patientId }
        var selectedMedicineId by remember(task.id) { mutableIntStateOf(task.scheduledMedicineId) }
        var globulesText by remember(task.id) { mutableStateOf(task.globulesRequired.toString()) }
        var medicineMenu by remember(task.id) { mutableStateOf(false) }
        val selectedMedicine = patientMedicines.firstOrNull { it.id == selectedMedicineId }
        AlertDialog(
            onDismissRequest = { taskForCompletion = null },
            title = { Text("Record actual intake") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select the bottle actually taken. This is what will be saved in history.", color = Muted, fontSize = 13.sp)
                    Box {
                        OutlinedButton(onClick = { medicineMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedMedicine?.bottleName ?: "Select bottle")
                        }
                        DropdownMenu(expanded = medicineMenu, onDismissRequest = { medicineMenu = false }) {
                            patientMedicines.forEach { medicine ->
                                DropdownMenuItem(text = { Text(medicine.bottleName) }, onClick = {
                                    selectedMedicineId = medicine.id
                                    medicineMenu = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(value = globulesText, onValueChange = { value ->
                        if (value.length <= 3 && value.all(Char::isDigit)) globulesText = value
                    }, label = { Text("Globules actually taken") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = selectedMedicine != null && (globulesText.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        val medicine = selectedMedicine ?: return@TextButton
                        scope.launch {
                            val scheduler = DoseScheduler(database, database.medicineDao(), database.doseScheduleDao(), taskDao, database.intakeRecordDao())
                            val nextTask = scheduler.recordTakenAndScheduleNext(
                                taskId = task.id,
                                actualMedicineId = medicine.id,
                                actualBottleName = medicine.bottleName,
                                globulesTaken = globulesText.toInt()
                            )
                            AlarmScheduler.cancelReminder(context, task.id)
                            if (nextTask != null) AlarmScheduler.scheduleTaskReminder(context, nextTask)
                            taskForCompletion = null
                            Toast.makeText(context, "Dose recorded in history", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Save intake", color = Green) }
            },
            dismissButton = { TextButton(onClick = { taskForCompletion = null }) { Text("Cancel") } }
        )
    }
}

private fun formatDoseTime(timeMillis: Long): String =
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timeMillis))

@Composable
fun OverviewItem(value: String, label: String) {
    Column {
        Text(
            value,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 11.sp
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    action: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Dark
        )
        TextButton(onClick = onClick) {
            Text(action, color = Green)
        }
    }
}

@Composable
fun PatientCard(
    initial: String,
    name: String,
    details: String,
    accent: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(17.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.15f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        initial,
                        color = accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.Bold, color = Dark)
                Text(details, color = Muted, fontSize = 12.sp)
            }
            Text("›", fontSize = 27.sp, color = Muted)
        }
    }
}

@Composable
fun BottleCircle(color: Color) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .background(color, RoundedCornerShape(5.dp))
        )
    }
}


@Composable
fun PatientsScreen() {
    val context = LocalContext.current

    val repository = remember {
        PatientRepository(
            AppDatabase.getDatabase(context).patientDao()
        )
    }

    val patients by repository.allPatients.collectAsState(
        initial = emptyList()
    )

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val repository = remember(database) {
        PatientRepository(database.patientDao())
    }

    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPatient by remember { mutableStateOf<Patient?>(null) }
    var deletingPatient by remember { mutableStateOf<Patient?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Patients",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Dark
        )

        Text(
            "Manage individual patient profiles",
            color = Muted,
            fontSize = 13.sp
        )

        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            )
        ) {
            Text("+ Add patient")
        }

        Text(
            "${patients.size} patient profiles",
            color = Muted,
            fontSize = 13.sp
        )

        if (patients.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = SurfaceColor
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(25.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("👤", fontSize = 36.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "No patients added yet",
                        fontWeight = FontWeight.Bold,
                        color = Dark
                    )
                    Text(
                        "Add your first patient to get started.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            patients.forEach { patient ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceColor
                    ),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = LightGreen,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        patient.name.firstOrNull()
                                            ?.uppercase() ?: "?",
                                        color = Green,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.width(13.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    patient.name,
                                    color = Dark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )

                                Text(
                                    buildString {
                                        if (patient.relationship.isNotBlank()) {
                                            append(patient.relationship)
                                        }
                                        if (patient.age != null) {
                                            if (isNotEmpty()) append(" · ")
                                            append("${patient.age} years")
                                        }
                                    }.ifBlank { "Patient profile" },
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Muted.copy(alpha = 0.2f)
                        )

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    editingPatient = patient
                                }
                            ) {
                                Text("Edit", color = Green)
                            }

                            TextButton(
                                onClick = {
                                    deletingPatient = patient
                                }
                            ) {
                                Text(
                                    "Delete",
                                    color = Color(0xFFD65A5A)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingPatient != null) {
        PatientFormDialog(
            patient = editingPatient,
            onDismiss = {
                showAddDialog = false
                editingPatient = null
            },
            onSave = { patient ->
                scope.launch {
                    if (editingPatient == null) {
                        repository.addPatient(patient)
                    } else {
                        repository.updatePatient(patient)
                    }

                    showAddDialog = false
                    editingPatient = null
                }
            }
        )
    }

    deletingPatient?.let { patient ->
        AlertDialog(
            onDismissRequest = {
                deletingPatient = null
            },
            title = {
                Text("Delete patient?")
            },
            text = {
                Text(
                    "Are you sure you want to delete ${patient.name}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.deletePatient(patient)
                            deletingPatient = null
                        }
                    }
                ) {
                    Text("Delete", color = Color(0xFFD65A5A))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deletingPatient = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
fun PatientFormDialog(
    patient: Patient?,
    onDismiss: () -> Unit,
    onSave: (Patient) -> Unit
) {
    var name by remember(patient?.id) {
        mutableStateOf(patient?.name ?: "")
    }

    var age by remember(patient?.id) {
        mutableStateOf(patient?.age?.toString() ?: "")
    }

    var relationship by remember(patient?.id) {
        mutableStateOf(patient?.relationship ?: "")
    }

    val validAge = age.isBlank() ||
            (age.toIntOrNull()?.let { it in 0..120 } == true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (patient == null) "Add patient"
                else "Edit patient"
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Patient name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = age,
                    onValueChange = {
                        if (it.length <= 3 && it.all(Char::isDigit)) {
                            age = it
                        }
                    },
                    label = { Text("Age (optional)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    isError = !validAge
                )

                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text("Relationship (e.g. Mother, Self)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && validAge,
                onClick = {
                    onSave(
                        Patient(
                            id = patient?.id ?: 0,
                            name = name.trim(),
                            age = age.toIntOrNull(),
                            relationship = relationship.trim(),
                            createdAt = patient?.createdAt
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            ) {
                Text("Save", color = Green)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}



@Composable
fun MedicinesScreen() {
    val context = LocalContext.current

    val patientRepository = remember {
        PatientRepository(
            AppDatabase.getDatabase(context).patientDao()
        )
    }

    val medicineRepository = remember {
        MedicineRepository(
            AppDatabase.getDatabase(context).medicineDao()
        )
    }

    val patients by patientRepository.allPatients.collectAsState(
        initial = emptyList()
    )

    val medicines by medicineRepository.getAllMedicines()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingMedicine by remember {
        mutableStateOf<Medicine?>(null)
    }
    var deletingMedicine by remember {
        mutableStateOf<Medicine?>(null)
    }

    var selectedPatientId by remember {
        mutableIntStateOf(-1)
    }

    val visibleMedicines = medicines.filter {
        selectedPatientId == -1 ||
                it.patientId == selectedPatientId
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Medicines",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Dark
        )

        Text(
            "Manage prescribed medicine bottles",
            color = Muted,
            fontSize = 13.sp
        )

        Button(
            onClick = { showAddDialog = true },
            enabled = patients.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            )
        ) {
            Text("+ Add medicine")
        }

        if (patients.isEmpty()) {
            Text(
                "Please add a patient first.",
                color = Muted
            )
        } else {
            Text(
                "Filter by patient",
                color = Dark,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedPatientId == -1,
                    onClick = { selectedPatientId = -1 },
                    label = { Text("All") }
                )

                patients.forEach { patient ->
                    FilterChip(
                        selected = selectedPatientId == patient.id,
                        onClick = {
                            selectedPatientId = patient.id
                        },
                        label = { Text(patient.name) }
                    )
                }
            }

            Text(
                "${visibleMedicines.size} medicine bottles",
                color = Muted,
                fontSize = 13.sp
            )

            if (visibleMedicines.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceColor
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💊", fontSize = 35.sp)
                        Text(
                            "No medicines added",
                            color = Dark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Add a medicine bottle to get started.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            visibleMedicines.forEach { medicine ->
                val patientName = patients.find {
                    it.id == medicine.patientId
                }?.name ?: "Unknown patient"

                val bottleColor = Color(
                    medicine.bottleColor.toInt()
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceColor
                    ),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BottleCircle(bottleColor)

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    medicine.bottleName,
                                    color = Dark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )

                                Text(
                                    "$patientName · ${medicine.globulesPerDose} globules",
                                    color = Muted,
                                    fontSize = 12.sp
                                )

                                if (medicine.medicineName.isNotBlank()) {
                                    Text(
                                        medicine.medicineName,
                                        color = Muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        if (medicine.instructions.isNotBlank()) {
                            Spacer(Modifier.height(9.dp))
                            Text(
                                medicine.instructions,
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = Muted.copy(alpha = 0.2f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    editingMedicine = medicine
                                }
                            ) {
                                Text("Edit", color = Green)
                            }

                            TextButton(
                                onClick = {
                                    deletingMedicine = medicine
                                }
                            ) {
                                Text(
                                    "Delete",
                                    color = Color(0xFFD65A5A)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingMedicine != null) {
        MedicineFormDialog(
            patients = patients,
            medicine = editingMedicine,
            onDismiss = {
                showAddDialog = false
                editingMedicine = null
            },
            onSave = { medicine ->
                scope.launch {
                    if (editingMedicine == null) {
                        medicineRepository.addMedicine(medicine)
                    } else {
                        medicineRepository.updateMedicine(medicine)
                    }

                    showAddDialog = false
                    editingMedicine = null
                }
            }
        )
    }

    deletingMedicine?.let { medicine ->
        AlertDialog(
            onDismissRequest = {
                deletingMedicine = null
            },
            title = { Text("Delete medicine?") },
            text = {
                Text("Delete ${medicine.bottleName}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            medicineRepository.deleteMedicine(medicine)
                            deletingMedicine = null
                        }
                    }
                ) {
                    Text(
                        "Delete",
                        color = Color(0xFFD65A5A)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingMedicine = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MedicineFormDialog(
    patients: List<Patient>,
    medicine: Medicine?,
    onDismiss: () -> Unit,
    onSave: (Medicine) -> Unit
) {
    var patientId by remember(medicine?.id) {
        mutableIntStateOf(
            medicine?.patientId ?: patients.firstOrNull()?.id ?: 0
        )
    }

    var bottleName by remember(medicine?.id) {
        mutableStateOf(medicine?.bottleName ?: "")
    }

    var medicineName by remember(medicine?.id) {
        mutableStateOf(medicine?.medicineName ?: "")
    }

    var globules by remember(medicine?.id) {
        mutableStateOf(
            medicine?.globulesPerDose?.toString() ?: "4"
        )
    }

    var instructions by remember(medicine?.id) {
        mutableStateOf(medicine?.instructions ?: "")
    }

    var bottleColor by remember(medicine?.id) {
        mutableLongStateOf(
            medicine?.bottleColor ?: 0xFFE7B936L
        )
    }

    var patientMenuExpanded by remember { mutableStateOf(false) }

    val colors = listOf(
        "Yellow" to 0xFFE7B936L,
        "Blue" to 0xFF3977D5L,
        "Red" to 0xFFD65A5AL,
        "Green" to 0xFF3C9A65L,
        "White" to 0xFFE0E0E0L,
        "Purple" to 0xFF9561C9L,
        "Orange" to 0xFFE88B35L
    )

    val selectedPatient = patients.find {
        it.id == patientId
    }

    val validGlobules = globules.toIntOrNull()?.let {
        it > 0 && it <= 100
    } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (medicine == null) "Add medicine"
                else "Edit medicine"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    "Select patient",
                    color = Dark,
                    fontWeight = FontWeight.SemiBold
                )

                Box {
                    OutlinedButton(
                        onClick = {
                            patientMenuExpanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedPatient?.name ?: "Select patient"
                        )
                    }

                    DropdownMenu(
                        expanded = patientMenuExpanded,
                        onDismissRequest = {
                            patientMenuExpanded = false
                        }
                    ) {
                        patients.forEach { patient ->
                            DropdownMenuItem(
                                text = { Text(patient.name) },
                                onClick = {
                                    patientId = patient.id
                                    patientMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = bottleName,
                    onValueChange = { bottleName = it },
                    label = { Text("Bottle name *") },
                    placeholder = { Text("e.g. Red bottle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = medicineName,
                    onValueChange = { medicineName = it },
                    label = { Text("Medicine name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Bottle colour",
                    color = Dark,
                    fontWeight = FontWeight.SemiBold
                )

                colors.forEach { (name, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = bottleColor == value,
                            onClick = { bottleColor = value }
                        )

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(
                                    Color(value.toInt()),
                                    CircleShape
                                )
                        )

                        Spacer(Modifier.width(9.dp))

                        Text(name, color = Dark)
                    }
                }

                OutlinedTextField(
                    value = globules,
                    onValueChange = {
                        if (it.length <= 3 && it.all(Char::isDigit)) {
                            globules = it
                        }
                    },
                    label = { Text("Globules per dose *") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    isError = !validGlobules,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions (optional)") },
                    placeholder = {
                        Text("Enter practitioner's instructions")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = bottleName.isNotBlank() &&
                        validGlobules &&
                        selectedPatient != null,
                onClick = {
                    onSave(
                        Medicine(
                            id = medicine?.id ?: 0,
                            patientId = patientId,
                            bottleName = bottleName.trim(),
                            medicineName = medicineName.trim(),
                            bottleColor = bottleColor,
                            globulesPerDose = globules.toInt(),
                            instructions = instructions.trim(),
                            createdAt = medicine?.createdAt
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            ) {
                Text("Save", color = Green)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


@Composable
fun MedicineRow(
    patient: String,
    name: String,
    color: Color,
    dose: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(15.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottleCircle(color)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(name, color = Dark, fontWeight = FontWeight.Bold)
                Text("$patient · $dose", color = Muted, fontSize = 12.sp)
            }
        }
    }
}



@Composable
fun ScheduleScreen() {
    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val patientRepository = remember {
        PatientRepository(database.patientDao())
    }

    val medicineRepository = remember {
        MedicineRepository(database.medicineDao())
    }

    val scheduleRepository = remember(database) {
        DoseScheduleRepository(database.doseScheduleDao())
    }

    val doseTaskDao = database.doseTaskDao()

    val doseScheduler = remember(database) {
        DoseScheduler(
            database = database,
            medicineDao = database.medicineDao(),
            scheduleDao = database.doseScheduleDao(),
            taskDao = database.doseTaskDao(),
            intakeRecordDao = database.intakeRecordDao()
        )
    }

    val patients: List<Patient> by patientRepository.allPatients.collectAsState(
        initial = emptyList()
    )

    val medicines: List<Medicine> by medicineRepository.getAllMedicines()
        .collectAsState(initial = emptyList())

    val schedules: List<DoseSchedule> by scheduleRepository.getAllSchedules()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var selectedPatientId by remember {
        mutableIntStateOf(-1)
    }

    val selectedPatient = patients.find {
        it.id == selectedPatientId
    } ?: patients.firstOrNull()

    val savedSchedule = schedules.find {
        it.patientId == selectedPatient?.id
    }

    val patientMedicines = medicines.filter {
        it.patientId == selectedPatient?.id
    }

    var intervalMinutes by remember(
        selectedPatient?.id, savedSchedule?.id
    ) {
        mutableStateOf(
            savedSchedule?.intervalMinutes?.toString() ?: "10"
        )
    }

    var roundTimes by remember(
        selectedPatient?.id, savedSchedule?.id
    ) {
        mutableStateOf(
            savedSchedule?.roundTimes
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: listOf("10:00", "19:00")
        )
    }

    val parsedTimes = roundTimes.mapNotNull { time ->
        runCatching {
            val parts = time.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        }.getOrNull()
    }

    val validInterval = intervalMinutes.toIntOrNull()?.let {
        it in 1..240
    } == true

    val validRounds = roundTimes.size in 1..6 &&
            parsedTimes.size == roundTimes.size &&
            roundTimes.all {
                Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(it)
            } &&
            parsedTimes.distinct().size == parsedTimes.size &&
            if (parsedTimes.size <= 1) {
                true
            } else {
                val sorted = parsedTimes.sorted()
                sorted.zipWithNext().all {
                    (it.second - it.first) >= 240
                } && (1440 - sorted.last() + sorted.first()) >= 240
            }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            "Medicine schedule",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Dark
        )

        Text(
            "Customize daily medicine rounds",
            color = Muted,
            fontSize = 13.sp
        )

        if (patients.isEmpty()) {
            Text("Please add a patient first.", color = Muted)
        } else {

            Text(
                "Select patient",
                color = Dark,
                fontWeight = FontWeight.Bold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                patients.forEach { patient ->
                    FilterChip(
                        selected = selectedPatient?.id == patient.id,
                        onClick = {
                            selectedPatientId = patient.id
                        },
                        label = { Text(patient.name) }
                    )
                }
            }

            HorizontalDivider()

            Text(
                "Daily rounds",
                color = Dark,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            Text(
                "Choose the starting time of each medicine round.",
                color = Muted,
                fontSize = 12.sp
            )

            roundTimes.forEachIndexed { index, time ->

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "Round ${index + 1}",
                                color = Dark,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                time,
                                color = Green,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = {
                                val parts = time.split(":")
                                val hour = parts[0].toInt()
                                val minute = parts[1].toInt()

                                TimePickerDialog(
                                    context,
                                    { _, selectedHour, selectedMinute ->
                                        val updated = roundTimes.toMutableList()
                                        updated[index] = "%02d:%02d".format(
                                            selectedHour,
                                            selectedMinute
                                        )
                                        roundTimes = updated
                                    },
                                    hour,
                                    minute,
                                    false
                                ).show()
                            }
                        ) {
                            Text("Change time", color = Green)
                        }

                        if (roundTimes.size > 1) {
                            TextButton(
                                onClick = {
                                    roundTimes = roundTimes.filterIndexed {
                                            i, _ -> i != index
                                    }
                                }
                            ) {
                                Text("Remove", color = Color.Red)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (roundTimes.size < 6) {
                        val last = roundTimes.lastOrNull() ?: "08:00"
                        val parts = last.split(":")

                        val totalMinutes =
                            (parts[0].toInt() * 60 +
                                    parts[1].toInt() + 240) % 1440

                        val newTime = "%02d:%02d".format(
                            totalMinutes / 60,
                            totalMinutes % 60
                        )

                        if (newTime !in roundTimes) {
                            roundTimes = roundTimes + newTime
                        }
                    }
                },
                enabled = roundTimes.size < 6,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Add another round")
            }

            if (!validRounds) {
                Text(
                    "Each round must be at least 4 hours apart. Adjust the times.",
                    color = Color.Red,
                    fontSize = 12.sp
                )
            }

            HorizontalDivider()

            Text(
                "Interval between bottles",
                color = Dark,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = intervalMinutes,
                onValueChange = {
                    if (it.length <= 3 && it.all(Char::isDigit)) {
                        intervalMinutes = it
                    }
                },
                label = { Text("Minutes between medicines") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                isError = !validInterval,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Medicine sequence",
                color = Dark,
                fontWeight = FontWeight.Bold
            )

            if (patientMedicines.isEmpty()) {
                Text(
                    "Add medicine bottles for this patient first.",
                    color = Muted
                )
            } else {
                patientMedicines.forEachIndexed { index, medicine ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}.",
                            color = Green,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.width(12.dp))

                        BottleCircle(
                            Color(medicine.bottleColor.toInt())
                        )

                        Spacer(Modifier.width(12.dp))

                        Column {
                            Text(
                                medicine.bottleName,
                                color = Dark,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${medicine.globulesPerDose} globules",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val sortedTimes = roundTimes.sortedBy { time ->
                        val parts = time.split(":")
                        parts[0].toInt() * 60 + parts[1].toInt()
                    }

                    val firstParts = sortedTimes.first().split(":")
                    val firstMinutes =
                        firstParts[0].toInt() * 60 +
                                firstParts[1].toInt()

                    val patientId = selectedPatient!!.id

                    scope.launch {
                        scheduleRepository.saveSchedule(
                            DoseSchedule(
                                id = savedSchedule?.id ?: 0,
                                patientId = patientId,
                                timesPerDay = sortedTimes.size,
                                intervalMinutes = intervalMinutes.toInt(),
                                startTimeMinutes = firstMinutes,
                                roundTimes = sortedTimes.joinToString(","),
                                enabled = true,
                                createdAt = savedSchedule?.createdAt
                                    ?: System.currentTimeMillis()
                            )
                        )

                        // Generate today's first medicine tasks.
                        doseScheduler.generateTasks(patientId)

                        if (AlarmScheduler.canScheduleExactAlarms(context)) {

                            val count = schedulePendingReminders(
                                context = context,
                                taskDao = doseTaskDao,
                                patientId = patientId
                            )

                            Toast.makeText(
                                context,
                                "$count reminders scheduled successfully",
                                Toast.LENGTH_LONG
                            ).show()

                        } else {

                            (context as? MainActivity)?.requestExactAlarmPermission()

                            Toast.makeText(
                                context,
                                "Allow Alarms & reminders permission, then save the schedule again.",
                                Toast.LENGTH_LONG
                            ).show()
                        }                    }
                },
                enabled = selectedPatient != null &&
                        patientMedicines.isNotEmpty() &&
                        validInterval &&
                        validRounds,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Green
                )
            ) {
                Text(
                    if (savedSchedule == null) {
                        "Save schedule"
                    } else {
                        "Update schedule"
                    }
                )
            }

            if (savedSchedule != null) {
                Text(
                    "Schedule saved for ${selectedPatient?.name}",
                    color = Green,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun HistoryScreen() {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val records by database.intakeRecordDao().getAllHistory().collectAsState(initial = emptyList())
    val patients by PatientRepository(database.patientDao()).allPatients.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Medicine history", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Dark)
        Text("Actual recorded medicine intake", color = Muted, fontSize = 13.sp)
        if (records.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    Text("No intake records yet", color = Dark, fontWeight = FontWeight.Bold)
                    Text("When you mark a dose as taken, the actual bottle, globules and time will appear here.", color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            records.forEach { record ->
                val patientName = patients.firstOrNull { it.id == record.patientId }?.name ?: "Patient"
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(patientName, color = Dark, fontWeight = FontWeight.Bold)
                        Text("Actually taken: ${record.actualBottleName}", color = Green, fontWeight = FontWeight.SemiBold)
                        Text("Scheduled: ${record.scheduledBottleName}", color = Muted, fontSize = 12.sp)
                        Text("${record.globulesTaken} globules · ${record.takenAt?.let { formatDoseTime(it) } ?: "Time not recorded"}", color = Muted, fontSize = 12.sp)
                        Text(if (record.status == "TAKEN_AS_SCHEDULED") "Taken as scheduled" else "Different bottle taken",
                            color = if (record.status == "TAKEN_AS_SCHEDULED") Green else Color(0xFFB7791F), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SimpleScreen(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            title,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Dark
        )
        Text(subtitle, color = Muted, fontSize = 13.sp)
        content()
    }
}
