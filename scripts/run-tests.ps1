$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
foreach ($project in 'backend','mutation-engine') {
    & .\mvnw.cmd -B -ntp -f $project verify
    if ($LASTEXITCODE) { throw "Verification failed in $project" }
}
foreach ($sample in Get-ChildItem sample-projects -Directory) {
    & .\mvnw.cmd -B -ntp -f $sample.FullName test org.pitest:pitest-maven:mutationCoverage
    if ($LASTEXITCODE) { throw "PIT failed in $sample" }
}
py -3 tests/fixtures.py
if ($LASTEXITCODE) { throw "Replay fixture checks failed" }
py -3 -m pytest -q analysis-service mutation-engine
if ($LASTEXITCODE) { throw 'Python tests failed' }
Push-Location frontend
try {
    foreach ($task in 'ci','run lint','test','run build') {
        $arguments = $task.Split(' ')
        & npm.cmd @arguments
        if ($LASTEXITCODE) { throw "npm $task failed" }
    }
} finally { Pop-Location }
