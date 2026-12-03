# Script de validación de P2 generado con ayuda de ChatGPT.
# Lanza desde PowerShell con los tres servicios en ejecución y bases de demostración.
param(
    [string]$Eco = 'http://127.0.0.1:8080',
    [string]$Plas = 'http://127.0.0.1:8081',
    [string]$SocketHost = '127.0.0.1',
    [int]$SocketPort = 8082
)

$ErrorActionPreference = 'Stop'
$today = (Get-Date).Date
$iso = $today.ToString('yyyy-MM-dd')
$container = 'P2-DEMO-' + (Get-Date -Format 'yyyyMMddHHmmssfff')

function Invoke-Check {
    param([string]$Method, [string]$Uri, [int]$Expected, $Body = $null)
    $arguments = @{ Method = $Method; Uri = $Uri; UseBasicParsing = $true; TimeoutSec = 10 }
    if ($null -ne $Body) {
        $arguments['ContentType'] = 'application/json'
        $arguments['Body'] = $Body | ConvertTo-Json -Compress -Depth 6
    }
    try {
        $response = Invoke-WebRequest @arguments
        $status = [int]$response.StatusCode
        $content = $response.Content
    } catch {
        if ($null -eq $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
        $content = ''
    }
    if ($status -ne $Expected) {
        throw ('{0} {1} devolvió {2}. Esperado {3}.' -f $Method, ($Uri -replace 'token=\d+', 'token=…'), $status, $Expected)
    }
    Write-Host ('[{0}] {1} {2}' -f $status, $Method, ($Uri -replace 'token=\d+', 'token=…'))
    if ($status -lt 400 -and $content -and $status -ne 204) { return ($content | ConvertFrom-Json) }
}

function Invoke-SocketLine {
    param([string]$HostName, [int]$Port, [string]$Message)
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $connection = $client.ConnectAsync($HostName, $Port)
        if (-not $connection.Wait(3000)) { throw 'Timeout al conectar a ContSocket.' }
        $client.ReceiveTimeout = 3000
        $client.SendTimeout = 3000
        $stream = $client.GetStream()
        $encoding = [Text.UTF8Encoding]::new($false)
        $writer = [IO.StreamWriter]::new($stream, $encoding)
        $reader = [IO.StreamReader]::new($stream, $encoding)
        $writer.NewLine = [string][char]10
        $writer.WriteLine($Message)
        $writer.Flush()
        return $reader.ReadLine()
    } finally { $client.Dispose() }
}

# API del personal y del sensor.
$auth = Invoke-Check POST "$Eco/api/auth/login" 200 @{ email = 'ana.garcia@ecoembes.es'; password = 'ana123' }
$token = $auth.token
$null = Invoke-Check POST "$Eco/api/auth/login" 401 @{ email = 'ana.garcia@ecoembes.es'; password = 'incorrecta' }
$null = Invoke-Check GET "$Eco/api/containers?token=$token" 200
$created = Invoke-Check POST "$Eco/api/containers?token=$token" 201 @{ id = $container; address = 'Calle demo 13'; postalCode = '48009'; capacity = 100 }
if ($null -ne $created.packageCount) { throw 'El alta ya tiene lectura.' }
$null = Invoke-Check POST "$Eco/api/containers/$container/readings" 201 @{ packageCount = 85 }
$null = Invoke-Check POST "$Eco/api/containers/$container/readings" 409 @{ packageCount = 90 }
$history = @(Invoke-Check GET "$Eco/api/containers/$container/readings?from=$iso&to=$iso&token=$token" 200)
if ($history.Count -ne 1 -or $history[0].packageCount -ne 85) { throw 'Historial incorrecto.' }
$zone = @(Invoke-Check GET "$Eco/api/zones/48009/containers?date=$iso&token=$token" 200)
if (-not ($zone | Where-Object { $_.id -eq $container -and $_.fillLevel -eq 'RED' })) { throw 'Nivel de llenado incorrecto.' }

# Capacidad declarada a través de ambas integraciones.
$null = Invoke-Check GET "$Eco/api/plants?token=$token" 200
$plasCapacity = Invoke-Check GET "$Plas/api/capacity/$iso" 200
$ecoPlas = Invoke-Check GET "$Eco/api/plants/PLASSB/capacity?date=$iso&token=$token" 200
if ([Math]::Abs($ecoPlas.totalTons - $plasCapacity.totalTons) -gt 1e-8) { throw 'Capacidad REST distinta.' }
$socketCapacity = Invoke-SocketLine $SocketHost $SocketPort "CAPACITY|$iso"
if ($socketCapacity -notmatch "^OK\|$iso\|[0-9.]+$") { throw "Respuesta TCP incorrecta: $socketCapacity" }
Write-Host "TCP $socketCapacity"
if ((Invoke-SocketLine $SocketHost $SocketPort 'CAPACITY|fecha-invalida') -ne 'ERROR|BAD_REQUEST') { throw 'TCP inválido sin error.' }
$before = Invoke-Check GET "$Eco/api/plants/CONTSOCKET/capacity?date=$iso&token=$token" 200
$socketTons = [double]::Parse($socketCapacity.Split('|')[2], [Globalization.CultureInfo]::InvariantCulture)
if ([Math]::Abs($before.totalTons - $socketTons) -gt 1e-8) { throw 'Capacidad TCP distinta.' }
$outside = $today.AddDays(10).ToString('yyyy-MM-dd')
$null = Invoke-Check GET "$Eco/api/plants/CONTSOCKET/capacity?date=$outside&token=$token" 400

# Asignación, auditoría y efecto exacto sobre los totales.
$request = @{ date = $iso; containerIds = @($container) }
$assignment = Invoke-Check POST "$Eco/api/plants/CONTSOCKET/assignments?token=$token" 201 $request
$null = Invoke-Check POST "$Eco/api/plants/CONTSOCKET/assignments?token=$token" 409 $request
$assignments = @(Invoke-Check GET "$Eco/api/plants/CONTSOCKET/assignments?date=$iso&token=$token" 200)
if (-not ($assignments | Where-Object { $_.id -eq $assignment.id -and $_.assignedBy -eq 'ana.garcia@ecoembes.es' })) {
    throw 'No aparece el autor de la asignación.'
}
$after = Invoke-Check GET "$Eco/api/plants/CONTSOCKET/capacity?date=$iso&token=$token" 200
if ([Math]::Abs(($before.availableTons - $after.availableTons) - 0.00255) -gt 1e-8) { throw 'Descuento incorrecto.' }

# Verificar la recepción de la asignación de Ecoembes en la consola de ContSocket.

# API PlasSB: mismo identificador y contenido, después conflicto.
$notice = @{ assignmentId = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds(); date = $iso; containerCount = 1; packageCount = 85 }
$null = Invoke-Check POST "$Plas/api/assignments" 204 $notice
$null = Invoke-Check POST "$Plas/api/assignments" 204 $notice
$notice.packageCount = 86
$null = Invoke-Check POST "$Plas/api/assignments" 409 $notice

$null = Invoke-Check POST "$Eco/api/auth/logout?token=$token" 204
$null = Invoke-Check GET "$Eco/api/containers?token=$token" 401
Write-Host "Comprobaciones correctas. Contenedor $container | asignación $($assignment.id)."
