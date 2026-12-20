param([Parameter(Mandatory)][string]$PaperLibraries)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$out = Join-Path $root 'target/qa'
$classes = Join-Path $out 'classes'
$jdk = Join-Path $env:JAVA_HOME 'bin'
$classpath = @(
    (Resolve-Path "$root/target/MMOItems-6.10.1-paper26.3-r1.jar").Path
    (Resolve-Path "$root/target/paper-26.3/MythicLib-1.7.1-paper26.3-r1.jar").Path
    Get-ChildItem -LiteralPath $PaperLibraries -Recurse -File -Filter '*.jar' | ForEach-Object FullName
)
New-Item -ItemType Directory -Path $classes -Force | Out-Null
& "$jdk/javac.exe" -encoding UTF-8 -proc:none --release 25 -classpath ($classpath -join ';') -d $classes "$PSScriptRoot/MMOItemsQA.java"
if ($LASTEXITCODE -ne 0) { throw 'Probe compilation failed' }
& "$jdk/jar.exe" --create --file "$out/MMOItemsQA.jar" -C $classes local/qa/MMOItemsQA.class -C $PSScriptRoot plugin.yml
if ($LASTEXITCODE -ne 0) { throw 'Probe packaging failed' }
Get-FileHash -LiteralPath "$out/MMOItemsQA.jar"
