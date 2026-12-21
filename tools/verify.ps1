# PowerShell 7, after gradle clean build.
param([string]$Jar='build/libs/RIM162D-2.2.0.jar')
$ErrorActionPreference='Stop'
$zip=[IO.Compression.ZipFile]::OpenRead((Resolve-Path $Jar).Path)
try {
    $map=@{}
    foreach($entry in $zip.Entries){
        if($entry.FullName -match '(^dev/rim162d/(Tour|Mirror|Regression|Fixture)|/structures/deck.nbt)'){throw 'Unexpected entry in release'}
        if($entry.FullName.EndsWith('.json')){
            $reader=[IO.StreamReader]::new($entry.Open())
            $map[$entry.FullName]=ConvertFrom-Json -AsHashtable -InputObject $reader.ReadToEnd()
            $reader.Dispose()
        }
    }
    $en=$map['assets/rim162d/lang/en_us.json']
    $cn=$map['assets/rim162d/lang/zh_cn.json']
    if($en.Count -ne 20 -or (Compare-Object ($en.Keys|Sort-Object) ($cn.Keys|Sort-Object))){throw 'language mismatch'}
    if($cn['subtitles.rim162d.launch'] -cne 'RIM162发射'){throw 'subtitle'}
    $sounds=$map['assets/rim162d/sounds.json']
    if(@($sounds.Values|Where-Object { $_.subtitle }).Count -ne 1){throw 'subtitle count'}
    foreach($key in $sounds.Keys){
        if(!$zip.GetEntry("assets/rim162d/sounds/$key.ogg")){throw $key}
    }
    foreach($file in Get-ChildItem src/main/resources -File -Recurse){
        $relative=[IO.Path]::GetRelativePath((Resolve-Path 'src/main/resources').Path,$file.FullName).Replace('\','/')
        $stream=$zip.GetEntry($relative).Open()
        if((Get-FileHash -InputStream $stream).Hash -ne (Get-FileHash $file.FullName).Hash){throw $relative}
        $stream.Dispose()
    }
    Write-Output "OK $($map.Count) JSON, 20 keys per language, 1 subtitle. All resources identical."
} finally {$zip.Dispose()}
Get-FileHash $Jar | Select-Object -ExpandProperty Hash
