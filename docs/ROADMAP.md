# Nexo roadmap

## Alpha 01 (included)
- Native Android Compose shell and Liquid Glass-inspired components.
- Local account CRUD and archive/restore.
- Antigravity and Codex service periods.
- Manual usage log and availability calculation.
- AES-256-GCM encrypted local vault backed by Android Keystore.

## Next milestones
1. Add biometric/device-credential gating with AndroidX Biometric and authenticate-before-use Keystore keys.
2. Add encrypted backup/export and validated restore, including explicit warning that backup password is required to move data to another device.
3. Add local notifications for accounts returning to availability.
4. Add account-to-service associations and independent active periods per account/service pair.
5. Add dashboard filters, search, statistics, and richer event editing.
6. Add UI/instrumentation tests, run on the Samsung Galaxy A55, and verify APK signing/release configuration.


## Alpha 02 update

- [x] Persist account ordering and display accounts in that order.
- [x] Start fresh vaults with the 11 requested slots, keeping personal details out of source control.
- [ ] Add a secure in-app bulk import flow for account names and email addresses.
- [ ] Run a full Android CI build and test the APK on the Galaxy A55.
