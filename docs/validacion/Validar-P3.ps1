# Validación P3 preparada con ayuda de ChatGPT. Ejecutar contra las 4 aplicaciones locales.
# Crea datos de demostración sin borrar ni restaurar bases de datos.
param(
    [string]$Web = "http://127.0.0.1:8083",
    [string]$Eco = "http://127.0.0.1:8080"
)
$ErrorActionPreference = 'Stop'
$today = (Get-Date).ToString('yyyy-MM-dd')
$prefix = 'P3-DEMO-' + (Get-Date -Format 'yyyyMMddHHmmssfff')
$ids = @("$prefix-A", "$prefix-B")

function CheckText([string]$Html, [string]$Expected) {
    if (-not $Html.Contains($Expected)) { throw "No aparece el texto esperado: $Expected" }
}
function Visit([string]$Path) {
    return (Invoke-WebRequest -UseBasicParsing -Uri "$Web$Path" -WebSession $session -TimeoutSec 20).Content
}
function Submit([string]$Path, $Data) {
    $request = @{UseBasicParsing=$true; Uri="$Web$Path"; Method='POST'; WebSession=$session; ContentType='application/x-www-form-urlencoded'; Body=$Data; TimeoutSec=20}
    return (Invoke-WebRequest @request).Content
}
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession

# Sin sesión y con sesión: inicio de sesión desde la interfaz, no API directa.
CheckText (Visit '/') 'Acceso del personal'
CheckText (Submit '/login' @{email='ana.garcia@ecoembes.es'; password='ana123'}) 'Panel de Ecoembes'
Write-Host 'OK login y página protegida'

foreach ($id in $ids) {
    $html = Submit '/containers' @{id=$id; address='Calle demo 13'; postalCode='48009'; capacity='1000'}
    CheckText $html $id
    # El sensor no es una pantalla del personal. Esta petición equivale a usar Swagger.
    $count = if ($id.EndsWith('-A')) { 100 } else { 200 }
    $reading = Invoke-RestMethod -Uri "$Eco/api/containers/$id/readings" -Method POST -ContentType 'application/json' -Body (@{packageCount=$count} | ConvertTo-Json -Compress)
    if ($reading.packageCount -ne $count) { throw 'Lectura del sensor incorrecta.' }
}
Write-Host 'OK alta de dos contenedores y lectura del sensor'

$zoneHtml = Visit "/zones?postalCode=48009&date=$today"
foreach ($id in $ids) { CheckText $zoneHtml $id }
CheckText (Visit "/readings?containerId=$($ids[0])&from=$today&to=$today") '100'
Write-Host 'OK consulta por zona e histórico'

# ContSocket tiene capacidad positiva todos los días en su perfil; se necesita capacidad libre.
CheckText (Visit "/plants?plantId=CONTSOCKET&date=$today") 'Disponible'
$assignmentPage = Visit "/assignments?plantId=CONTSOCKET&date=$today"
foreach ($id in $ids) { CheckText $assignmentPage $id }
$body = "plantId=CONTSOCKET&date=$today&containerIds=$($ids[0])&containerIds=$($ids[1])"
$assigned = Submit '/assignments' $body
CheckText $assigned '2 contenedores, 300 envases'
CheckText $assigned $ids[0]
CheckText $assigned $ids[1]
Write-Host 'OK asignación múltiple y visualización del resultado'

# El servidor debe conservar su regla contra duplicados.
$duplicate = Submit '/assignments' $body
CheckText $duplicate 'ya está asignado'
CheckText (Submit '/logout' '') 'Acceso del personal'
CheckText (Visit '/containers') 'Acceso del personal'
Write-Host "OK rechazo duplicado y logout. Revisar además el aviso en la consola ContSocket ($prefix)."
