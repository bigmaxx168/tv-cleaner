# Draws the wallpaper for each built-in launcher theme into app/src/main/assets/themes/<id>/.
# Run from the repo root:  powershell -ExecutionPolicy Bypass -File tools\make-themes.ps1
# The images are 1920x1080 JPEGs, quiet gradients with one soft glow, so the launcher's tiles stay readable.

Add-Type -AssemblyName System.Drawing

$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root "app\src\main\assets\themes"

function New-Gradient([string]$top, [string]$bottom) {
    $bmp = New-Object System.Drawing.Bitmap 1920, 1080
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        $rect,
        [System.Drawing.ColorTranslator]::FromHtml($top),
        [System.Drawing.ColorTranslator]::FromHtml($bottom),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($brush, $rect)
    $brush.Dispose()
    return @($bmp, $g)
}

# A soft radial glow: a bell-shaped falloff from the centre colour out to nothing.
function Add-Glow($g, [int]$cx, [int]$cy, [int]$rx, [int]$ry, [string]$colour, [int]$alpha) {
    $base = [System.Drawing.ColorTranslator]::FromHtml($colour)
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddEllipse($cx - $rx, $cy - $ry, $rx * 2, $ry * 2)
    $brush = New-Object System.Drawing.Drawing2D.PathGradientBrush $path
    $brush.CenterColor = [System.Drawing.Color]::FromArgb($alpha, $base.R, $base.G, $base.B)
    $brush.SurroundColors = @([System.Drawing.Color]::FromArgb(0, $base.R, $base.G, $base.B))
    $brush.SetSigmaBellShape(0.42)
    $g.FillEllipse($brush, $cx - $rx, $cy - $ry, $rx * 2, $ry * 2)
    $brush.Dispose()
    $path.Dispose()
}

# Vignette: darken the corners so the middle of the screen carries the light.
function Add-Vignette($g) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddEllipse(-420, -260, 2760, 1600)
    $brush = New-Object System.Drawing.Drawing2D.PathGradientBrush $path
    $brush.CenterColor = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
    $brush.SurroundColors = @([System.Drawing.Color]::FromArgb(150, 0, 0, 0))
    $brush.SetSigmaBellShape(0.55)
    $g.FillRectangle($brush, 0, 0, 1920, 1080)
    $brush.Dispose()
    $path.Dispose()
}

# A diagonal ribbon of light, for the aurora theme.
function Add-Ribbon($g, [int]$x0, [int]$y0, [int]$x1, [int]$y1, [int]$width, [string]$colour, [int]$alpha) {
    $base = [System.Drawing.ColorTranslator]::FromHtml($colour)
    $steps = 18
    for ($i = $steps; $i -ge 1; $i--) {
        $t = $i / $steps
        $a = [int]($alpha * (1.0 - $t))
        if ($a -le 0) { continue }
        $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb($a, $base.R, $base.G, $base.B)), ($width * $t)
        $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
        $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
        $g.DrawBezier($pen, $x0, $y0, ($x0 + 420), ($y0 - 260), ($x1 - 420), ($y1 + 200), $x1, $y1)
        $pen.Dispose()
    }
}

function Save-Theme([string]$id, [scriptblock]$draw) {
    $dir = Join-Path $out $id
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $pair = New-Gradient "#000000" "#000000"
    $bmp = $pair[0]
    $g = $pair[1]
    & $draw $g
    Add-Vignette $g
    $g.Dispose()
    $codec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq "image/jpeg" }
    $params = New-Object System.Drawing.Imaging.EncoderParameters 1
    $params.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), 84
    $file = Join-Path $dir "wallpaper.jpg"
    $bmp.Save($file, $codec, $params)
    $bmp.Dispose()
    $size = [math]::Round((Get-Item $file).Length / 1KB, 1)
    Write-Output "$id  ${size}KB"
}

Save-Theme "midnight" {
    param($g)
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $b = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect,
        [System.Drawing.ColorTranslator]::FromHtml("#0C1526"),
        [System.Drawing.ColorTranslator]::FromHtml("#05070C"),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($b, $rect); $b.Dispose()
    Add-Glow $g 520 260 900 700 "#2A4E8C" 110
    Add-Glow $g 1500 980 700 520 "#0F2A44" 90
}

Save-Theme "aurora" {
    param($g)
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $b = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect,
        [System.Drawing.ColorTranslator]::FromHtml("#050B0D"),
        [System.Drawing.ColorTranslator]::FromHtml("#030506"),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($b, $rect); $b.Dispose()
    Add-Ribbon $g -160 240 1000 60 210 "#1E8F7A" 70
    Add-Ribbon $g 60 520 1500 180 170 "#3D7BFF" 55
    Add-Ribbon $g 420 900 1900 520 150 "#6BE0B0" 40
    Add-Glow $g 960 120 1100 420 "#123C33" 60
}

Save-Theme "ember" {
    param($g)
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $b = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect,
        [System.Drawing.ColorTranslator]::FromHtml("#150A07"),
        [System.Drawing.ColorTranslator]::FromHtml("#070404"),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($b, $rect); $b.Dispose()
    Add-Glow $g 980 1040 1200 620 "#8A3A14" 120
    Add-Glow $g 300 200 620 420 "#40200F" 70
    $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(26, 255, 190, 140)), 2
    $g.DrawLine($pen, 0, 812, 1920, 786); $pen.Dispose()
}

Save-Theme "slate" {
    param($g)
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $b = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect,
        [System.Drawing.ColorTranslator]::FromHtml("#121721"),
        [System.Drawing.ColorTranslator]::FromHtml("#0A0D13"),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($b, $rect); $b.Dispose()
    Add-Glow $g 960 420 1300 560 "#1B2230" 70
}

Save-Theme "moss" {
    param($g)
    $rect = New-Object System.Drawing.Rectangle 0, 0, 1920, 1080
    $b = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect,
        [System.Drawing.ColorTranslator]::FromHtml("#0A1410"),
        [System.Drawing.ColorTranslator]::FromHtml("#040806"),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical)
    $g.FillRectangle($b, $rect); $b.Dispose()
    Add-Glow $g 380 900 900 620 "#1E5A3A" 110
    Add-Glow $g 1400 220 760 480 "#143C2A" 80
}
