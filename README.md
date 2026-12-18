# SMPCore

A Paper plugin for configurable SMP restrictions (enchantments, items, potions, crafting and world-specific explosion rules).

## Build

Requires JDK 21 and Maven 3.9+. Run `mvn clean package` from the repository root. The shaded plugin jar is written to `target/SMPCore-1.4.1.jar`; place it in the server's `plugins` directory and restart the server.

The Paper API is provided by the server and is not bundled. Runtime resources (`plugin.yml`, `config.yml` and `messages.yml`) are packaged at the jar root.
