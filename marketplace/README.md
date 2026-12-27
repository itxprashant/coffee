# Coffee module marketplace

Static module store hosted on `bots-server`, installable from the Coffee app.

## Public URL

```
https://4-246-65-142.sslip.io/coffee-marketplace
```

- Catalog: `{baseUrl}/catalog.json`
- Module bundle: `{baseUrl}/modules/{id}/manifest.json` + `module.dex`

## Deploy

Exports all dynamic modules, builds `catalog.json`, rsyncs to the VM, and configures Caddy:

```bash
chmod +x marketplace/deploy.sh
./marketplace/deploy.sh
```

## App install flow

### Android

1. Open **Modules** in Coffee
2. Browse the **Store** section
3. Tap **Install** on a module
4. Module downloads into app storage and loads automatically

### Desktop

The store serves **Android DEX bundles only**. Use **Modules → Import module** with a `module.jar` export instead. See [MODULES.md](../MODULES.md#linux-desktop).

Default store URL in the app: `https://4-246-65-142.sslip.io/coffee-marketplace`

## Add a module to the store

1. Export the module: `./gradlew :modules:<name>:exportCoffeeModule`
2. Redeploy: `./marketplace/deploy.sh`

The deploy script exports `sample-greeting`, `safexpress-tracker`, and `pitsport` by default. Add new modules to the `gradlew` list in `marketplace/deploy.sh`.
