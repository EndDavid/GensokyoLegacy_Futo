## Licence

**LGPL-2.1**, the same licence as the upstream mod:

- `LICENSE` — the full licence text, byte-identical to upstream's.
- `NOTICE` — provenance, what the licence covers (ported code *and* the assets taken
  from upstream), and the licences of the bundled and required third-party libraries.

Both files are also packaged inside the built jar (`LICENSE-gensokyolegacy`,
`NOTICE-gensokyolegacy`), and the manifest carries `License: LGPL-2.1`.

## Building

Requires JDK 17 (the Gradle daemon may run on 21) and a Mojang-mapped 1.20.1
toolchain resolved by Loom.

```bash
./gradlew build          # jar in build/libs/
./gradlew runClient      # dev client
./gradlew runServer      # dev dedicated server
```

The Porting Lib modules and `reach-entity-attributes` are embedded through a local
Maven repository (`libs-maven/`, coordinates `gl.embedded:*`), because Loom can only
nest module components, not bare file dependencies. `port/embedded-repo.txt` lists the
coordinates.

## Layout

| Path | Contents |
|---|---|
| `src/main/java` | mod sources, the `net.minecraftforge.*` compatibility shim, the Porting Lib-style API layer |
| `src/main/resources` | assets and data, merged from upstream's `src/main/resources` and `src/generated/resources` |
| `docs/` | porting log: error wall, compatibility registry, shim status |
| `port/` | helper scripts (error scan, mixin validation, subscriber generation, model audit) |

## Status

The client / integrated-server build is **basically playable**: content registration,
rendering, GUI and mod integrations are in place and verified in the runtime matrix of
`docs/07-progress-20261130.md`. The dedicated server **boots but is not production-ready**
— the server-only defects and the remaining gaps are listed in
`docs/07-progress-20261130.md` §2 and the `docs/audit/` reports. Those two are the current
source of truth; `docs/03-error-wall.md`, `docs/06-port-gap-audit.md` and
`port/event-audit.txt` are kept as historical records only.