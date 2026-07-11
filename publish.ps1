param(
  [ValidateSet("public", "private")]
  [string]$Visibility = "public"
)

$ErrorActionPreference = "Stop"
$RepoName = "quick-header-modifier-burp"
$Tag = "v1.0.1"
$Description = "One-click request-header modifier for Burp Suite using the Montoya API."

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
  throw "Git is not installed or is not in PATH."
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
  throw "GitHub CLI is not installed or is not in PATH."
}

gh auth status | Out-Host

if (-not (Test-Path ".git")) {
  git init -b main
}

git add .
$changes = git status --porcelain
if ($changes) {
  git commit -m "Initial public release"
}

$repoExists = $true
try {
  gh repo view $RepoName *> $null
} catch {
  $repoExists = $false
}

if (-not $repoExists) {
  if ($Visibility -eq "public") {
    gh repo create $RepoName --public --source . --remote origin --push --description $Description
  } else {
    gh repo create $RepoName --private --source . --remote origin --push --description $Description
  }
} else {
  if (-not (git remote get-url origin 2>$null)) {
    $owner = gh api user --jq .login
    git remote add origin "https://github.com/$owner/$RepoName.git"
  }
  git push -u origin main
}

if (-not (git tag --list $Tag)) {
  git tag -a $Tag -m "Quick Header Modifier $Tag"
}
git push origin $Tag

Write-Host ""
Write-Host "Published $RepoName and pushed $Tag." -ForegroundColor Green
Write-Host "GitHub Actions will build the JAR and create the release."
