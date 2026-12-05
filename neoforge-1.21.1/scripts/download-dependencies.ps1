param(
    [string]$Destination = (Join-Path $PSScriptRoot '../../build/validation175-neoforge/dependencies')
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$Destination = [IO.Path]::GetFullPath($Destination)
New-Item -ItemType Directory -Path $Destination -Force | Out-Null
$manifest = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'dependency-manifest.json') -Raw | ConvertFrom-Json
foreach ($file in $manifest) {
    $target = Join-Path $Destination $file.filename
    if (!(Test-Path -LiteralPath $target)) {
        Invoke-WebRequest -Uri $file.url -OutFile $target
    }
    $hash = (Get-FileHash -LiteralPath $target -Algorithm SHA512).Hash.ToLowerInvariant()
    if ($hash -ne $file.hashes.sha512) { throw "Dependency checksum mismatch: $($file.filename)" }
    Write-Output "Verified $($file.filename)"
    if ($file.filename -match '-(sources|api)\.jar$') { continue }
    $archive = [IO.Compression.ZipFile]::OpenRead($target)
    try {
        foreach ($entry in $archive.Entries) {
            if ($entry.FullName.StartsWith('META-INF/jarjar/') -and $entry.Name.EndsWith('.jar')) {
                # Extract only the entry's base name from a verified distribution, never arbitrary paths.
                $embedded = Join-Path $Destination $entry.Name
                [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $embedded, $true)
            }
        }
    } finally { $archive.Dispose() }
}
