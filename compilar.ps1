# Compila o app no Windows: .\compilar.ps1  ->  FreeMyTV.apk nesta pasta.
# Precisa do Git (Git Bash), do Java 17 e do Android SDK (build-tools 34.0.0 e platforms\android-34).
# A chave de assinatura fica fora do projeto: sem a mesma chave, a TV recusa a atualizacao. Guarde uma copia dela.
param(
    [string]$Chave = "$env:USERPROFILE\freemytv-chave\freemytv.keystore",
    [string]$Sdk = "$env:USERPROFILE\android-sdk"
)
$ErrorActionPreference = 'Stop'

$jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue |
    Sort-Object Name | Select-Object -Last 1
if (-not $jdk) { throw 'Java 17 nao encontrado (o d8 do build-tools 34 falha com o Java 21).' }
$bash = 'C:\Program Files\Git\bin\bash.exe'
if (-not (Test-Path $bash)) { throw 'Git Bash nao encontrado.' }
if (-not (Test-Path "$Sdk\build-tools\34.0.0")) { throw "Android SDK nao encontrado em $Sdk." }
if (-not (Test-Path $Chave)) { throw "Chave nao encontrada: $Chave. Restaure a sua copia; uma chave nova obriga a desinstalar o app da TV." }

# Pasta temporaria de caminho curto: as ferramentas do Android falham com caminhos longos.
$obra = Join-Path $env:TEMP 'freemytv-build'
if (Test-Path $obra) { Remove-Item $obra -Recurse -Force }
New-Item -ItemType Directory $obra | Out-Null
Copy-Item "$PSScriptRoot\app", "$PSScriptRoot\build.sh" $obra -Recurse

$env:JAVA_HOME = $jdk.FullName
$env:ANDROID_HOME = $Sdk
$env:FREEMYTV_KEYSTORE = $Chave
if (-not $env:FREEMYTV_KEYSTORE_PASS) { $env:FREEMYTV_KEYSTORE_PASS = 'freemytv' }   # a senha padrao do build.sh
Push-Location $obra
try {
    $ErrorActionPreference = 'Continue'   # avisos do javac saem no stderr e nao sao erro
    & $bash build.sh --generic
    $codigo = $LASTEXITCODE
} finally {
    $ErrorActionPreference = 'Stop'
    Pop-Location
}
if ($codigo -ne 0 -or -not (Test-Path "$obra\FreeMyTV.apk")) { throw "A compilacao falhou (codigo $codigo)." }
Copy-Item "$obra\FreeMyTV.apk" "$PSScriptRoot\FreeMyTV.apk" -Force
"Pronto: $PSScriptRoot\FreeMyTV.apk"
