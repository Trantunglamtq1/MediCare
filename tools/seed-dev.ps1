param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$PatientEmail = 'patient@local.test',
    [string]$PatientPassword = 'Patient@1234',
    [string]$PatientName = 'Demo Patient',
    [string]$SecondPatientEmail = 'patient2@local.test',
    [string]$SecondPatientPassword = 'Patient@1234',
    [string]$DoctorEmail = 'doctor@local.test',
    [string]$DoctorPassword = 'Doctor@12345',
    [string]$DoctorName = 'Demo Doctor',
    [string]$AdminEmail = $env:MEDICARE_ADMIN_EMAIL,
    [string]$AdminPassword = $env:MEDICARE_ADMIN_PASSWORD
)

$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

function Invoke-Api {
    param(
        [string]$Path,
        [string]$Method = 'Get',
        [hashtable]$Headers = @{},
        [object]$Body,
        [switch]$Optional
    )
    try {
        $params = @{ Uri = "$BaseUrl$Path"; Method = $Method; Headers = $Headers }
        if ($null -ne $Body) {
            $params.ContentType = 'application/json'
            $params.Body = ($Body | ConvertTo-Json -Depth 12)
        }
        return Invoke-RestMethod @params
    } catch {
        $status = $null
        $responseBody = ''
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) { $responseBody = (New-Object IO.StreamReader($stream)).ReadToEnd() }
        }
        if ($Optional -and ($status -eq 404 -or $status -eq 500)) { return $null }
        throw "API $Method $Path failed with HTTP ${status}: $responseBody"
    }
}

function Login([string]$Email, [string]$Password) {
    Invoke-Api '/api/v1/auth/login' 'Post' @{} @{ email = $Email; password = $Password }
}

function Get-Page([string]$Path, [hashtable]$Headers) {
    $raw = Invoke-Api $Path 'Get' $Headers
    if ($null -eq $raw) { return @() }
    if ($raw -is [Array]) {
        foreach ($item in $raw) { if ($null -ne $item) { Write-Output $item } }
        return
    }
    if ($null -ne $raw.items) { return $raw.items }
    return ,$raw
}

function Ensure-Patient([string]$Email, [string]$Password, [string]$Name) {
    try { Invoke-Api '/api/v1/auth/register' 'Post' @{} @{ email = $Email; fullName = $Name; password = $Password } | Out-Null } catch {
        Write-Host "Reusing patient account: $Email" -ForegroundColor Yellow
    }
    $session = Login $Email $Password
    $headers = @{ Authorization = "Bearer $($session.token)" }
    Invoke-Api '/api/v1/me/profile' 'Patch' $headers @{
        fullName = $Name; birthDate = '1995-05-15'; sex = 'other'; phone = '0900000000'; address = 'Synthetic local development data'
    } | Out-Null
    return @{ Session = $session; Headers = $headers }
}

function Ensure-Clinic($AdminHeaders, [string]$Code, [string]$Name, [string]$Address) {
    Invoke-Api '/api/v1/admin/clinics' 'Post' $AdminHeaders @{
        code = $Code; name = $Name; address = $Address; phone = '0240000000'; timezone = 'Asia/Ho_Chi_Minh'
    }
}

function Ensure-Specialty($AdminHeaders, [string]$Code, [string]$Name) {
    $found = Get-Page "/api/v1/admin/specialties?page=0&size=100&q=$Code" $AdminHeaders | Where-Object { $_.code -eq $Code } | Select-Object -First 1
    if ($found) { return $found }
    Invoke-Api '/api/v1/admin/specialties' 'Post' $AdminHeaders @{ code = $Code; name = $Name }
}

function Ensure-Medication($AdminHeaders, [string]$Code, [string]$Name) {
    Invoke-Api '/api/v1/admin/medications' 'Post' $AdminHeaders @{
        code = $Code; name = $Name; activeIngredient = 'Demo ingredient'; strength = '500 mg'; dosageForm = 'tablet'; stockUnit = 'unit'
    }
}

function Ensure-Doctor($AdminHeaders, [string]$SpecialtyId, [string]$ClinicId) {
    $found = Get-Page "/api/v1/admin/doctors?page=0&size=100&q=$DoctorEmail" $AdminHeaders | Where-Object { $_.email -eq $DoctorEmail } | Select-Object -First 1
    if (-not $found) {
        $found = Invoke-Api '/api/v1/admin/doctors' 'Post' $AdminHeaders @{
            email = $DoctorEmail; fullName = $DoctorName; password = $DoctorPassword; phone = '0910000000'
            licenseNumber = 'DEMO-LICENSE-01'; biography = 'Synthetic doctor for local testing'
            specialtyIds = @([int64]$SpecialtyId); clinicIds = @([int64]$ClinicId)
        }
    } else {
        Invoke-Api "/api/v1/admin/doctors/$($found.id)/status" 'Patch' $AdminHeaders @{ status = 'active' } | Out-Null
    }
    return $found
}

function Ensure-Shift($DoctorHeaders, [int64]$ClinicId, [int64]$StartsAt, [int64]$EndsAt) {
    $items = @(Get-Page "/api/v1/doctor/work-shifts?from=$($StartsAt - 86400)&to=$($EndsAt + 86400)" $DoctorHeaders)
    $found = $items |
        Where-Object { [int64]$_.clinicId -eq [int64]$ClinicId -and [int64]$_.startsAt -eq [int64]$StartsAt } | Select-Object -First 1
    if ($found) { return $found }
    try {
        return Invoke-Api '/api/v1/doctor/work-shifts' 'Post' $DoctorHeaders @{ clinicId = $ClinicId; startsAt = $StartsAt; endsAt = $EndsAt }
    } catch {
        $retry = @(Get-Page "/api/v1/doctor/work-shifts?from=$($StartsAt - 86400)&to=$($EndsAt + 86400)" $DoctorHeaders) |
            Where-Object { [int64]$_.clinicId -eq [int64]$ClinicId -and [int64]$_.startsAt -eq [int64]$StartsAt } | Select-Object -First 1
        if ($retry) { return $retry }
        throw
    }
}

function Ensure-Appointment($PatientHeaders, [int64]$ShiftId, [int64]$StartsAt, [int64]$EndsAt, [string]$Reason) {
    $found = Get-Page '/api/v1/me/appointments?page=0&size=100' $PatientHeaders |
        Where-Object { [int64]$_.shiftId -eq $ShiftId } | Select-Object -First 1
    if ($found) { return $found }
    $key = "medicare-demo-booking-$ShiftId"
    Invoke-Api '/api/v1/me/appointments' 'Post' (@{ Authorization = $PatientHeaders.Authorization; 'Idempotency-Key' = $key }) @{
        shiftId = $ShiftId; startsAt = $StartsAt; endsAt = $EndsAt; reason = $Reason
    }
}

function Ensure-Record($DoctorHeaders, [int64]$AppointmentId) {
    $found = Invoke-Api "/api/v1/doctor/appointments/$AppointmentId/medical-record" 'Get' $DoctorHeaders $null -Optional
    if (-not $found) {
        $found = Invoke-Api "/api/v1/doctor/appointments/$AppointmentId/medical-record" 'Post' $DoctorHeaders @{
            chiefComplaint = 'Periodic demo examination'; examinationNotes = 'Synthetic examination note'
            treatmentNotes = 'Routine follow-up'; diagnosisNotes = 'Demo diagnosis for UI testing'
            observationsNotes = 'Synthetic data, not medical advice'; version = 0
        }
    }
    if ($found.status -eq 'draft') {
        $found = Invoke-Api "/api/v1/doctor/medical-records/$($found.id)/complete" 'Post' $DoctorHeaders @{ version = $found.version }
    }
    return $found
}

function Ensure-Prescription($DoctorHeaders, $PatientHeaders, [int64]$RecordId, [int64]$MedicationId) {
    $existing = Get-Page '/api/v1/me/prescriptions?page=0&size=100' $PatientHeaders |
        Where-Object { [int64]$_.encounterId -eq $RecordId } | Select-Object -First 1
    if ($existing) { return $existing }
    Invoke-Api "/api/v1/doctor/medical-records/$RecordId/prescriptions" 'Post' $DoctorHeaders @{
        notes = 'Demo prescription for UI testing'; version = 0
        items = @(@{ medicationId = $MedicationId; doseText = '1 tablet'; route = 'oral'; frequencyText = 'Once daily'; durationDays = 7; quantity = 7; instructions = 'Synthetic data, not medical advice' })
    }
}

Write-Host "Seeding persistent demo data through backend $BaseUrl ..." -ForegroundColor Cyan

$primary = Ensure-Patient $PatientEmail $PatientPassword $PatientName
$secondary = Ensure-Patient $SecondPatientEmail $SecondPatientPassword 'Demo Patient Two'
Invoke-Api '/api/v1/me/reminder-settings/appointments' 'Put' $primary.Headers @{ enabled = $true; timezone = 'Asia/Ho_Chi_Minh'; leadMinutes = 60 } | Out-Null
Invoke-Api '/api/v1/me/notification-preferences' 'Patch' $primary.Headers @{ inAppEnabled = $true; pushEnabled = $false; emailEnabled = $false; smsEnabled = $false } | Out-Null

if ([string]::IsNullOrWhiteSpace($AdminEmail) -or [string]::IsNullOrWhiteSpace($AdminPassword)) {
    Write-Warning 'Missing MEDICARE_ADMIN_EMAIL/MEDICARE_ADMIN_PASSWORD. Patients were created; enable admin bootstrap and run this script again.'
    return
}

$adminSession = Login $AdminEmail $AdminPassword
$adminHeaders = @{ Authorization = "Bearer $($adminSession.token)" }
$clinic = Ensure-Clinic $adminHeaders 'DEMO-CENTRAL' 'MediCare Central Demo' 'Demo Street 1, Hanoi'
$specialty = Ensure-Specialty $adminHeaders 'DEMO-GENERAL' 'General Medicine Demo'
$cardio = Ensure-Specialty $adminHeaders 'DEMO-CARDIO' 'Cardiology Demo'
$medication = Ensure-Medication $adminHeaders 'DEMO-PARACETAMOL' 'MediCare Demo Medication'
$doctor = Ensure-Doctor $adminHeaders $specialty.id $clinic.id

$doctorSession = Login $DoctorEmail $DoctorPassword
$doctorHeaders = @{ Authorization = "Bearer $($doctorSession.token)" }
$slotOneStart = [DateTimeOffset]::Parse('2027-01-17T09:00:00Z').ToUnixTimeSeconds()
$slotOneEnd = [DateTimeOffset]::Parse('2027-01-17T10:00:00Z').ToUnixTimeSeconds()
$slotTwoStart = [DateTimeOffset]::Parse('2027-01-18T09:00:00Z').ToUnixTimeSeconds()
$slotTwoEnd = [DateTimeOffset]::Parse('2027-01-18T10:00:00Z').ToUnixTimeSeconds()
$shiftOne = Ensure-Shift $doctorHeaders $clinic.id $slotOneStart $slotOneEnd
$shiftTwo = Ensure-Shift $doctorHeaders $clinic.id $slotTwoStart $slotTwoEnd
$appointmentOne = Ensure-Appointment $primary.Headers $shiftOne.id $slotOneStart ($slotOneStart + 1800) 'Periodic examination'
$appointmentTwo = Ensure-Appointment $secondary.Headers $shiftTwo.id $slotTwoStart ($slotTwoStart + 1800) 'General examination'
$record = Ensure-Record $doctorHeaders $appointmentOne.id
$prescription = Ensure-Prescription $doctorHeaders $primary.Headers $record.id $medication.id

Write-Host ''
Write-Host 'Seed completed. Data is persistent in the backend SQLite volume.' -ForegroundColor Green
Write-Host "  Patient:  $PatientEmail / $PatientPassword"
Write-Host "  Patient2: $SecondPatientEmail / $SecondPatientPassword"
Write-Host "  Doctor:   $DoctorEmail / $DoctorPassword"
Write-Host "  Admin:    $AdminEmail / configured bootstrap password"
Write-Host "  Clinic:   $($clinic.name) (#$($clinic.id)); specialties: $($specialty.name), $($cardio.name)"
Write-Host "  Shifts:   #$($shiftOne.id), #$($shiftTwo.id); appointments: #$($appointmentOne.id), #$($appointmentTwo.id)"
Write-Host "  Record:   #$($record.id) ($($record.status)); prescription: #$($prescription.id)"
Write-Host '  Web:      http://localhost:5173 or http://localhost:3000 for Docker web'
Write-Host '  Android:  http://10.0.2.2:8080 through the emulator'
