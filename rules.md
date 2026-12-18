# Rules for reusing this code

Axolotl Music DE is free software under the **GNU General Public License, version
3 only** (`GPL-3.0-only`); the full text is in [LICENSE](LICENSE).

Copyright (C) 2026 Axolotl Music DE (Pietro Bonaldo).

In short, you may use, copy, modify and redistribute this code, in source or
binary form, provided that:

1. **You keep it free.** Every copy you distribute, and every work derived from
   it, stays under the GPL-3.0 with the same freedoms for whoever receives it.
   You may not add terms that take those freedoms away: no extra restriction, no
   "non-commercial only" clause, no locked-down hardware.
2. **You give the source.** Whoever receives the program, as a binary or inside a
   device, must also receive, or be offered, the complete corresponding source of
   the version they run.
3. **You keep the notices.** Copyright notices and the license text travel with
   every copy, and a modified version says that it was modified and when.
4. **No warranty.** The software comes "as is"; the authors are not liable for it.
   Sections 15 and 16 of the license say it in full.

## What this means in practice

- A fork is welcome, but it must publish its own source under the GPL-3.0: a
  closed fork, or one relicensed to something permissive, is not allowed.
- Shipping the app in a store, an installer or a distribution package means
  making the source of that exact build available. Nothing else is required:
  no royalty, no permission to ask for, no registration.
- A plugin or a script that talks to the app over a documented protocol is not a
  derivative work of it; code copied into the app or linked into it is.
- You may not advertise a fork as "Axolotl Music" or present it as the official
  build, and you may not use the project's name or logo to suggest that the
  authors endorse it. That is trademark, not copyright, and it survives the
  license.
- The name and the logo of Axolotl Music DE remain the project's own.

## Third-party code inside this repository

Parts of the code were first published under the MIT License. MIT is compatible
with the GPL-3.0, so those parts are distributed here under the GPL-3.0 while
their MIT notice and attribution stay untouched in
[`licenses/AXOLOTL_CONTRIBUTORS.txt`](desktop/src/main/resources/licenses/AXOLOTL_CONTRIBUTORS.txt):
keeping that notice is a condition of the MIT license and of the GPL-3.0, not an
option. The bundled libraries, the fonts and the audio engine keep their own
licenses; the **single reference** for every third-party and other licence or
attribution in this repository is
[`Licences_attributions.md`](Licences_attributions.md) (replicated verbatim on
`axolotl-music-apk`). The in-app
[`licenses/THIRD_PARTY_NOTICES.md`](desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md)
is the runtime slice shown in Settings → About and must stay consistent with it.

## What this repository does not contain

Axolotl Music DE is original work: no part of another music player's code,
resources, strings, assets, UI, schema or naming is included or reused here
except the sources explicitly authorized in
[AGENTS.md](AGENTS.md) (Metrolist base, BitChord UI/backend/desktop UI branch,
owner's Vivi canvas method), and no contribution may introduce any other. See
the hard rule at the top of [AGENTS.md](AGENTS.md).
