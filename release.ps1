# Builds and releases all Minecraft versions of this mod. See RELEASING.md
#   release.ps1            asks what to do
#   release.ps1 -Test      builds and checks everything, uploads nothing
#   release.ps1 -Publish   the same, then uploads after a confirmation
param([switch]$Test, [switch]$Publish)

$ErrorActionPreference = 'Stop'

function Read-Property([string]$directory, [string]$name) {
    $line = Get-Content (Join-Path $directory 'gradle.properties') | Where-Object { $_ -match "^\s*$name\s*=" } | Select-Object -First 1
    if ($line) { return ($line -split '=', 2)[1].Trim() }
    return $null
}

# Gradle needs Java 21 here, newer versions are not supported by the Gradle versions in use (8.8 and 8.14).
function Find-Java21 {
    $candidates = @($env:JAVA_HOME)
    $candidates += Get-ChildItem "$env:USERPROFILE\.jdks", "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue |
        ForEach-Object { $_.FullName }
    foreach ($candidate in $candidates) {
        if (-not $candidate) { continue }
        $info = Join-Path $candidate 'release'
        if ((Test-Path $info) -and (Select-String -Path $info -Pattern '^JAVA_VERSION="21[."]' -Quiet)) { return $candidate }
    }
    throw 'Kein JDK 21 gefunden. Installiere eins, z. B. in IntelliJ, oder setze JAVA_HOME.'
}

# Runs a Gradle task in every project and stops the script at the first failure.
function Invoke-Gradle([string]$task, [string]$release, [string]$hint) {
    foreach ($project in $projects) {
        Write-Host "`n=== $($project.Version): $task ===" -ForegroundColor Cyan
        Push-Location $project.Path
        try {
            # The empty input keeps Gradle from reading the answers meant for this script.
            $null | & "$env:JAVA_HOME\bin\java.exe" -cp 'gradle\wrapper\gradle-wrapper.jar' org.gradle.wrapper.GradleWrapperMain `
                $task "-Prelease=$release" "-PchangelogFile=$changelog" '--console=plain' | Out-Host
            $exitCode = $LASTEXITCODE
        } finally {
            Pop-Location
        }
        if ($exitCode -ne 0) {
            Write-Host "`nFehler bei $($project.Version), abgebrochen. $hint" -ForegroundColor Red
            exit 1
        }
    }
}

if (-not $Test -and -not $Publish) {
    Write-Host '[1] Testen (es wird nichts hochgeladen)'
    Write-Host '[2] Veröffentlichen (Modrinth und CurseForge)'
    $choice = Read-Host 'Auswahl'
    if ($choice -eq '2') { $Publish = $true }
    elseif ($choice -ne '1') { Write-Host 'Abgebrochen.'; exit 1 }
}

$env:JAVA_HOME = Find-Java21
$changelog = Join-Path $PSScriptRoot 'CHANGELOG.md'

# The projects in release_with are uploaded first, this one last: Fabric, Forge (1.20.1), NeoForge (1.21.1).
$paths = @()
$others = Read-Property $PSScriptRoot 'release_with'
if ($others) {
    $paths += $others -split ',' | ForEach-Object { (Resolve-Path (Join-Path $PSScriptRoot $_.Trim())).Path }
}
$paths += $PSScriptRoot
$projects = @($paths | ForEach-Object {
    [pscustomobject]@{ Path = $_; Version = (Read-Property $_ 'mod_version'); Minecraft = (Read-Property $_ 'minecraft_version') }
})

# 4.0.0-beta.1 and 4.0.0-beta.1-C6 belong together.
$versions = @($projects | ForEach-Object { $_.Version -replace '-C\d+$', '' } | Select-Object -Unique)
if ($versions.Count -ne 1) {
    Write-Host "Die Versionen passen nicht zusammen: $(($projects | ForEach-Object { $_.Version }) -join ', ')" -ForegroundColor Red
    exit 1
}
$version = $versions[0]

Invoke-Gradle 'publishMods' 'false' 'Es wurde nichts hochgeladen.'
if (-not $Publish) {
    Write-Host "`nTest bestanden, es wurde nichts hochgeladen. Zeilen mit 'Blocks a real release' musst du vor dem Release noch beheben." -ForegroundColor Green
    exit 0
}

# All projects have to be ready before the first file goes online.
Invoke-Gradle 'checkRelease' 'true' 'Es wurde nichts hochgeladen.'

Write-Host "`nDas wird auf Modrinth und CurseForge veröffentlicht:" -ForegroundColor Yellow
foreach ($project in $projects) {
    Write-Host "  $(Read-Property $project.Path 'publish_name') $($project.Version) für Minecraft $($project.Minecraft) ($(Read-Property $project.Path 'publish_loaders'))"
}
$answer = Read-Host "Zum Veröffentlichen die Version eintippen ($version)"
if ("$answer".Trim() -ne $version) {
    Write-Host 'Abgebrochen, es wurde nichts hochgeladen.'
    exit 1
}

Invoke-Gradle 'publishMods' 'true' 'Ein Teil kann schon online sein. Wie es weitergeht, steht in RELEASING.md.'
Write-Host "`nFertig, $version ist hochgeladen. CurseForge prüft neue Dateien noch, bevor sie öffentlich sind." -ForegroundColor Green
