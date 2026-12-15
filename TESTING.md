# 0.2.0-alpha acceptance tests

Status: NOT RUN. Compilation is not runtime validation.

Use a backed-up test world, Java 21, Minecraft 1.21.1, NeoForge 21.1.265 and Cobblemon 1.8.4. Install the same NPI build on client and server. Record exact mod versions and sanitized logs.

| Test | Expected result |
| --- | --- |
| Dedicated server without Jade or EMI | Starts without client class errors |
| Client without Jade or EMI | Joins; native overlays remain available |
| /pokeorigin status | Nonzero index count |
| /pokeorigin lookup lucario | Observed species definition sources |
| /pokeorigin lookup noivern#mega | Observed form sources if exact form exists |
| Fossil hybrid and custom namespace lookup | Matches actual defining archive or explicitly unresolved source |
| Jade | Species and matching form source on Pokémon |
| EMI search by species and source | Information entries, no obtainable item |
| EMI icons | Correct model/form or safe fallback |
| EMI recipe view | Origin information page, not craftable |
| Summary | Hover label follows selected Pokémon |
| PC | Shift-hover occupied box and party slots; no storage changes |
| Pokédex | Hover label follows selection; no discovery bypass |
| Client config | Each integration independently disabled after restart |
| /reload | Updated index and client snapshot |
| Disconnect/reconnect to another server | No stale source information |
| Client without NPI | Optional channel does not prevent login |
| Existing EMI Cobblemon compatibility addon | No crashes or unacceptable duplicate entries |
| Large modpack | Compare startup, reload, login, FPS and server tick time against baseline |

## Release gates

- No crashes, disconnects, inventory changes or progression changes.
- No silent false attribution: aggregate resource sources remain unresolved.
- Verify reflection targets in the actual runtime; inspect warnings for disabled overlays.
- Confirm EMI favorites and refresh lifecycle; confirm discovery restrictions.
- Record baseline and modified measurements before claiming performance improvements.
- Report each test as PASS, FAIL or NOT RUN, with evidence.
- Do not publish a stable release until failures are resolved.
