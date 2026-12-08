$ErrorActionPreference = "Stop"

$rootDir = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $rootDir ".env"

if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line.Split("=", 2)
            $key = $parts[0].Trim()
            $val = $parts[1].Trim()
            [Environment]::SetEnvironmentVariable($key, $val, "Process")
        }
    }
    Write-Host "Loaded environment variables from .env"
} else {
    Write-Warning ".env not found in $rootDir. Copy .env.example to .env and configure DB_PASSWORD & JWT_SECRET."
}

if (-not $env:JAVA_HOME) {
    $jbr = "D:\Applications\Android studio\jbr"
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr }
}

if (-not $env:SPRING_PROFILES_ACTIVE) {
    $env:SPRING_PROFILES_ACTIVE = "dev"
}

Push-Location (Join-Path $rootDir "backend")
try {
    & .\gradlew.bat bootRun --console=plain
} finally {
    Pop-Location
}
