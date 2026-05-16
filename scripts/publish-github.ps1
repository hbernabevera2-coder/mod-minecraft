# 1) gh auth login   (solo la primera vez)
# 2) .\scripts\publish-github.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root

function Get-Gh {
    $cmd = Get-Command gh -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $exe = Get-ChildItem "$env:TEMP\gh-cli" -Recurse -Filter "gh.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($exe) { return $exe.FullName }
    throw "Install GitHub CLI from https://cli.github.com/"
}

$gh = Get-Gh
& $gh auth status 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Abre el navegador y autoriza GitHub..." -ForegroundColor Yellow
    & $gh auth login -h github.com -p https -w
}

if (-not (Test-Path ".git")) {
    git init
    git branch -M main
}

git add -A
if (git diff --cached --quiet) {
    Write-Host "No hay cambios nuevos para commit."
} else {
    git -c user.name="berna" -c user.email="berna@users.noreply.github.com" commit -m "SlayFrame v1.3.0 - Fabric kill overlay mod"
}

$user = (& $gh api user -q .login).Trim()
$repoName = "slayframe"
$remote = "https://github.com/$user/$repoName.git"

git remote remove origin 2>$null
& $gh repo view "$user/$repoName" 2>$null
if ($LASTEXITCODE -ne 0) {
    & $gh repo create $repoName --public --description "SlayFrame - Fabric client kill overlay for Minecraft 1.21.x" --source=. --remote=origin --push
} else {
    git remote add origin $remote
    git push -u origin main
}

Write-Host "Repo: https://github.com/$user/$repoName" -ForegroundColor Green
