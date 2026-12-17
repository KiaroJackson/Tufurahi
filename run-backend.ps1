param([string]$Profile = "")
. $PROFILE
Set-Location "$PSScriptRoot\backend"
if ($Profile) {
    mvn spring-boot:run "-Dspring-boot.run.profiles=$Profile"
} else {
    mvn spring-boot:run
}
