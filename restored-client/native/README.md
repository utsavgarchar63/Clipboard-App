# Matching ARM64 native counterparts

These eleven unmodified libraries were recovered from APKPure's ARM64 variant
of the same authorized FotoAI 2.5.5 (96) reference. The supplied ARMv7 XAPK remains
the source for all client code, resources and behavior.

Android `apksigner verify --print-certs` validated both the downloaded base and
ARM64 split. Their signer SHA-256 equals the supplied reference's signer. All four
application DEX files and the embedded ad DEX are byte-identical across variants.
`provenance.json` records the archive, signer and per-library hashes, with the
[distribution source](https://apkpure.net/fotoai-keyboard-themes-fonts/com.foto.ai.keyboard/download).

`native_support.py` checks exact counterpart coverage, file hashes, ELF64/AArch64
headers and 16 KB load-segment alignment/congruence before copying. This avoids
relabeling ARM32 binaries or mixing libraries from another client version.

All ARM64 libraries pass those static checks. The API 30 x86_64 QA emulator runs
the app as an ARM64 process through ARM translation, with a 4 KB page size. A
physical ARM64 device and 16 KB runtime have not yet been tested. The draft bundle
also requests 16 KB ZIP alignment; these checks do not certify release readiness.
