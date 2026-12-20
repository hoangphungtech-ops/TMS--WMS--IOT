$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "E:\Tools\jdk-25\jdk-25.0.2"
$env:MAVEN_OPTS = "-Xmx512m"
$env:SPRING_PROFILES_ACTIVE = "dev"

Write-Host "[TMS-WMS-IoT] Starting Spring Boot backend on http://localhost:8080 (MySQL via Docker)..." -ForegroundColor Cyan
Set-Location "E:\Projects\TMS-WMS-IoT\backend"
& "E:\Tools\apache-maven-3.9.16\bin\mvn.cmd" -o "-Dmaven.repo.local=E:\Tools\maven-repository" spring-boot:run
