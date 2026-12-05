# Builds the store artwork that is derived from the app's own adaptive icon.
# The foreground vector is the single source of truth: this script turns its pathData into an
# SVG so a browser can rasterise it at the exact sizes Google Play asks for.
#   play/icon.svg           512x512 icon, cropped to the adaptive icon's 72dp safe zone
#   play/icon-full.svg      same art with the full 108dp bleed, for reference
# Rasterising is a separate step (Playwright screenshots the SVG) so this script stays
# dependency-free.

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$vector = Join-Path $root "app\src\main\res\drawable\ic_launcher_foreground.xml"
$outDir = Join-Path $root "play"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$xml = Get-Content $vector -Raw
$lime = "#D1FE17"

# Each <path> block carries fillColor and an optional fillType; both matter, because the
# TV frame and the hand are drawn with even-odd holes.
$paths = [regex]::Matches($xml, '(?s)<path\s+(.*?)/>') | ForEach-Object {
    $body = $_.Groups[1].Value
    $d = [regex]::Match($body, 'android:pathData="([^"]+)"').Groups[1].Value
    $fillType = [regex]::Match($body, 'android:fillType="([^"]+)"').Groups[1].Value
    $rule = if ($fillType -eq "evenOdd") { ' fill-rule="evenodd"' } else { "" }
    "  <path$rule d=""$d""/>"
}

function New-Svg([string]$viewBox, [string]$file) {
    $svg = @"
<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="$viewBox">
  <rect x="0" y="0" width="108" height="108" fill="$lime"/>
  <g fill="#000000">
$($paths -join "`n")
  </g>
</svg>
"@
    Set-Content -Path (Join-Path $outDir $file) -Value $svg -Encoding UTF8
    Write-Host "wrote play/$file ($viewBox)"
}

# 72dp safe zone: what the launcher mask actually shows, so the store icon looks like the
# icon on a home screen instead of a shrunken sticker on a lime field.
New-Svg "18 18 72 72" "icon.svg"
New-Svg "0 0 108 108" "icon-full.svg"
