# Nexo account slot order · alpha 02

Nexo starts with 11 empty slots in this order. This mapping records which entry from the original list belongs in each slot, without embedding personal names, email addresses, or credentials in the app source.

| App position | Slot alias | Original list entry |
|---:|---|---:|
| 1 | `cuenta-01` | 1 |
| 2 | `cuenta-02` | 2 |
| 3 | `cuenta-03` | 7 |
| 4 | `multi01` | 3 |
| 5 | `multi02` | 4, uses digit zero (`0`) |
| 6 | `multi03` | 5 |
| 7 | `multi04` | 6 |
| 8 | `multi05` | 9 |
| 9 | `multi06` | 10 |
| 10 | `multi07` | 8 |
| 11 | `cuenta-11` | 11 |

Edit each slot inside Nexo to enter its display name, email address, password and notes. Those personal details are stored in the encrypted local vault, not in this source package.
