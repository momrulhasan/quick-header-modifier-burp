# Publishing

Recommended repository name:

```text
quick-header-modifier-burp
```

Recommended description:

```text
One-click request-header modifier for Burp Suite using the Montoya API.
```

Recommended topics:

```text
burp-suite montoya-api java http-headers web-security bug-bounty
```

## First publication

### Fast Windows method

From this folder, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\publish.ps1
```

The script creates a public GitHub repository in the currently authenticated
GitHub CLI account, pushes `main`, and pushes tag `v1.0.1`.

### Manual method

1. Create an empty GitHub repository with the recommended name.
2. Do not ask GitHub to add a README, license, or `.gitignore`; they are already
   included here.
3. Run:

```bash
git init -b main
git add .
git commit -m "Initial public release"
git remote add origin https://github.com/YOUR_USERNAME/quick-header-modifier-burp.git
git push -u origin main
git tag v1.0.1
git push origin v1.0.1
```

The tag triggers `.github/workflows/release.yml`, which builds the JAR and
creates the GitHub Release.

## Repository settings after publishing

- Enable Issues.
- Enable Discussions only if you want community support.
- Enable private vulnerability reporting under **Security**.
- Add the description and topics above.
- Protect `main` after the initial push.
- Require the CI workflow to pass before merging pull requests.
