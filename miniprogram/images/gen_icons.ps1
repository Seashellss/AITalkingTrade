Add-Type -AssemblyName System.Drawing
$size = 81
$icons = @{
    "home" = [System.Drawing.Color]::FromArgb(100,100,100)
    "home-active" = [System.Drawing.Color]::FromArgb(22,119,255)
    "upload" = [System.Drawing.Color]::FromArgb(100,100,100)
    "upload-active" = [System.Drawing.Color]::FromArgb(22,119,255)
    "user" = [System.Drawing.Color]::FromArgb(100,100,100)
    "user-active" = [System.Drawing.Color]::FromArgb(22,119,255)
}

foreach ($entry in $icons.GetEnumerator()) {
    $name = $entry.Key
    $color = $entry.Value
    $bmp = New-Object System.Drawing.Bitmap($size, $size)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $brush = New-Object System.Drawing.SolidBrush($color)

    if ($name -like "home*") {
        $pts = @(
            (New-Object System.Drawing.Point(40,8)),
            (New-Object System.Drawing.Point(8,35)),
            (New-Object System.Drawing.Point(18,35)),
            (New-Object System.Drawing.Point(18,70)),
            (New-Object System.Drawing.Point(62,70)),
            (New-Object System.Drawing.Point(62,35)),
            (New-Object System.Drawing.Point(72,35))
        )
        $g.FillPolygon($brush, $pts)
    }
    elseif ($name -like "upload*") {
        $g.FillRectangle($brush, 20, 48, 40, 22)
        $pts = @(
            (New-Object System.Drawing.Point(40,10)),
            (New-Object System.Drawing.Point(20,38)),
            (New-Object System.Drawing.Point(32,38)),
            (New-Object System.Drawing.Point(32,48)),
            (New-Object System.Drawing.Point(48,48)),
            (New-Object System.Drawing.Point(48,38)),
            (New-Object System.Drawing.Point(60,38))
        )
        $g.FillPolygon($brush, $pts)
    }
    else {
        $g.FillEllipse($brush, 22, 8, 36, 36)
        $g.FillEllipse($brush, 8, 50, 64, 22)
    }

    $outPath = Join-Path $PSScriptRoot "$name.png"
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
    Write-Output "Created $name.png"
}
