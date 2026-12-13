# Prepara um video para ser wallpaper do app: .\adicionar-wallpaper.ps1 -Video C:\...\video.mp4 -Nome samurai
# Cria em app\assets: <nome>.mp4 (sem som), <nome>.jpg (primeira imagem) e <nome>.bin (miniatura em cinza, 96 x 54,
# 10 por segundo, que o vidro da tela inicial usa). Depois rode .\compilar.ps1. O video deve ser MP4 H.264, ate 1080p.
param([Parameter(Mandatory)][string]$Video, [Parameter(Mandatory)][ValidatePattern('^[a-z0-9]+$')][string]$Nome)
$ErrorActionPreference = 'Stop'
$destino = Join-Path $PSScriptRoot 'app\assets'
$Video = (Resolve-Path $Video).Path

# A faixa de som vira espaco livre, do mesmo tamanho: nada muda de lugar e nao precisa converter o video.
$b = [IO.File]::ReadAllBytes($Video)
function Read-Size([int]$o) { ([int64]$b[$o] -shl 24) -bor ([int64]$b[$o + 1] -shl 16) -bor ([int64]$b[$o + 2] -shl 8) -bor $b[$o + 3] }
function Find-Boxes([int64]$a, [int64]$z) {
    while ($a + 8 -le $z) {
        $n = Read-Size $a; $cab = 8
        if ($n -eq 1) { $n = ((Read-Size ($a + 8)) -shl 32) -bor (Read-Size ($a + 12)); $cab = 16 }
        if ($n -eq 0) { $n = $z - $a }
        if ($n -lt $cab -or $a + $n -gt $z) { return }
        [pscustomobject]@{ Tipo = [Text.Encoding]::ASCII.GetString($b, $a + 4, 4); De = $a; Dentro = $a + $cab; Ate = $a + $n }
        $a += $n
    }
}
$codec = ''
foreach ($moov in Find-Boxes 0 $b.Length | Where-Object Tipo -eq 'moov') {
    foreach ($trak in Find-Boxes $moov.Dentro $moov.Ate | Where-Object Tipo -eq 'trak') {
        $mdia = Find-Boxes $trak.Dentro $trak.Ate | Where-Object Tipo -eq 'mdia'
        $hdlr = Find-Boxes $mdia.Dentro $mdia.Ate | Where-Object Tipo -eq 'hdlr'
        $tipo = [Text.Encoding]::ASCII.GetString($b, $hdlr.De + 16, 4)
        if ($tipo -eq 'soun') { [Text.Encoding]::ASCII.GetBytes('free').CopyTo($b, $trak.De + 4) }
        if ($tipo -eq 'vide') {
            $minf = Find-Boxes $mdia.Dentro $mdia.Ate | Where-Object Tipo -eq 'minf'
            $stbl = Find-Boxes $minf.Dentro $minf.Ate | Where-Object Tipo -eq 'stbl'
            $stsd = Find-Boxes $stbl.Dentro $stbl.Ate | Where-Object Tipo -eq 'stsd'
            $codec = [Text.Encoding]::ASCII.GetString($b, $stsd.De + 20, 4)
        }
    }
}
if ($codec -notin 'avc1', 'avc3') { throw "O video precisa ser MP4 H.264 (este e '$codec')." }

Add-Type -AssemblyName System.Drawing, System.Runtime.WindowsRuntime
$null = [Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime]
$null = [Windows.Media.Editing.MediaClip, Windows.Media.Editing, ContentType = WindowsRuntime]
$null = [Windows.Media.Editing.MediaComposition, Windows.Media.Editing, ContentType = WindowsRuntime]
$null = [Windows.Graphics.Imaging.ImageStream, Windows.Graphics.Imaging, ContentType = WindowsRuntime]
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Wait-Op($op, [type]$tipo) { $t = $asTask.MakeGenericMethod($tipo).Invoke($null, @($op)); $t.Wait(); $t.Result }
$arquivo = Wait-Op ([Windows.Storage.StorageFile]::GetFileFromPathAsync($Video)) ([Windows.Storage.StorageFile])
$clipe = Wait-Op ([Windows.Media.Editing.MediaClip]::CreateFromFileAsync($arquivo)) ([Windows.Media.Editing.MediaClip])
$filme = New-Object Windows.Media.Editing.MediaComposition
[System.Collections.Generic.ICollection`1].MakeGenericType([Windows.Media.Editing.MediaClip]).GetMethod('Add').Invoke($filme.Clips, @($clipe))
function Get-Quadro($ms, $w, $h) {
    $s = Wait-Op ($filme.GetThumbnailAsync([TimeSpan]::FromMilliseconds($ms), $w, $h, [Windows.Media.Editing.VideoFramePrecision]::NearestFrame)) ([Windows.Graphics.Imaging.ImageStream])
    $lido = New-Object Drawing.Bitmap ([System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($s))
    $certo = New-Object Drawing.Bitmap $w, $h, ([Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $g = [Drawing.Graphics]::FromImage($certo); $g.InterpolationMode = 'HighQualityBicubic'
    $g.DrawImage($lido, 0, 0, $w, $h); $g.Dispose(); $lido.Dispose(); $s.Dispose()
    $certo
}
$total = [int][Math]::Floor($clipe.OriginalDuration.TotalSeconds * 10)
if ($total -lt 1 -or $total -gt 900) { throw "O video precisa ter de 1 a 90 segundos." }
$saida = New-Object byte[] (4 + $total * 5184)
$saida[2] = $total -shr 8; $saida[3] = $total -band 255
$linhas = New-Object byte[] (288 * 54)
for ($n = 0; $n -lt $total; $n++) {
    $q = Get-Quadro ($n * 100) 96 54
    $d = $q.LockBits((New-Object Drawing.Rectangle 0, 0, 96, 54), 'ReadOnly', 'Format24bppRgb')
    [Runtime.InteropServices.Marshal]::Copy($d.Scan0, $linhas, 0, $linhas.Length)
    $q.UnlockBits($d); $q.Dispose()
    for ($i = 0; $i -lt 5184; $i++) {
        $saida[4 + $n * 5184 + $i] = [byte][Math]::Round(0.114 * $linhas[3 * $i] + 0.587 * $linhas[3 * $i + 1] + 0.299 * $linhas[3 * $i + 2])
    }
}
$capa = Get-Quadro 0 1280 720
$jpeg = [Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object MimeType -eq 'image/jpeg'
$par = New-Object Drawing.Imaging.EncoderParameters 1
$par.Param[0] = New-Object Drawing.Imaging.EncoderParameter ([Drawing.Imaging.Encoder]::Quality), 88L
$capa.Save("$destino\$Nome.jpg", $jpeg, $par); $capa.Dispose()
[IO.File]::WriteAllBytes("$destino\$Nome.bin", $saida)
[IO.File]::WriteAllBytes("$destino\$Nome.mp4", $b)
"Pronto: $Nome, $total miniaturas"
