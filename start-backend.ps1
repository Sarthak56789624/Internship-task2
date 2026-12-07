$ErrorActionPreference = "Stop"

# Ensure Java 21+ is used (overrides older Oracle javapath shims if present)
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $jdk25 = "C:\Program Files\Java\jdk-25"
    if (Test-Path "$jdk25\bin\java.exe") {
        $env:JAVA_HOME = $jdk25
    }
}

# Prompt securely for MySQL password if DB_PASSWORD is not already set in the environment
if (-not $env:DB_PASSWORD) {
    $securePwd = Read-Host "Enter MySQL password for user '$($env:DB_USERNAME ?? 'root')' (leave blank if none)" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePwd)
    try {
        $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

Write-Host "Starting SheetFlow PDF Spring Boot backend on http://localhost:8080 ..." -ForegroundColor Cyan
Set-Location (Join-Path $PSScriptRoot "backend")
& .\mvnw.cmd spring-boot:run
