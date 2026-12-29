param(
    [string]$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
)

Add-Type -AssemblyName System.Drawing

$iconsDir = Join-Path $Root "icons"
$androidRes = Join-Path $Root "composeApp\src\androidMain\res"
$iosAssets = Join-Path $Root "iosApp\iosApp\Assets.xcassets"
$desktopResources = Join-Path $Root "composeApp\src\desktopMain\resources"
$webResources = @(
    (Join-Path $Root "composeApp\src\jsMain\resources"),
    (Join-Path $Root "composeApp\src\wasmJsMain\resources")
)

New-Item -ItemType Directory -Force -Path $iconsDir | Out-Null

function New-RoundedRectPath {
    param([single]$X, [single]$Y, [single]$W, [single]$H, [single]$R)
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $R * 2
    $path.AddArc($X, $Y, $d, $d, 180, 90)
    $path.AddArc($X + $W - $d, $Y, $d, $d, 270, 90)
    $path.AddArc($X + $W - $d, $Y + $H - $d, $d, $d, 0, 90)
    $path.AddArc($X, $Y + $H - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    return $path
}

function New-SolidBrush {
    param([string]$Hex)
    $color = [System.Drawing.ColorTranslator]::FromHtml($Hex)
    return [System.Drawing.SolidBrush]::new($color)
}

function Draw-Calculator {
    param(
        [System.Drawing.Graphics]$Graphics,
        [single]$BodyX,
        [single]$BodyY,
        [single]$BodyW,
        [single]$BodyH,
        [bool]$WithShadow = $true
    )

    $scale = $BodyW / 644.0
    $bodyRadius = [single]($BodyW * 0.145)
    $bodyPath = New-RoundedRectPath $BodyX $BodyY $BodyW $BodyH $bodyRadius

    if ($WithShadow) {
        $shadowPath = New-RoundedRectPath ($BodyX + 8 * $scale) ($BodyY + 16 * $scale) $BodyW $BodyH $bodyRadius
        $shadowBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(90, 0, 0, 0))
        $Graphics.FillPath($shadowBrush, $shadowPath)
        $shadowBrush.Dispose()
        $shadowPath.Dispose()
    }

    $bodyBrush = New-SolidBrush "#F6F3EE"
    $Graphics.FillPath($bodyBrush, $bodyPath)
    $bodyBrush.Dispose()

    $borderPen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(255, 226, 220, 210), [single](3 * $scale))
    $Graphics.DrawPath($borderPen, $bodyPath)
    $borderPen.Dispose()
    $bodyPath.Dispose()

    $displayX = [single]($BodyX + $BodyW * 0.09)
    $displayY = [single]($BodyY + $BodyH * 0.08)
    $displayW = [single]($BodyW * 0.82)
    $displayH = [single]($BodyH * 0.25)
    $displayPath = New-RoundedRectPath $displayX $displayY $displayW $displayH ([single]($BodyW * 0.07))
    $displayBrush = New-SolidBrush "#0C1524"
    $Graphics.FillPath($displayBrush, $displayPath)
    $displayBrush.Dispose()
    $displayPath.Dispose()

    $fontSize = [single]($displayH * 0.80)
    $font = [System.Drawing.Font]::new("Segoe UI", $fontSize, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
    $textBrush = New-SolidBrush "#F6F3EE"
    $format = New-Object System.Drawing.StringFormat
    $format.Alignment = [System.Drawing.StringAlignment]::Far
    $format.LineAlignment = [System.Drawing.StringAlignment]::Center
    $textRect = [System.Drawing.RectangleF]::new(
        [single]($displayX),
        [single]($displayY),
        [single]($displayW - $displayW * 0.06),
        [single]($displayH)
    )
    $Graphics.DrawString("0", $font, $textBrush, $textRect, $format)
    $format.Dispose()
    $textBrush.Dispose()
    $font.Dispose()

    $contentLeft = [single]($BodyX + $BodyW * 0.10)
    $contentWidth = [single]($BodyW * 0.80)
    $gap = [single]($contentWidth * 0.055)
    $keyW = [single](($contentWidth - 3 * $gap) / 4.0)
    $keypadTop = [single]($displayY + $displayH + $BodyH * 0.045)
    $keypadBottom = [single]($BodyY + $BodyH * 0.92)
    $keypadHeight = [single]($keypadBottom - $keypadTop)
    $keyH = [single](($keypadHeight - 3 * $gap) / 4.0)
    $keyRadius = [single]([Math]::Min($keyW, $keyH) * 0.20)

    $functionBrush = New-SolidBrush "#F7D390"
    $numberBrush = New-SolidBrush "#2A3A50"
    $operatorBrush = New-SolidBrush "#0C1524"
    $deleteBrush = New-SolidBrush "#C62828"
    $equalsBrush = New-SolidBrush "#E9B44C"

    for ($row = 0; $row -lt 4; $row++) {
        for ($col = 0; $col -lt 4; $col++) {
            $keyX = [single]($contentLeft + $col * ($keyW + $gap))
            $keyY = [single]($keypadTop + $row * ($keyH + $gap))
            $keyPath = New-RoundedRectPath $keyX $keyY $keyW $keyH $keyRadius

            $brush = $numberBrush
            if ($row -eq 0) {
                $brush = $functionBrush
            } elseif ($row -eq 3 -and $col -eq 2) {
                $brush = $deleteBrush
            } elseif ($row -eq 3 -and $col -eq 3) {
                $brush = $equalsBrush
            } elseif ($col -eq 3) {
                $brush = $operatorBrush
            }

            $Graphics.FillPath($brush, $keyPath)
            $keyPath.Dispose()
        }
    }

    $functionBrush.Dispose()
    $numberBrush.Dispose()
    $operatorBrush.Dispose()
    $deleteBrush.Dispose()
    $equalsBrush.Dispose()
}

function New-IconBitmap {
    param(
        [int]$Size,
        [bool]$Foreground = $false,
        [bool]$Round = $false
    )

    $bitmap = [System.Drawing.Bitmap]::new($Size, $Size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
    $graphics.Clear([System.Drawing.Color]::Transparent)

    if ($Round) {
        $clipPath = New-Object System.Drawing.Drawing2D.GraphicsPath
        $clipPath.AddEllipse(0, 0, $Size, $Size)
        $graphics.SetClip($clipPath)
        $clipPath.Dispose()
    }

    if (-not $Foreground) {
        $backgroundBrush = [System.Drawing.Drawing2D.LinearGradientBrush]::new(
            [System.Drawing.Point]::new(0, 0),
            [System.Drawing.Point]::new(0, $Size),
            [System.Drawing.ColorTranslator]::FromHtml("#0C1524"),
            [System.Drawing.ColorTranslator]::FromHtml("#080E18")
        )
        $graphics.FillRectangle($backgroundBrush, 0, 0, $Size, $Size)
        $backgroundBrush.Dispose()
    }

    $scale = $Size / 1024.0
    if ($Foreground) {
        $bodyW = [single](518 * $scale)
        $bodyH = [single](596 * $scale)
        $bodyX = [single]((1024 * $scale - $bodyW) / 2)
        $bodyY = [single]((1024 * $scale - $bodyH) / 2)
    } else {
        $bodyW = [single](644 * $scale)
        $bodyH = [single](764 * $scale)
        $bodyX = [single](190 * $scale)
        $bodyY = [single](130 * $scale)
    }

    Draw-Calculator -Graphics $graphics -BodyX $bodyX -BodyY $bodyY -BodyW $bodyW -BodyH $bodyH -WithShadow (-not $Foreground)

    $graphics.Dispose()
    return $bitmap
}

function Save-Png {
    param([System.Drawing.Bitmap]$Bitmap, [string]$Path, [bool]$Opaque = $false)
    $directory = Split-Path -Parent $Path
    if ($directory) {
        New-Item -ItemType Directory -Force -Path $directory | Out-Null
    }

    if ($Opaque) {
        $opaqueBitmap = [System.Drawing.Bitmap]::new($Bitmap.Width, $Bitmap.Height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
        $graphics = [System.Drawing.Graphics]::FromImage($opaqueBitmap)
        $graphics.DrawImage($Bitmap, 0, 0, $Bitmap.Width, $Bitmap.Height)
        $graphics.Dispose()
        $opaqueBitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
        $opaqueBitmap.Dispose()
    } else {
        $Bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    }
}

function Resize-Png {
    param([string]$SourcePath, [int]$Size, [string]$DestinationPath, [bool]$Opaque = $false)
    $source = [System.Drawing.Image]::FromFile($SourcePath)
    $bitmap = [System.Drawing.Bitmap]::new($Size, $Size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
    $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $graphics.DrawImage($source, [System.Drawing.Rectangle]::new(0, 0, $Size, $Size))
    $graphics.Dispose()
    $source.Dispose()
    Save-Png -Bitmap $bitmap -Path $DestinationPath -Opaque $Opaque
    $bitmap.Dispose()
}

function New-MaskablePng {
    param([string]$SourcePath, [string]$DestinationPath, [int]$Size = 512)
    $bitmap = [System.Drawing.Bitmap]::new($Size, $Size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceOver
    $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $graphics.Clear([System.Drawing.ColorTranslator]::FromHtml("#0C1524"))
    $source = [System.Drawing.Image]::FromFile($SourcePath)
    $innerSize = [int]($Size * 0.9)
    $offset = [int](($Size - $innerSize) / 2)
    $graphics.DrawImage($source, [System.Drawing.Rectangle]::new($offset, $offset, $innerSize, $innerSize))
    $graphics.Dispose()
    $source.Dispose()
    Save-Png -Bitmap $bitmap -Path $DestinationPath -Opaque $true
    $bitmap.Dispose()
}

function Write-LittleEndianUInt32 {
    param([System.IO.BinaryWriter]$Writer, [uint32]$Value)
    $Writer.Write([byte]($Value -band 0xFF))
    $Writer.Write([byte](($Value -shr 8) -band 0xFF))
    $Writer.Write([byte](($Value -shr 16) -band 0xFF))
    $Writer.Write([byte](($Value -shr 24) -band 0xFF))
}

function Write-BigEndianUInt32 {
    param([System.IO.BinaryWriter]$Writer, [uint32]$Value)
    $Writer.Write([byte](($Value -shr 24) -band 0xFF))
    $Writer.Write([byte](($Value -shr 16) -band 0xFF))
    $Writer.Write([byte](($Value -shr 8) -band 0xFF))
    $Writer.Write([byte]($Value -band 0xFF))
}

function New-Ico {
    param([string]$SourcePath, [string]$DestinationPath, [int[]]$Sizes)
    $entries = @()
    foreach ($size in $Sizes) {
        $temp = Join-Path $env:TEMP ("sojo-ico-" + $size + "-" + [Guid]::NewGuid().ToString("N") + ".png")
        Resize-Png -SourcePath $SourcePath -Size $size -DestinationPath $temp
        $entries += [pscustomobject]@{
            Size = $size
            Bytes = [System.IO.File]::ReadAllBytes($temp)
        }
        Remove-Item $temp -ErrorAction SilentlyContinue
    }

    $stream = New-Object System.IO.MemoryStream
    $writer = [System.IO.BinaryWriter]::new($stream)
    $writer.Write([uint16]0)
    $writer.Write([uint16]1)
    $writer.Write([uint16]$entries.Count)
    $offset = 6 + 16 * $entries.Count

    foreach ($entry in $entries) {
        $dimension = if ($entry.Size -ge 256) { 0 } else { $entry.Size }
        $writer.Write([byte]$dimension)
        $writer.Write([byte]$dimension)
        $writer.Write([byte]0)
        $writer.Write([byte]0)
        $writer.Write([uint16]1)
        $writer.Write([uint16]32)
        Write-LittleEndianUInt32 -Writer $writer -Value ([uint32]$entry.Bytes.Length)
        Write-LittleEndianUInt32 -Writer $writer -Value ([uint32]$offset)
        $offset += $entry.Bytes.Length
    }

    foreach ($entry in $entries) {
        $writer.Write($entry.Bytes)
    }

    $writer.Flush()
    [System.IO.File]::WriteAllBytes($DestinationPath, $stream.ToArray())
    $writer.Dispose()
    $stream.Dispose()
}

function New-Icns {
    param([string]$SourcePath, [string]$DestinationPath)
    $entries = @(
        [pscustomobject]@{ Type = "icp4"; Size = 16 },
        [pscustomobject]@{ Type = "icp5"; Size = 32 },
        [pscustomobject]@{ Type = "icp6"; Size = 64 },
        [pscustomobject]@{ Type = "ic07"; Size = 128 },
        [pscustomobject]@{ Type = "ic08"; Size = 256 },
        [pscustomobject]@{ Type = "ic09"; Size = 512 },
        [pscustomobject]@{ Type = "ic10"; Size = 1024 }
    )

    foreach ($entry in $entries) {
        $temp = Join-Path $env:TEMP ("sojo-icns-" + $entry.Size + "-" + [Guid]::NewGuid().ToString("N") + ".png")
        Resize-Png -SourcePath $SourcePath -Size $entry.Size -DestinationPath $temp -Opaque $true
        $entry | Add-Member -NotePropertyName Bytes -NotePropertyValue ([System.IO.File]::ReadAllBytes($temp))
        Remove-Item $temp -ErrorAction SilentlyContinue
    }

    $totalSize = 8 + ($entries | ForEach-Object { 8 + $_.Bytes.Length } | Measure-Object -Sum).Sum
    $stream = New-Object System.IO.MemoryStream
    $writer = [System.IO.BinaryWriter]::new($stream)
    $writer.Write([System.Text.Encoding]::ASCII.GetBytes("icns"))
    Write-BigEndianUInt32 -Writer $writer -Value ([uint32]$totalSize)

    foreach ($entry in $entries) {
        $writer.Write([System.Text.Encoding]::ASCII.GetBytes($entry.Type))
        Write-BigEndianUInt32 -Writer $writer -Value ([uint32](8 + $entry.Bytes.Length))
        $writer.Write($entry.Bytes)
    }

    $writer.Flush()
    [System.IO.File]::WriteAllBytes($DestinationPath, $stream.ToArray())
    $writer.Dispose()
    $stream.Dispose()
}

# Master artwork
$fullBitmap = New-IconBitmap -Size 1024
$fullPath = Join-Path $iconsDir "app.png"
Save-Png -Bitmap $fullBitmap -Path $fullPath -Opaque $true
$fullBitmap.Dispose()

$roundBitmap = New-IconBitmap -Size 1024 -Round $true
$roundPath = Join-Path $iconsDir "app-round.png"
Save-Png -Bitmap $roundBitmap -Path $roundPath
$roundBitmap.Dispose()

$foregroundBitmap = New-IconBitmap -Size 1024 -Foreground $true
$foregroundPath = Join-Path $iconsDir "app-foreground.png"
Save-Png -Bitmap $foregroundBitmap -Path $foregroundPath
$foregroundBitmap.Dispose()

# Desktop packaging and runtime icons
New-Ico -SourcePath $fullPath -DestinationPath (Join-Path $iconsDir "app.ico") -Sizes @(16, 24, 32, 48, 64, 128, 256)
New-Icns -SourcePath $fullPath -DestinationPath (Join-Path $iconsDir "app.icns")
Resize-Png -SourcePath $fullPath -Size 512 -DestinationPath (Join-Path $iconsDir "app-512.png") -Opaque $true
Resize-Png -SourcePath $fullPath -Size 256 -DestinationPath (Join-Path $desktopResources "sojo-icon.png") -Opaque $true

# Android legacy and adaptive icons
$androidDensities = @(
    [pscustomobject]@{ Folder = "mipmap-mdpi"; Size = 48 },
    [pscustomobject]@{ Folder = "mipmap-hdpi"; Size = 72 },
    [pscustomobject]@{ Folder = "mipmap-xhdpi"; Size = 96 },
    [pscustomobject]@{ Folder = "mipmap-xxhdpi"; Size = 144 },
    [pscustomobject]@{ Folder = "mipmap-xxxhdpi"; Size = 192 }
)

foreach ($density in $androidDensities) {
    $folder = Join-Path $androidRes $density.Folder
    Resize-Png -SourcePath $fullPath -Size $density.Size -DestinationPath (Join-Path $folder "ic_launcher.png")
    Resize-Png -SourcePath $roundPath -Size $density.Size -DestinationPath (Join-Path $folder "ic_launcher_round.png")
}

Resize-Png -SourcePath $foregroundPath -Size 432 -DestinationPath (Join-Path $androidRes "drawable-xxxhdpi\ic_launcher_foreground.png")

# iOS asset catalog
$appIconSet = Join-Path $iosAssets "AppIcon.appiconset"
New-Item -ItemType Directory -Force -Path $appIconSet | Out-Null
$iosIcons = @(
    [pscustomobject]@{ File = "Icon-App-20x20@1x.png"; Size = 20; Idiom = "ipad"; Scale = "1x"; Base = "20x20" },
    [pscustomobject]@{ File = "Icon-App-20x20@2x.png"; Size = 40; Idiom = "iphone"; Scale = "2x"; Base = "20x20" },
    [pscustomobject]@{ File = "Icon-App-20x20@2x~ipad.png"; Size = 40; Idiom = "ipad"; Scale = "2x"; Base = "20x20" },
    [pscustomobject]@{ File = "Icon-App-20x20@3x.png"; Size = 60; Idiom = "iphone"; Scale = "3x"; Base = "20x20" },
    [pscustomobject]@{ File = "Icon-App-29x29@1x.png"; Size = 29; Idiom = "ipad"; Scale = "1x"; Base = "29x29" },
    [pscustomobject]@{ File = "Icon-App-29x29@2x.png"; Size = 58; Idiom = "iphone"; Scale = "2x"; Base = "29x29" },
    [pscustomobject]@{ File = "Icon-App-29x29@2x~ipad.png"; Size = 58; Idiom = "ipad"; Scale = "2x"; Base = "29x29" },
    [pscustomobject]@{ File = "Icon-App-29x29@3x.png"; Size = 87; Idiom = "iphone"; Scale = "3x"; Base = "29x29" },
    [pscustomobject]@{ File = "Icon-App-40x40@1x.png"; Size = 40; Idiom = "ipad"; Scale = "1x"; Base = "40x40" },
    [pscustomobject]@{ File = "Icon-App-40x40@2x.png"; Size = 80; Idiom = "iphone"; Scale = "2x"; Base = "40x40" },
    [pscustomobject]@{ File = "Icon-App-40x40@2x~ipad.png"; Size = 80; Idiom = "ipad"; Scale = "2x"; Base = "40x40" },
    [pscustomobject]@{ File = "Icon-App-40x40@3x.png"; Size = 120; Idiom = "iphone"; Scale = "3x"; Base = "40x40" },
    [pscustomobject]@{ File = "Icon-App-60x60@2x.png"; Size = 120; Idiom = "iphone"; Scale = "2x"; Base = "60x60" },
    [pscustomobject]@{ File = "Icon-App-60x60@3x.png"; Size = 180; Idiom = "iphone"; Scale = "3x"; Base = "60x60" },
    [pscustomobject]@{ File = "Icon-App-76x76@1x.png"; Size = 76; Idiom = "ipad"; Scale = "1x"; Base = "76x76" },
    [pscustomobject]@{ File = "Icon-App-76x76@2x.png"; Size = 152; Idiom = "ipad"; Scale = "2x"; Base = "76x76" },
    [pscustomobject]@{ File = "Icon-App-83.5x83.5@2x.png"; Size = 167; Idiom = "ipad"; Scale = "2x"; Base = "83.5x83.5" },
    [pscustomobject]@{ File = "Icon-App-1024x1024@1x.png"; Size = 1024; Idiom = "ios-marketing"; Scale = "1x"; Base = "1024x1024" }
)

foreach ($icon in $iosIcons) {
    Resize-Png -SourcePath $fullPath -Size $icon.Size -DestinationPath (Join-Path $appIconSet $icon.File) -Opaque $true
}

$imagesJson = ($iosIcons | ForEach-Object {
    '    { "filename" : "' + $_.File + '", "idiom" : "' + $_.Idiom + '", "scale" : "' + $_.Scale + '", "size" : "' + $_.Base + '" }'
}) -join ",`n"

$contents = @"
{
  "images" : [
$imagesJson
  ],
  "info" : {
    "author" : "xcode",
    "version" : 1
  }
}
"@
[System.IO.File]::WriteAllText((Join-Path $appIconSet "Contents.json"), $contents)
[System.IO.File]::WriteAllText(
    (Join-Path $iosAssets "Contents.json"),
    "{`n  `"info`" : {`n    `"author`" : `"xcode`",`n    `"version`" : 1`n  }`n}`n"
)

# Browser icons
foreach ($web in $webResources) {
    Copy-Item (Join-Path $iconsDir "app.ico") (Join-Path $web "favicon.ico") -Force
    Resize-Png -SourcePath $fullPath -Size 32 -DestinationPath (Join-Path $web "favicon-32.png")
    Resize-Png -SourcePath $fullPath -Size 180 -DestinationPath (Join-Path $web "apple-touch-icon.png")
    Resize-Png -SourcePath $fullPath -Size 192 -DestinationPath (Join-Path $web "icon-192.png")
    Resize-Png -SourcePath $fullPath -Size 512 -DestinationPath (Join-Path $web "icon-512.png")
    New-MaskablePng -SourcePath $foregroundPath -DestinationPath (Join-Path $web "icon-maskable-512.png")
}

Write-Output "Icons generated in $iconsDir"
