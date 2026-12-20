param(
    [switch]$SkipTests
)
$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "E:\Tools\jdk-25\jdk-25.0.2"
$env:MAVEN_OPTS = "-Xmx512m"
$mvn = "E:\Tools\apache-maven-3.9.16\bin\mvn.cmd"
$repo = "E:\Tools\maven-repository"

Write-Host "[TMS-WMS-IoT] Running backend build..." -ForegroundColor Cyan
$argsList = @("-o", "-f", "E:\Projects\TMS-WMS-IoT\backend\pom.xml", "-Dmaven.repo.local=$repo")
if ($SkipTests) {
    $argsList += @("package", "-DskipTests")
} else {
    $argsList += @("test")
}
& $mvn @argsList
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "[TMS-WMS-IoT] Backend OK." -ForegroundColor Green
