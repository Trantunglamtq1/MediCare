param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$PatientEmail = 'patient.demo@example.invalid',
    [string]$PatientPassword = 'Demo-patient-password-123!',
    [string]$PatientName = 'Demo Patient',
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
        [object]$Body
    )
    $params = @{
        Uri = "$BaseUrl$Path"
        Method = $Method
        Headers = $Headers
    }
    if ($null -ne $Body) {
        $params.ContentType = 'application/json'
        $params.Body = ($Body | ConvertTo-Json -Depth 8)
    }
    Invoke-RestMethod @params
}

function Get-Session {
    param([string]$Email, [string]$Password)
    Invoke-Api '/api/v1/auth/login' 'Post' @{} @{ email = $Email; password = $Password }
}

Write-Host "Seeding synthetic data through $BaseUrl ..." -ForegroundColor Cyan

# Registration is intentionally idempotent: an existing demo account is reused.
try {
    Invoke-Api '/api/v1/auth/register' 'Post' @{} @{ email = $PatientEmail; fullName = $PatientName; password = $PatientPassword } | Out-Null
    Write-Host "Created patient: $PatientEmail" -ForegroundColor Green
} catch {
    Write-Host "Patient already exists or registration was rejected; trying login." -ForegroundColor Yellow
}

$patientSession = Get-Session $PatientEmail $PatientPassword
$patientHeaders = @{ Authorization = "Bearer $($patientSession.token)" }

Invoke-Api '/api/v1/me/profile' 'Patch' $patientHeaders @{
    fullName = $PatientName
    birthDate = '1995-05-15'
    sex = 'other'
    phone = '0900000000'
    address = 'Synthetic address for local development'
} | Out-Null

$existingMetrics = Invoke-Api '/api/v1/me/health-metrics?page=0&size=50' 'Get' $patientHeaders
if ([int]$existingMetrics.total -eq 0) {
    $now = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
    @(
        @{ metricType = 'weight'; valuePrimary = 68.4; unit = 'kg'; measuredAt = $now - (2 * 86400); note = 'Synthetic local weight' }
        @{ metricType = 'blood_pressure'; valuePrimary = 118; valueSecondary = 76; unit = 'mmHg'; measuredAt = $now - (4 * 86400); note = 'Synthetic local blood pressure' }
        @{ metricType = 'heart_rate'; valuePrimary = 72; unit = 'bpm'; measuredAt = $now - (5 * 86400); note = 'Synthetic local heart rate' }
        @{ metricType = 'height'; valuePrimary = 172; unit = 'cm'; measuredAt = $now - (30 * 86400); note = 'Synthetic local height' }
        @{ metricType = 'blood_glucose'; valuePrimary = 5.2; unit = 'mmol/L'; measuredAt = $now - (1 * 86400); note = 'Synthetic local glucose' }
    ) | ForEach-Object {
        Invoke-Api '/api/v1/me/health-metrics' 'Post' $patientHeaders $_ | Out-Null
    }
    Write-Host 'Created 5 synthetic health metrics.' -ForegroundColor Green
} else {
    Write-Host "Kept existing patient metrics ($($existingMetrics.total) records)." -ForegroundColor Yellow
}

# Admin data is optional; pass the same credentials used for MEDICARE_BOOTSTRAP_*.
if ($AdminEmail -and $AdminPassword) {
    $adminSession = Get-Session $AdminEmail $AdminPassword
    $adminHeaders = @{ Authorization = "Bearer $($adminSession.token)" }
    $specialties = Invoke-Api '/api/v1/admin/specialties?page=0&size=50' 'Get' $adminHeaders
    if ([int]$specialties.total -eq 0) {
        @(
            @{ code = 'DEMO-GENERAL'; name = 'General Medicine (Demo)' }
            @{ code = 'DEMO-CARDIO'; name = 'Cardiology (Demo)' }
            @{ code = 'DEMO-DERMA'; name = 'Dermatology (Demo)' }
        ) | ForEach-Object {
            Invoke-Api '/api/v1/admin/specialties' 'Post' $adminHeaders $_ | Out-Null
        }
        Write-Host 'Created 3 synthetic specialties.' -ForegroundColor Green
    } else {
        Write-Host "Kept existing specialties ($($specialties.total) records)." -ForegroundColor Yellow
    }
}

Write-Host ''
Write-Host 'Demo login:' -ForegroundColor Cyan
Write-Host "  Patient email:    $PatientEmail"
Write-Host "  Patient password: $PatientPassword"
Write-Host '  Web:              http://localhost:5173'
Write-Host '  Android emulator: http://10.0.2.2:8080'
