param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$PatientEmail = 'patient@local.test',
    [string]$PatientPassword = 'Patient@1234',
    [string]$DoctorEmail = 'doctor@local.test',
    [string]$DoctorPassword = 'Doctor@12345',
    [string]$AdminEmail = $env:MEDICARE_ADMIN_EMAIL,
    [string]$AdminPassword = $env:MEDICARE_ADMIN_PASSWORD,
    [int]$DaysAhead = 5
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$BaseUrl = $BaseUrl.TrimEnd('/')

# Auto-load .env if admin credentials were not passed in environment
$envFile = Join-Path (Split-Path $PSScriptRoot -Parent) '.env'
if ((Test-Path $envFile) -and ([string]::IsNullOrWhiteSpace($AdminEmail) -or [string]::IsNullOrWhiteSpace($AdminPassword))) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match '^\s*([^#=]+?)\s*=\s*(.+?)\s*$') {
            $k = $Matches[1]; $v = $Matches[2]
            if ($k -eq 'MEDICARE_ADMIN_EMAIL' -and [string]::IsNullOrWhiteSpace($AdminEmail)) { $AdminEmail = $v }
            if ($k -eq 'MEDICARE_ADMIN_PASSWORD' -and [string]::IsNullOrWhiteSpace($AdminPassword)) { $AdminPassword = $v }
        }
    }
}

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
            $json = ($Body | ConvertTo-Json -Depth 12 -Compress)
            $params.ContentType = 'application/json; charset=utf-8'
            $params.Body = [System.Text.Encoding]::UTF8.GetBytes($json)
        }
        $raw = Invoke-WebRequest @params -UseBasicParsing
        if ([string]::IsNullOrWhiteSpace($raw.Content)) { return $null }
        $bytes = $raw.RawContentStream.ToArray()
        $text = [System.Text.Encoding]::UTF8.GetString($bytes)
        if ([string]::IsNullOrWhiteSpace($text)) { return $null }
        return ($text | ConvertFrom-Json)
    } catch {
        $status = $null
        $responseBody = ''
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) { $responseBody = (New-Object IO.StreamReader($stream, [System.Text.Encoding]::UTF8)).ReadToEnd() }
        }
        if ($Optional -and ($status -eq 404 -or $status -eq 409 -or $status -eq 400 -or $status -eq 500)) { return $null }
        throw "API $Method $Path failed with HTTP ${status}: $responseBody"
    }
}

function Login([string]$Email, [string]$Password) {
    Invoke-Api '/api/v1/auth/login' 'Post' @{} @{ email = $Email; password = $Password }
}

function Get-Page([string]$Path, [hashtable]$Headers) {
    $raw = Invoke-Api $Path 'Get' $Headers
    if ($null -eq $raw) { return @() }
    if ($raw -is [Array]) { return $raw }
    if ($null -ne $raw.items) { return @($raw.items) }
    return @($raw)
}

function Ensure-Patient([string]$Email, [string]$Password, [string]$Name, [string]$BirthDate, [string]$Sex, [string]$Phone, [string]$Address) {
    try {
        Invoke-Api '/api/v1/auth/register' 'Post' @{} @{ email = $Email; fullName = $Name; password = $Password } | Out-Null
    } catch {
        # Reuse existing patient account
    }
    $session = Login $Email $Password
    $headers = @{ Authorization = "Bearer $($session.token)" }
    Invoke-Api '/api/v1/me/profile' 'Patch' $headers @{
        fullName = $Name; birthDate = $BirthDate; sex = $Sex; phone = $Phone; address = $Address
    } | Out-Null
    return @{ Session = $session; Headers = $headers }
}

function Ensure-Clinic($AdminHeaders, [string]$Code, [string]$Name, [string]$Address, [string]$Phone) {
    Invoke-Api '/api/v1/admin/clinics' 'Post' $AdminHeaders @{
        code = $Code; name = $Name; address = $Address; phone = $Phone; timezone = 'Asia/Ho_Chi_Minh'
    }
}

function Ensure-Specialty($AdminHeaders, [string]$Code, [string]$Name) {
    $all = Get-Page '/api/v1/admin/specialties?page=0&size=100' $AdminHeaders
    $found = $all | Where-Object { $_.code -eq $Code } | Select-Object -First 1
    if ($found) {
        if ($found.name -ne $Name) {
            return Invoke-Api "/api/v1/admin/specialties/$($found.id)" 'Patch' $AdminHeaders @{ name = $Name }
        }
        return $found
    }
    Invoke-Api '/api/v1/admin/specialties' 'Post' $AdminHeaders @{ code = $Code; name = $Name }
}

function Ensure-Medication($AdminHeaders, [string]$Code, [string]$Name, [string]$Ingredient, [string]$Strength, [string]$Form, [string]$Unit) {
    Invoke-Api '/api/v1/admin/medications' 'Post' $AdminHeaders @{
        code = $Code; name = $Name; activeIngredient = $Ingredient; strength = $Strength; dosageForm = $Form; stockUnit = $Unit
    }
}

function Ensure-Doctor($AdminHeaders, [string]$Email, [string]$Password, [string]$Name, [string]$Phone, [string]$License, [string]$Bio, [int64[]]$SpecialtyIds, [int64[]]$ClinicIds) {
    $found = Get-Page "/api/v1/admin/doctors?page=0&size=100&q=$([uri]::EscapeDataString($Email))" $AdminHeaders |
        Where-Object { $_.email -eq $Email } | Select-Object -First 1
    if (-not $found) {
        $found = Invoke-Api '/api/v1/admin/doctors' 'Post' $AdminHeaders @{
            email = $Email; fullName = $Name; password = $Password; phone = $Phone
            licenseNumber = $License; biography = $Bio
            specialtyIds = @($SpecialtyIds); clinicIds = @($ClinicIds)
        }
    } else {
        $found = Invoke-Api "/api/v1/admin/doctors/$($found.id)" 'Patch' $AdminHeaders @{
            fullName = $Name; phone = $Phone; licenseNumber = $License; biography = $Bio
            specialtyIds = @($SpecialtyIds); clinicIds = @($ClinicIds)
        }
        Invoke-Api "/api/v1/admin/doctors/$($found.id)/status" 'Patch' $AdminHeaders @{ status = 'active' } | Out-Null
    }
    return $found
}

function Ensure-Shift($DoctorHeaders, [int64]$ClinicId, [int64]$StartsAt, [int64]$EndsAt, $ExistingShifts) {
    $found = $ExistingShifts | Where-Object { [int64]$_.startsAt -eq $StartsAt -and [int64]$_.endsAt -eq $EndsAt } | Select-Object -First 1
    if ($found) { return $found }
    $created = Invoke-Api '/api/v1/doctor/work-shifts' 'Post' $DoctorHeaders @{
        clinicId = $ClinicId; startsAt = $StartsAt; endsAt = $EndsAt
    } -Optional
    return $created
}

function Ensure-Appointment($PatientHeaders, $Shift, [string]$Reason, [string]$KeySuffix) {
    if ($null -eq $Shift) { return $null }
    $existing = Get-Page '/api/v1/me/appointments?page=0&size=100' $PatientHeaders |
        Where-Object { [int64]$_.shiftId -eq [int64]$Shift.id -and $_.status -ne 'cancelled' } | Select-Object -First 1
    if ($existing) { return $existing }
    $key = "medicare-seed-$KeySuffix-$($Shift.id)"
    Invoke-Api '/api/v1/me/appointments' 'Post' (@{ Authorization = $PatientHeaders.Authorization; 'Idempotency-Key' = $key }) @{
        shiftId = [int64]$Shift.id; startsAt = [int64]$Shift.startsAt; endsAt = [int64]$Shift.endsAt; reason = $Reason
    } -Optional
}

function Ensure-Confirmed($DoctorHeaders, $Appointment) {
    if ($null -eq $Appointment) { return $null }
    if ($Appointment.status -eq 'booked') {
        $confirmed = Invoke-Api "/api/v1/doctor/appointments/$($Appointment.id)/confirm" 'Post' $DoctorHeaders @{
            version = [int64]$Appointment.version; reason = ''
        } -Optional
        if ($confirmed) { return $confirmed }
    }
    return $Appointment
}

function Ensure-Record($DoctorHeaders, [int64]$AppointmentId, [string]$Complaint, [string]$Exam, [string]$Diagnosis, [string]$Treatment, [string]$Obs) {
    $found = Invoke-Api "/api/v1/doctor/appointments/$AppointmentId/medical-record" 'Get' $DoctorHeaders $null -Optional
    if (-not $found) {
        $found = Invoke-Api "/api/v1/doctor/appointments/$AppointmentId/medical-record" 'Post' $DoctorHeaders @{
            chiefComplaint = $Complaint; examinationNotes = $Exam
            treatmentNotes = $Treatment; diagnosisNotes = $Diagnosis
            observationsNotes = $Obs; version = 0
        }
    }
    if ($found -and $found.status -eq 'draft') {
        $found = Invoke-Api "/api/v1/doctor/medical-records/$($found.id)/complete" 'Post' $DoctorHeaders @{ version = [int64]$found.version }
    }
    return $found
}

function Ensure-Prescription($DoctorHeaders, $PatientHeaders, [int64]$RecordId, [array]$Items, [string]$Notes) {
    $existing = Get-Page '/api/v1/me/prescriptions?page=0&size=100' $PatientHeaders |
        Where-Object { [int64]$_.encounterId -eq $RecordId } | Select-Object -First 1
    if ($existing) { return $existing }
    Invoke-Api "/api/v1/doctor/medical-records/$RecordId/prescriptions" 'Post' $DoctorHeaders @{
        notes = $Notes; version = 0; items = $Items
    }
}

function Ensure-FollowUp($DoctorHeaders, [int64]$RecordId, [int64]$StartsAt, [int64]$EndsAt, [string]$Notes) {
    $existing = Get-Page '/api/v1/doctor/follow-ups?limit=100&offset=0' $DoctorHeaders |
        Where-Object { [int64]$_.encounterId -eq $RecordId } | Select-Object -First 1
    if ($existing) { return $existing }
    Invoke-Api "/api/v1/doctor/medical-records/$RecordId/follow-ups" 'Post' $DoctorHeaders @{
        startsAt = $StartsAt; endsAt = $EndsAt; notes = $Notes
    }
}

function Ensure-HealthMetrics($PatientHeaders) {
    $existing = Get-Page '/api/v1/me/health-metrics?page=0&size=50' $PatientHeaders
    if ($existing.Count -ge 5) { return }
    $now = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
    $samples = @(
        @{ metricType = 'weight'; valuePrimary = 66.5; valueSecondary = $null; unit = 'kg'; measuredAt = $now - 172800; note = 'Cân buổi sáng trước ăn' },
        @{ metricType = 'height'; valuePrimary = 171; valueSecondary = $null; unit = 'cm'; measuredAt = $now - 172800; note = 'Đo khám sức khỏe định kỳ' },
        @{ metricType = 'heart_rate'; valuePrimary = 72; valueSecondary = $null; unit = 'bpm'; measuredAt = $now - 86400; note = 'Nghỉ ngơi sau 5 phút' },
        @{ metricType = 'blood_pressure'; valuePrimary = 118; valueSecondary = 76; unit = 'mmHg'; measuredAt = $now - 43200; note = 'Đo huyết áp tay trái buổi sáng' },
        @{ metricType = 'blood_glucose'; valuePrimary = 5.2; valueSecondary = $null; unit = 'mmol/L'; measuredAt = $now - 21600; note = 'Đường huyết lúc đói' }
    )
    foreach ($m in $samples) {
        Invoke-Api '/api/v1/me/health-metrics' 'Post' $PatientHeaders $m -Optional | Out-Null
    }
}

Write-Host "Seeding rich Vietnamese MediCare data via $BaseUrl ..." -ForegroundColor Cyan

# 1. Patients (5 Vietnamese patient accounts)
$p1 = Ensure-Patient $PatientEmail $PatientPassword 'Nguyễn Văn An' '1995-05-15' 'male' '0912345678' '128 Trần Hưng Đạo, Hoàn Kiếm, Hà Nội'
$p2 = Ensure-Patient 'patient2@local.test' 'Patient@1234' 'Trần Thị Bình' '1992-08-22' 'female' '0987654321' '45 Duy Tân, Cầu Giấy, Hà Nội'
$p3 = Ensure-Patient 'patient3@local.test' 'Patient@1234' 'Lê Minh Khôi' '1988-11-03' 'male' '0905123456' '89 Nguyễn Trãi, Thanh Xuân, Hà Nội'
$p4 = Ensure-Patient 'patient4@local.test' 'Patient@1234' 'Phạm Ngọc Linh' '1999-03-19' 'female' '0938223344' '210 Láng Hạ, Đống Đa, Hà Nội'
$p5 = Ensure-Patient 'patient5@local.test' 'Patient@1234' 'Hoàng Gia Huy' '1985-07-09' 'male' '0971445566' '18 Lý Thường Kiệt, Hoàn Kiếm, Hà Nội'

Invoke-Api '/api/v1/me/reminder-settings/appointments' 'Put' $p1.Headers @{ enabled = $true; timezone = 'Asia/Ho_Chi_Minh'; leadMinutes = 60 } | Out-Null
Invoke-Api '/api/v1/me/notification-preferences' 'Patch' $p1.Headers @{ inAppEnabled = $true; pushEnabled = $false; emailEnabled = $false; smsEnabled = $false } | Out-Null
Ensure-HealthMetrics $p1.Headers

if ([string]::IsNullOrWhiteSpace($AdminEmail) -or [string]::IsNullOrWhiteSpace($AdminPassword)) {
    Write-Warning 'Missing MEDICARE_ADMIN_EMAIL/MEDICARE_ADMIN_PASSWORD. Patients were created; configure admin bootstrap and re-run.'
    return
}

$adminSession = Login $AdminEmail $AdminPassword
$adminHeaders = @{ Authorization = "Bearer $($adminSession.token)" }

# 2. Clinics (3 Vietnamese clinics)
$cCentral = Ensure-Clinic $adminHeaders 'DEMO-CENTRAL' 'Phòng khám Đa khoa MediCare Trung tâm' '128 Trần Hưng Đạo, Hoàn Kiếm, Hà Nội' '02438251100'
$cCauGiay = Ensure-Clinic $adminHeaders 'CLINIC-CG' 'Phòng khám MediCare Cầu Giấy' '45 Duy Tân, Cầu Giấy, Hà Nội' '02437952200'
$cThanhXuan = Ensure-Clinic $adminHeaders 'CLINIC-TX' 'Phòng khám MediCare Thanh Xuân' '89 Nguyễn Trãi, Thanh Xuân, Hà Nội' '02435583300'

# 3. Specialties (8 Vietnamese specialties — renames old English demo names!)
$spGeneral = Ensure-Specialty $adminHeaders 'DEMO-GENERAL' 'Nội tổng quát'
$spCardio = Ensure-Specialty $adminHeaders 'DEMO-CARDIO' 'Tim mạch'
$spPediatrics = Ensure-Specialty $adminHeaders 'NHI-KHOA' 'Nhi khoa'
$spDerm = Ensure-Specialty $adminHeaders 'DA-LIEU' 'Da liễu'
$spEnt = Ensure-Specialty $adminHeaders 'TAI-MUI-HONG' 'Tai Mũi Họng'
$spOrtho = Ensure-Specialty $adminHeaders 'CO-XUONG-KHOP' 'Cơ Xương Khớp'
$spNeuro = Ensure-Specialty $adminHeaders 'THAN-KINH' 'Thần kinh'
$spObgyn = Ensure-Specialty $adminHeaders 'SAN-PHU-KHOA' 'Sản Phụ khoa'

# 4. Medications catalog (8 medications in Vietnamese)
$medPara = Ensure-Medication $adminHeaders 'DEMO-PARACETAMOL' 'Paracetamol 500mg' 'Paracetamol' '500 mg' 'Viên nén' 'unit'
$medAmox = Ensure-Medication $adminHeaders 'MED-AMOX-500' 'Amoxicillin 500mg' 'Amoxicillin' '500 mg' 'Viên nang' 'viên'
$medAmlo = Ensure-Medication $adminHeaders 'MED-AMLO-5' 'Amlodipine 5mg' 'Amlodipine besylate' '5 mg' 'Viên nén' 'viên'
$medOme = Ensure-Medication $adminHeaders 'MED-OME-20' 'Omeprazole 20mg' 'Omeprazole' '20 mg' 'Viên nang' 'viên'
$medCet = Ensure-Medication $adminHeaders 'MED-CET-10' 'Cetirizine 10mg' 'Cetirizine' '10 mg' 'Viên nén' 'viên'
$medVitD = Ensure-Medication $adminHeaders 'MED-VITD-1000' 'Vitamin D3 1000IU' 'Cholecalciferol' '1000 IU' 'Viên nang mềm' 'viên'
$medIbu = Ensure-Medication $adminHeaders 'MED-IBU-400' 'Ibuprofen 400mg' 'Ibuprofen' '400 mg' 'Viên nén bao phim' 'viên'
$medLora = Ensure-Medication $adminHeaders 'MED-LORA-10' 'Loratadine 10mg' 'Loratadine' '10 mg' 'Viên nén' 'viên'

# 5. Doctors (6 Vietnamese doctors across specialties & clinics)
$doctorSpecs = @(
    @{
        Email = $DoctorEmail; Password = $DoctorPassword; Name = 'BS. CKII Nguyễn Minh Quân'; Phone = '0911000001'
        License = 'CCHN-HN-00101'; Bio = 'Hơn 15 năm kinh nghiệm khám Nội tổng quát và quản lý bệnh lý Tim mạch.'
        SpecIds = @([int64]$spGeneral.id, [int64]$spCardio.id); ClinicIds = @([int64]$cCentral.id, [int64]$cCauGiay.id); PrimaryClinic = [int64]$cCentral.id
    },
    @{
        Email = 'doctor.timmach@local.test'; Password = $DoctorPassword; Name = 'ThS. BS. Trần Thị Lan Anh'; Phone = '0911000002'
        License = 'CCHN-HN-00102'; Bio = 'Chuyên sâu siêu âm tim, tăng huyết áp và rối loạn nhịp tim.'
        SpecIds = @([int64]$spCardio.id); ClinicIds = @([int64]$cCentral.id, [int64]$cCauGiay.id); PrimaryClinic = [int64]$cCentral.id
    },
    @{
        Email = 'doctor.nhi@local.test'; Password = $DoctorPassword; Name = 'BS. CKI Lê Hoàng Nam'; Phone = '0911000003'
        License = 'CCHN-HN-00103'; Bio = 'Chuyên khám và tư vấn hô hấp, dinh dưỡng và tiêm chủng Nhi khoa.'
        SpecIds = @([int64]$spPediatrics.id); ClinicIds = @([int64]$cCentral.id); PrimaryClinic = [int64]$cCentral.id
    },
    @{
        Email = 'doctor.dalieu@local.test'; Password = $DoctorPassword; Name = 'ThS. BS. Phạm Thu Hà'; Phone = '0911000004'
        License = 'CCHN-HN-00104'; Bio = 'Điều trị viêm da cơ địa, dị ứng và chăm sóc da liễu lâm sàng.'
        SpecIds = @([int64]$spDerm.id); ClinicIds = @([int64]$cCauGiay.id); PrimaryClinic = [int64]$cCauGiay.id
    },
    @{
        Email = 'doctor.tmh@local.test'; Password = $DoctorPassword; Name = 'BS. CKII Vũ Quốc Bảo'; Phone = '0911000005'
        License = 'CCHN-HN-00105'; Bio = 'Nội soi Tai Mũi Họng, điều trị viêm xoang và viêm mũi dị ứng.'
        SpecIds = @([int64]$spEnt.id); ClinicIds = @([int64]$cCentral.id, [int64]$cThanhXuan.id); PrimaryClinic = [int64]$cThanhXuan.id
    },
    @{
        Email = 'doctor.cxk@local.test'; Password = $DoctorPassword; Name = 'BS. CKI Đặng Hải Yến'; Phone = '0911000006'
        License = 'CCHN-HN-00106'; Bio = 'Chuyên khám Cơ Xương Khớp, đau cột sống và bệnh lý Thần kinh.'
        SpecIds = @([int64]$spOrtho.id, [int64]$spNeuro.id, [int64]$spObgyn.id); ClinicIds = @([int64]$cCauGiay.id, [int64]$cThanhXuan.id); PrimaryClinic = [int64]$cCauGiay.id
    }
)

$doctorContexts = @()
foreach ($d in $doctorSpecs) {
    $docObj = Ensure-Doctor $adminHeaders $d.Email $d.Password $d.Name $d.Phone $d.License $d.Bio $d.SpecIds $d.ClinicIds
    $docSession = Login $d.Email $d.Password
    $docHeaders = @{ Authorization = "Bearer $($docSession.token)" }
    $doctorContexts += @{ Spec = $d; Doctor = $docObj; Headers = $docHeaders; Shifts = @() }
}

# 6. Office-hour 30-minute shifts (+07:00) for the next $DaysAhead days
# Morning: 08:00-11:30 (7 slots), Afternoon: 13:30-17:00 (7 slots) => 14 slots/day per doctor
$vnOffset = [TimeSpan]::FromHours(7)
$todayVn = [DateTimeOffset]::UtcNow.ToOffset($vnOffset).Date
$slotDefinitions = @(
    @(8, 0), @(8, 30), @(9, 0), @(9, 30), @(10, 0), @(10, 30), @(11, 0),
    @(13, 30), @(14, 0), @(14, 30), @(15, 0), @(15, 30), @(16, 0), @(16, 30)
)

$rangeFrom = ([DateTimeOffset]::new($todayVn, $vnOffset)).ToUnixTimeSeconds()
$rangeTo = ([DateTimeOffset]::new($todayVn.AddDays($DaysAhead + 2), $vnOffset)).ToUnixTimeSeconds()

$totalShiftsCreated = 0
for ($di = 0; $di -lt $doctorContexts.Count; $di++) {
    $ctx = $doctorContexts[$di]
    $existing = @(Get-Page "/api/v1/doctor/work-shifts?from=$rangeFrom&to=$rangeTo" $ctx.Headers)
    $docShifts = @()
    for ($day = 1; $day -le $DaysAhead; $day++) {
        $date = $todayVn.AddDays($day)
        foreach ($hm in $slotDefinitions) {
            $startDto = [DateTimeOffset]::new($date.Year, $date.Month, $date.Day, $hm[0], $hm[1], 0, $vnOffset)
            $endDto = $startDto.AddMinutes(30)
            $shift = Ensure-Shift $ctx.Headers $ctx.Spec.PrimaryClinic $startDto.ToUnixTimeSeconds() $endDto.ToUnixTimeSeconds() $existing
            if ($shift) {
                $docShifts += $shift
                $totalShiftsCreated++
            }
        }
    }
    $ctx.Shifts = $docShifts
    Write-Host "  + $($ctx.Spec.Name): $($docShifts.Count) ca khám 30 phút (08:00-11:30 & 13:30-17:00)" -ForegroundColor Gray
}

# 7. Pre-booked appointments for testing booking, confirmation, cancellation, reschedule, records & prescriptions
# Patient 1 (patient@local.test - Nguyễn Văn An):
#   - Appt 1: Day 1, 08:00 with BS. Quân (confirmed + completed record + prescription + follow-up)
#   - Appt 2: Day 2, 09:00 with BS. Lan Anh (booked - Chờ xác nhận, sẵn sàng để test Huỷ / Đổi lịch!)
#   - Appt 3: Day 3, 14:00 with BS. Quốc Bảo (confirmed - Đã xác nhận, sẵn sàng để test Huỷ / Đổi lịch!)
$d0 = $doctorContexts[0]
$d1 = $doctorContexts[1]
$d2 = $doctorContexts[2]
$d3 = $doctorContexts[3]
$d4 = $doctorContexts[4]
$d5 = $doctorContexts[5]

$apptP1Main = Ensure-Appointment $p1.Headers $d0.Shifts[0] 'Khám sức khỏe tổng quát và kiểm tra huyết áp định kỳ' 'p1-main'
$apptP1Main = Ensure-Confirmed $d0.Headers $apptP1Main

$apptP1CancelTest1 = Ensure-Appointment $p1.Headers $d1.Shifts[16] 'Tư vấn tim mạch và đo điện tâm đồ' 'p1-cancel-1'
$apptP1CancelTest2 = Ensure-Appointment $p1.Headers $d4.Shifts[36] 'Khám đau họng và kiểm tra xoang mũi' 'p1-cancel-2'
$apptP1CancelTest2 = Ensure-Confirmed $d4.Headers $apptP1CancelTest2

# Other patients' booked appointments (tests doctor queue + proves occupied slots don't collide)
$apptP2 = Ensure-Appointment $p2.Headers $d0.Shifts[1] 'Đau đầu nhẹ và kiểm tra mỡ máu' 'p2-d0'
$apptP3 = Ensure-Appointment $p3.Headers $d0.Shifts[2] 'Tái khám huyết áp định kỳ' 'p3-d0'
$apptP3 = Ensure-Confirmed $d0.Headers $apptP3
$apptP4 = Ensure-Appointment $p4.Headers $d2.Shifts[3] 'Tư vấn dinh dưỡng cho bé' 'p4-d2'
$apptP5 = Ensure-Appointment $p5.Headers $d3.Shifts[4] 'Khám viêm da dị ứng theo mùa' 'p5-d3'
$apptP5 = Ensure-Confirmed $d3.Headers $apptP5
Ensure-Appointment $p2.Headers $d5.Shifts[5] 'Đau mỏi vai gáy do ngồi máy tính' 'p2-d5' | Out-Null

# 8. Clinical record, prescription, follow-up & medication reminders for patient@local.test
if ($apptP1Main) {
    $record = Ensure-Record $d0.Headers $apptP1Main.id `
        'Khám định kỳ, thỉnh thoảng hơi mệt buổi chiều' `
        'Nhịp tim đều 72 lần/phút, huyết áp 118/76 mmHg, phổi thông khí đều hai bên' `
        'Tình trạng sức khỏe ổn định, thiếu vitamin D nhẹ' `
        'Bổ sung Vitamin D3 hằng ngày, theo dõi huyết áp tại nhà và ngủ đủ giấc' `
        'Dữ liệu mẫu phục vụ kiểm thử hệ thống MediCare'

    if ($record) {
        $rxItems = @(
            @{
                medicationId = [int64]$medVitD.id; doseText = '1 viên'; route = 'oral'
                frequencyText = 'Ngày 1 lần sau ăn sáng'; durationDays = 30; quantity = 30
                instructions = 'Uống cùng bữa ăn sáng để hấp thu tốt hơn'
            },
            @{
                medicationId = [int64]$medPara.id; doseText = '1 viên khi sốt hoặc đau đầu'; route = 'oral'
                frequencyText = 'Cách nhau tối thiểu 6 giờ khi cần'; durationDays = 5; quantity = 10
                instructions = 'Không dùng quá 4 viên mỗi ngày'
            }
        )
        $rx = Ensure-Prescription $d0.Headers $p1.Headers $record.id $rxItems 'Uống thuốc theo đúng hướng dẫn và tái khám đúng hẹn.'

        $followStart = ([DateTimeOffset]::new($todayVn.AddDays(14), $vnOffset)).ToUnixTimeSeconds()
        $followEnd = ([DateTimeOffset]::new($todayVn.AddDays(21), $vnOffset)).ToUnixTimeSeconds()
        Ensure-FollowUp $d0.Headers $record.id $followStart $followEnd 'Tái khám kiểm tra lại chỉ số huyết áp và sức khỏe tổng quát sau 2 tuần.' | Out-Null

        # Seed a medication reminder plan linked to the first prescribed item if none exists
        $existingPlans = Get-Page '/api/v1/me/medication-reminders?page=0&size=20' $p1.Headers
        if ($existingPlans.Count -eq 0 -and $rx -and $rx.items.Count -gt 0) {
            $firstItem = $rx.items[0]
            Invoke-Api '/api/v1/me/medication-reminders' 'Post' $p1.Headers @{
                medicationId = [int64]$firstItem.medicationId
                prescriptionItemId = [int64]$firstItem.id
                doseText = $firstItem.doseText
                startsOn = $todayVn.ToString('yyyy-MM-dd')
                endsOn = $todayVn.AddDays(30).ToString('yyyy-MM-dd')
                timezone = 'Asia/Ho_Chi_Minh'
                times = @(@{ localTime = '08:00'; weekdaysMask = 127 })
            } -Optional | Out-Null
        }
    }
}

# 9. Seed sample deposit QR transactions (1 paid deposit for apptP1Main, 1 pending VietQR for apptP1CancelTest1)
if ($apptP1Main) {
    $depPaid = Invoke-Api "/api/v1/me/appointments/$($apptP1Main.id)/deposit" 'Post' (@{ Authorization = $p1.Headers.Authorization; 'Idempotency-Key' = "seed-dep-paid-$($apptP1Main.id)" }) @{ amountMinor = 100000 } -Optional
    if ($depPaid -and $depPaid.status -eq 'pending') {
        Invoke-Api "/api/v1/me/deposits/$($depPaid.id)/confirm-sandbox" 'Post' $p1.Headers @{ version = [int64]$depPaid.version } -Optional | Out-Null
    }
}
if ($apptP1CancelTest1) {
    Invoke-Api "/api/v1/me/appointments/$($apptP1CancelTest1.id)/deposit" 'Post' (@{ Authorization = $p1.Headers.Authorization; 'Idempotency-Key' = "seed-dep-pending-$($apptP1CancelTest1.id)" }) @{ amountMinor = 150000 } -Optional | Out-Null
}

Write-Host ''
Write-Host 'Hoàn tất nạp dữ liệu tiếng Việt phong phú vào MediCare!' -ForegroundColor Green
Write-Host "  Chuyên khoa (8): Nội tổng quát, Tim mạch, Nhi khoa, Da liễu, Tai Mũi Họng, Cơ Xương Khớp, Thần kinh, Sản Phụ khoa"
Write-Host "  Cơ sở khám (3):  $($cCentral.name), $($cCauGiay.name), $($cThanhXuan.name)"
Write-Host "  Bác sĩ (6):      doctor@local.test, doctor.timmach@local.test, doctor.nhi@local.test, doctor.dalieu@local.test, doctor.tmh@local.test, doctor.cxk@local.test (MK: $DoctorPassword)"
Write-Host "  Bệnh nhân (5):   patient@local.test, patient2..5@local.test (MK: $PatientPassword)"
Write-Host "  Ca khám 30 phút: $totalShiftsCreated khung giờ hành chính (08:00-11:30 & 13:30-17:00 trong $DaysAhead ngày tới)"
Write-Host "  Lịch đã đặt sẵn cho patient@local.test: 3 lịch (gồm lịch chờ xác nhận & đã xác nhận để test Huỷ / Đổi lịch)"
