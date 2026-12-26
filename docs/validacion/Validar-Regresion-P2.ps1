# Verificación complementaria P2 preparada con ayuda de ChatGPT.
# Ejecutar únicamente con datos ficticios en las aplicaciones locales.
param([string]$Eco='http://127.0.0.1:8080', [string]$Plas='http://127.0.0.1:8081')
$ErrorActionPreference='Stop'
$date=(Get-Date).ToString('yyyy-MM-dd')
$id='P2-REG-' + (Get-Date -Format 'yyyyMMddHHmmssfff')

function SendJson([string]$Uri,$Data) {
    Invoke-RestMethod -Uri $Uri -Method POST -ContentType 'application/json' -Body ($Data | ConvertTo-Json -Compress)
}
$auth=SendJson "$Eco/api/auth/login" @{email='ana.garcia@ecoembes.es';password='ana123'}
$token=$auth.token
try {
    $remote=Invoke-RestMethod "$Plas/api/capacity/$date"
    $before=Invoke-RestMethod "$Eco/api/plants/PLASSB/capacity?date=$date&token=$token"
    if ([Math]::Abs($before.totalTons-$remote.totalTons) -gt 1e-8) { throw 'Capacidad REMOTA distinta.' }
    if ($before.availableTons -lt 0.003) { throw 'Capacidad insuficiente para la prueba, elegir otro día.' }
    $null=SendJson "$Eco/api/containers?token=$token" @{id=$id;address='Demo';postalCode='48009';capacity=1000}
    $null=SendJson "$Eco/api/containers/$id/readings" @{packageCount=100}
    $assignment=SendJson "$Eco/api/plants/PLASSB/assignments?token=$token" @{date=$date;containerIds=@($id)}
    if ($assignment.totalPackages -ne 100 -or $assignment.containerCount -ne 1) { throw 'Totales incorrectos.' }
    $after=Invoke-RestMethod "$Eco/api/plants/PLASSB/capacity?date=$date&token=$token"
    if ([Math]::Abs(($before.availableTons-$after.availableTons)-0.003) -gt 1e-8) { throw 'Capacidad disponible incorrecta.' }
    Start-Sleep -Seconds 6
    Write-Host "Asignación $($assignment.id) registrada en Ecoembes. Contrastar su aviso en la consola PlasSB: 1 contenedor y 100 envases."
} finally {
    $null=Invoke-RestMethod -Uri "$Eco/api/auth/logout?token=$token" -Method POST
}
