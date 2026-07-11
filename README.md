<p align="center">
  <img src="docs/banner.png" alt="Quick Header Modifier banner" width="100%">
</p>

# Quick Header Modifier for Burp Suite

![Java 17](https://img.shields.io/badge/Java-17%2B-007396)
![Montoya API](https://img.shields.io/badge/Burp-Montoya%20API-f97316)
![License](https://img.shields.io/badge/license-MIT-green)

A small Burp Suite extension for setting, replacing, or removing one request
header across Burp tools and URLs with a single master switch.

## Features

- One-click global ON/OFF
- Set, replace, or remove one request header
- Modified header is visible immediately in **Proxy → Intercept**
- Applies to Proxy, Repeater, Intruder, Scanner, Sequencer, extensions, and
  other Burp HTTP tools
- Saves the selected header and ON/OFF state
- No external network calls
- Responses are left unchanged

## Install

1. Download `QuickHeaderModifier-1.0.1.jar` from
   [the latest release](../../releases/latest), or use the copy in `dist/`.
2. In Burp Suite, open **Extensions → Installed**.
3. Click **Add** and select **Java**.
4. Select the JAR.
5. Open the new **Quick Header** tab.
6. Enter a header name and value, click **Save / Apply**, and turn the master
   switch ON.

Generate a new request after changing a rule. Requests already waiting in
Intercept are not retroactively modified.

## Build from source

Requirements:

- JDK 17 or newer
- Gradle 8 or newer

```bash
gradle clean build
```

The JAR is written to `build/libs/` and copied to `dist/`.

## Example

```text
Header name: User-Agent
Header value: HackerOne
```

The extension can modify any syntactically valid request-header name. Avoid
sending credentials or sensitive identifiers to every destination.

## Safety

Use this extension only on systems you own or are explicitly authorized to
test. This project is not affiliated with PortSwigger, HackerOne, or any
bug-bounty platform.

## Documentation

- [Building and architecture](docs/ARCHITECTURE.md)
- [Publishing and releases](PUBLISHING.md)
- [Security policy](SECURITY.md)
- [Support](SUPPORT.md)
- [Changelog](CHANGELOG.md)

## License

MIT. See [LICENSE](LICENSE).
