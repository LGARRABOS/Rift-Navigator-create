param([string]$Out, [int]$S = 512)
Add-Type -AssemblyName System.Drawing
$bmp = New-Object System.Drawing.Bitmap $S, $S
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = 'AntiAlias'
$g.InterpolationMode = 'HighQualityBicubic'
$k = $S / 512.0
function P([double]$x, [double]$y) { New-Object System.Drawing.PointF ([float]($x * $k)), ([float]($y * $k)) }
function C([int]$a, [int]$r, [int]$gg, [int]$b) { [System.Drawing.Color]::FromArgb($a, $r, $gg, $b) }

# Fond : disque sombre bleu nuit -> violet
$g.Clear((C 0 0 0 0))
$bg = New-Object System.Drawing.Drawing2D.GraphicsPath
$bg.AddEllipse([float](26*$k), [float](26*$k), [float](460*$k), [float](460*$k))
$pgb = New-Object System.Drawing.Drawing2D.PathGradientBrush $bg
$pgb.CenterColor = (C 255 58 24 92)
$pgb.SurroundColors = @((C 255 12 10 28))
$g.FillPath($pgb, $bg)

# Etoiles
$rnd = New-Object System.Random 7
for ($i = 0; $i -lt 70; $i++) {
  $x = 40 + $rnd.NextDouble() * 432; $y = 40 + $rnd.NextDouble() * 432
  if ((($x-256)*($x-256) + ($y-256)*($y-256)) -gt 215*215) { continue }
  $r = 0.8 + $rnd.NextDouble() * 1.8
  $a = 90 + $rnd.Next(150)
  $br = New-Object System.Drawing.SolidBrush (C $a 230 220 255)
  $g.FillEllipse($br, [float](($x-$r)*$k), [float](($y-$r)*$k), [float](2*$r*$k), [float](2*$r*$k))
}

# Faille : dechirure verticale en losange irregulier, halo puis coeur
function Rift([double]$w, [double]$h, $center, $surround) {
  $pts = @()
  $n = 28
  $rr = New-Object System.Random 3
  for ($i = 0; $i -lt $n; $i++) {
    $t = 2 * [Math]::PI * $i / $n
    $sx = [Math]::Sin($t); $cy = [Math]::Cos($t)
    $wob = 0.82 + 0.3 * $rr.NextDouble()
    $x = 256 + $w * [Math]::Sign($sx) * [Math]::Pow([Math]::Abs($sx), 1.6) * $wob
    $y = 250 - $h * $cy * (0.95 + 0.1 * $rr.NextDouble())
    $pts += (P $x $y)
  }
  $path = New-Object System.Drawing.Drawing2D.GraphicsPath
  $path.AddClosedCurve([System.Drawing.PointF[]]$pts, 0.35)
  $b = New-Object System.Drawing.Drawing2D.PathGradientBrush $path
  $b.CenterPoint = (P 256 250)
  $b.CenterColor = $center
  $b.SurroundColors = @($surround)
  $g.FillPath($b, $path)
}
Rift 150 205 (C 150 190 90 255) (C 0 120 40 200)
Rift 95 180 (C 255 210 130 255) (C 60 140 50 230)
Rift 52 160 (C 255 250 235 255) (C 200 170 80 245)
Rift 18 130 (C 255 255 255 255) (C 230 235 200 255)

# Anneau d'engrenage laiton
$gear = New-Object System.Drawing.Drawing2D.GraphicsPath
$teeth = 24
$ptsG = @()
for ($i = 0; $i -lt $teeth * 4; $i++) {
  $t = 2 * [Math]::PI * ($i + 0.5) / ($teeth * 4)
  $r = if (($i % 4) -lt 2) { 236 } else { 220 }
  $ptsG += (P (256 + $r * [Math]::Cos($t)) (256 + $r * [Math]::Sin($t)))
}
$gear.AddPolygon([System.Drawing.PointF[]]$ptsG)
$gear.AddEllipse([float](56*$k), [float](56*$k), [float](400*$k), [float](400*$k))
$gear.FillMode = 'Alternate'
$lg = New-Object System.Drawing.Drawing2D.LinearGradientBrush ((P 60 40), (P 452 472), (C 255 245 205 120), (C 255 150 95 35))
$g.FillPath($lg, $gear)
$pen = New-Object System.Drawing.Pen ((C 255 80 48 20)), ([float](4*$k))
$g.DrawPath($pen, $gear)
# Rivets
for ($i = 0; $i -lt 8; $i++) {
  $t = 2 * [Math]::PI * $i / 8 + [Math]::PI / 8
  $x = 256 + 210 * [Math]::Cos($t); $y = 256 + 210 * [Math]::Sin($t)
  $rb = New-Object System.Drawing.SolidBrush (C 255 255 230 160)
  $g.FillEllipse($rb, [float](($x-5)*$k), [float](($y-5)*$k), [float](10*$k), [float](10*$k))
}

# Dirigeable en silhouette devant la faille
$dark = New-Object System.Drawing.SolidBrush (C 255 22 16 30)
$rim = New-Object System.Drawing.Pen ((C 255 235 190 105)), ([float](3*$k))
$env = New-Object System.Drawing.Drawing2D.GraphicsPath
$env.AddEllipse([float](150*$k), [float](236*$k), [float](212*$k), [float](70*$k))
# Ailerons
$fin = New-Object System.Drawing.Drawing2D.GraphicsPath
$fin.AddPolygon([System.Drawing.PointF[]]@((P 352 262), (P 390 236), (P 384 272), (P 390 306), (P 352 282)))
# Nacelle et suspentes
$hull = New-Object System.Drawing.Drawing2D.GraphicsPath
$hull.AddPolygon([System.Drawing.PointF[]]@((P 200 322), (P 312 322), (P 300 346), (P 214 346)))
$g.FillPath($dark, $fin); $g.DrawPath($rim, $fin)
$lines = New-Object System.Drawing.Pen ((C 255 235 190 105)), ([float](2.5*$k))
$g.DrawLine($lines, (P 214 300), (P 210 324)); $g.DrawLine($lines, (P 256 305), (P 256 324)); $g.DrawLine($lines, (P 298 300), (P 302 324))
$g.FillPath($dark, $hull); $g.DrawPath($rim, $hull)
$g.FillPath($dark, $env); $g.DrawPath($rim, $env)
# Bandes de l'enveloppe
$band = New-Object System.Drawing.Pen ((C 160 235 190 105)), ([float](2*$k))
$g.DrawArc($band, [float](200*$k), [float](236*$k), [float](40*$k), [float](70*$k), 90, 180)
$g.DrawLine($band, (P 256 237), (P 256 305))
$g.DrawArc($band, [float](272*$k), [float](236*$k), [float](40*$k), [float](70*$k), 270, 180)
# Helice
$g.FillEllipse((New-Object System.Drawing.SolidBrush (C 255 235 190 105)), [float](142*$k), [float](262*$k), [float](10*$k), [float](18*$k))
# Hublots violets sur la nacelle
$win = New-Object System.Drawing.SolidBrush (C 255 200 150 255)
foreach ($x in 228, 250, 272) { $g.FillEllipse($win, [float]($x*$k), [float](328*$k), [float](10*$k), [float](10*$k)) }

$g.Dispose()
$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()
