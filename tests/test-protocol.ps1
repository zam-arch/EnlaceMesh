$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$out = Join-Path ([System.IO.Path]::GetTempPath()) ('enlace-test-' + [guid]::NewGuid())
New-Item -ItemType Directory $out | Out-Null
try {
    javac -d $out app/src/main/java/com/zg/enlacemesh/Wire.java app/src/main/java/com/zg/enlacemesh/Mesh.java app/src/main/java/com/zg/enlacemesh/PeerSchedule.java tests/WireTest.java tests/MeshTest.java tests/PeerScheduleTest.java app/src/main/java/com/zg/enlacemesh/RadioPolicy.java tests/RadioPolicyTest.java app/src/main/java/com/zg/enlacemesh/PullStream.java tests/PullStreamTest.java app/src/main/java/com/zg/enlacemesh/PingBook.java tests/PingBookTest.java
    if ($LASTEXITCODE -ne 0) { throw 'javac failed' }
    java -cp $out com.zg.enlacemesh.WireTest
    if ($LASTEXITCODE -ne 0) { throw 'Protocol tests failed' }
    java -cp $out com.zg.enlacemesh.MeshTest
    if ($LASTEXITCODE -ne 0) { throw 'Mesh tests failed' }
    java -cp $out com.zg.enlacemesh.PeerScheduleTest
    if ($LASTEXITCODE -ne 0) { throw 'Scheduler tests failed' }
    java -cp $out com.zg.enlacemesh.RadioPolicyTest
    if ($LASTEXITCODE -ne 0) { throw 'Radio tests failed' }
    java -cp $out com.zg.enlacemesh.PullStreamTest
    if ($LASTEXITCODE -ne 0) { throw 'Bidirectional stream tests failed' }
    java -cp $out com.zg.enlacemesh.PingBookTest
    if ($LASTEXITCODE -ne 0) { throw 'Ping tests failed' }
} finally { Remove-Item -Recurse -Force $out }
