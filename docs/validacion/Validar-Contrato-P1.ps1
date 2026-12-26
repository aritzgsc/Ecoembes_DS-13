# Revisión del contrato OpenAPI de P1 en el servidor actual. Con ayuda de ChatGPT.
param([string]$Eco='http://127.0.0.1:8080')
$ErrorActionPreference='Stop'
$api=Invoke-RestMethod "$Eco/v3/api-docs"
$expected=@(
    @('post','/api/auth/login'), @('post','/api/auth/logout'),
    @('get','/api/containers'), @('post','/api/containers'),
    @('get','/api/containers/{containerId}/readings'), @('post','/api/containers/{containerId}/readings'),
    @('get','/api/zones/{postalCode}/containers'), @('get','/api/plants'),
    @('get','/api/plants/{plantId}/capacity'), @('get','/api/plants/{plantId}/assignments'),
    @('post','/api/plants/{plantId}/assignments')
)
foreach ($operation in $expected) {
    $method=$operation[0]
    $path=$operation[1]
    $route=$api.paths.PSObject.Properties[$path]
    if ($null -eq $route -or $null -eq $route.Value.PSObject.Properties[$method]) { throw "Falta $method $path" }
    Write-Host "OK $method $path"
}
Write-Host 'Las once operaciones REST de P1 están presentes en el servidor actual.'
