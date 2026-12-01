$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$out = Join-Path ([System.IO.Path]::GetTempPath()) ('enlace-test-' + [guid]::NewGuid())
New-Item -ItemType Directory $out | Out-Null
try {
    javac -encoding UTF-8 -d $out app/src/main/java/com/zg/enlacemesh/Wire.java app/src/main/java/com/zg/enlacemesh/Mesh.java app/src/main/java/com/zg/enlacemesh/PeerSchedule.java tests/WireTest.java tests/MeshTest.java tests/PeerScheduleTest.java app/src/main/java/com/zg/enlacemesh/RadioPolicy.java tests/RadioPolicyTest.java app/src/main/java/com/zg/enlacemesh/PullStream.java tests/PullStreamTest.java app/src/main/java/com/zg/enlacemesh/PingBook.java tests/PingBookTest.java app/src/main/java/com/zg/enlacemesh/AuditBook.java tests/AuditBookTest.java app/src/main/java/com/zg/enlacemesh/BatchPolicy.java tests/BatchPolicyTest.java app/src/main/java/com/zg/enlacemesh/ProfileCard.java tests/ProfileCardTest.java app/src/main/java/com/zg/enlacemesh/ChatViewport.java tests/ChatViewportTest.java app/src/main/java/com/zg/enlacemesh/DiscoveryRecovery.java tests/DiscoveryRecoveryTest.java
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
    java -cp $out com.zg.enlacemesh.AuditBookTest
    if ($LASTEXITCODE -ne 0) { throw 'Audit tests failed' }
    java -cp $out com.zg.enlacemesh.BatchPolicyTest
    if ($LASTEXITCODE -ne 0) { throw 'Batch policy tests failed' }
    java -cp $out com.zg.enlacemesh.ProfileCardTest
    if ($LASTEXITCODE -ne 0) { throw 'Profile tests failed' }
    java -cp $out com.zg.enlacemesh.ChatViewportTest
    if ($LASTEXITCODE -ne 0) { throw 'Chat viewport tests failed' }
    java -cp $out com.zg.enlacemesh.DiscoveryRecoveryTest
    if ($LASTEXITCODE -ne 0) { throw 'Discovery recovery tests failed' }
} finally { Remove-Item -Recurse -Force $out }
