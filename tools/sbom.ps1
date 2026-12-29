$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$env:DOTNET_SYSTEM_GLOBALIZATION_INVARIANT = '1'
$dir = "$PSScriptRoot/../android/app/build/reports"
$null = New-Item -ItemType Directory -Force -Path $dir
$version = (Get-Content "$PSScriptRoot/../version.txt" -Raw).Trim()
$gradle = './android/gradlew'
if ($IsWindows) { $gradle += '.bat' }

$js = "$dir/host.cdx.json"
cdxgen -t bun --no-recurse --no-babel --no-install-deps --no-include-formulation `
    --required-only --fail-on-error --spec-version 1.6 --project-name momiji-host `
    --project-version $version -o $js .

foreach ($edition in 'release', 'offline') {
    $name = "momiji-$version"
    if ($edition -eq 'offline') { $name += '-offline' }
    & $gradle -p android --quiet --no-configuration-cache -I "$PSScriptRoot/sbom.gradle" `
        "-Pedition=$edition" :app:cyclonedxDirectBom
    $bom = "$dir/$name.cdx.json"
    cyclonedx merge --input-files "$dir/cyclonedx-direct/bom.json" $js `
        --hierarchical --name $name --version $version --output-version v1_6 --output-file $bom
    cyclonedx validate --input-file $bom --input-version v1_6 --fail-on-errors
    $doc = Get-Content $bom -Raw | ConvertFrom-Json -AsHashtable
    $deps = $doc.components.components
    if (!$doc.serialNumber -or 'zod' -notin $deps.name -or 'activity-compose' -notin $deps.name) {
        throw "Incomplete inventory for $name."
    }
    $translation = $deps.Where({ $_.group -eq 'com.google.mlkit' -and $_.name -eq 'translate' })
    if (($translation.Count -gt 0) -ne ($edition -eq 'offline')) {
        throw "Wrong translation dependencies for $name."
    }
    Write-Output "$name has $($deps.Count) components."
}
