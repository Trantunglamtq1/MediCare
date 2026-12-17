package com.medicare.android.feature.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.ClinicDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.PublicDoctorDto
import com.medicare.android.core.network.SpecialtyDto
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.ScreenHeader
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun DoctorDiscoveryScreen(
    api: MedicareApiClient,
    onBack: () -> Unit,
    onBookDoctor: (Long) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedSpecialtyId by remember { mutableStateOf<Long?>(null) }
    var selectedClinicId by remember { mutableStateOf<Long?>(null) }
    var specialties by remember { mutableStateOf<List<SpecialtyDto>>(emptyList()) }
    var clinics by remember { mutableStateOf<List<ClinicDto>>(emptyList()) }
    var doctors by remember { mutableStateOf<List<PublicDoctorDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var detailDoctor by remember { mutableStateOf<PublicDoctorDto?>(null) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val s = async { runCatching { api.listSpecialties() }.getOrDefault(emptyList()) }
            val c = async { runCatching { api.listClinics() }.getOrDefault(emptyList()) }
            specialties = s.await()
            clinics = c.await()
        }
    }

    LaunchedEffect(query, selectedSpecialtyId, selectedClinicId, refreshKey) {
        loading = true
        error = null
        runCatching { api.searchDoctors(query, selectedSpecialtyId, selectedClinicId) }
            .onSuccess { doctors = it }
            .onFailure { error = it.message ?: "Không thể tải danh sách bác sĩ." }
        loading = false
    }

    val specialtyMap = remember(specialties) { specialties.associateBy { it.id } }
    val clinicMap = remember(clinics) { clinics.associateBy { it.id } }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "TÌM KIẾM CHĂM SÓC",
            title = "Tìm bác sĩ",
            subtitle = "Lọc theo chuyên khoa, cơ sở khám hoặc tên bác sĩ.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Tìm tên bác sĩ...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (specialties.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSpecialtyId == null,
                        onClick = { selectedSpecialtyId = null },
                        label = { Text("Tất cả chuyên khoa") },
                    )
                }
                items(specialties) { spec ->
                    FilterChip(
                        selected = selectedSpecialtyId == spec.id,
                        onClick = { selectedSpecialtyId = if (selectedSpecialtyId == spec.id) null else spec.id },
                        label = { Text(spec.name) },
                    )
                }
            }
        }

        if (clinics.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClinicId == null,
                        onClick = { selectedClinicId = null },
                        label = { Text("Mọi cơ sở") },
                    )
                }
                items(clinics) { clinic ->
                    FilterChip(
                        selected = selectedClinicId == clinic.id,
                        onClick = { selectedClinicId = if (selectedClinicId == clinic.id) null else clinic.id },
                        label = { Text(clinic.name) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            loading -> LoadingState("Đang tìm bác sĩ...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            doctors.isEmpty() -> EmptyState(
                title = "Không tìm thấy bác sĩ phù hợp",
                subtitle = "Thử bỏ bớt bộ lọc chuyên khoa hoặc cơ sở khám.",
                actionLabel = "Đặt lại bộ lọc",
                onAction = { query = ""; selectedSpecialtyId = null; selectedClinicId = null },
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(doctors, key = { it.id }) { doctor ->
                    val specNames = doctor.specialtyIds.mapNotNull { specialtyMap[it]?.name }.joinToString(", ").ifBlank { "Đa khoa" }
                    val clinicNames = doctor.clinicIds.mapNotNull { clinicMap[it]?.name }.joinToString(", ").ifBlank { "Cơ sở MediCare" }
                    MedicareCard(onClick = { detailDoctor = doctor }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(MedicareColors.Mint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    doctor.fullName.split(" ").takeLast(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString(""),
                                    color = MedicareColors.PrimaryDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(doctor.fullName, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                                Text(specNames, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Primary)
                                Text(clinicNames, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                            }
                        }
                        if (!doctor.biography.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(doctor.biography, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted, maxLines = 2)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { detailDoctor = doctor }, modifier = Modifier.weight(1f)) {
                                Text("Chi tiết")
                            }
                            Button(
                                onClick = { onBookDoctor(doctor.id) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                            ) {
                                Text("Đặt lịch")
                            }
                        }
                    }
                }
            }
        }
    }

    detailDoctor?.let { doc ->
        val specNames = doc.specialtyIds.mapNotNull { specialtyMap[it]?.name }.joinToString(", ").ifBlank { "—" }
        val clinicNames = doc.clinicIds.mapNotNull { clinicMap[it]?.name }.joinToString(", ").ifBlank { "—" }
        AlertDialog(
            onDismissRequest = { detailDoctor = null },
            title = { Text(doc.fullName, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Chuyên khoa", specNames)
                    InfoRow("Cơ sở khám", clinicNames)
                    InfoRow("Chứng chỉ hành nghề", doc.licenseNumber)
                    if (!doc.biography.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Giới thiệu", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                        Text(doc.biography, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { detailDoctor = null; onBookDoctor(doc.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text("Đặt lịch khám")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailDoctor = null }) { Text("Đóng") }
            },
        )
    }
}
