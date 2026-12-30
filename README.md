# Doodle Steps

A learn-to-draw app for Android tablets with a pen. Trace a picture one step at a time, or draw freely.

- 761 pictures in 28 groups, plus tracing from your own photos
- Puzzles: colour by numbers, dot to dot, mazes, finish the half, copy the grid and spot the difference, with sums and times tables that a grown-up can switch on
- Writing: normal or joined, on school lines, with friendly feedback on how clear it is; words and sentences by age, your own weekly spellings, left, right or both hands, and extra help with b and d
- Easier reading: off-white pages with bigger, more spaced-out words
- 36 detailed pages for teenagers and adults to colour in
- Nine languages: English, French, Spanish, German, Italian, Polish, Portuguese, Romanian and Turkish, each with its own letters and short words to trace
- Three levels for every picture: trace the lines, join a few dots, or draw from memory
- Reads each step out loud with the tablet's own voice
- Ticks for finished pictures, a favourites group, and rainbow, glitter and mirror drawing
- Only the pen draws, so a resting hand leaves no marks. Two fingers zoom.
- Finished drawings are copied to the tablet's Photos by themselves (can be turned off)
- No adverts or accounts. The app never sends drawings or photos anywhere.
- Updates itself from this repo's releases, under Grown-ups

## Building

`./build.sh` makes `out/DoodleSteps.apk`. It needs a JDK, the Kotlin compiler, aapt, zipalign and the Android SDK. Set `SDK` and `KC` to where yours are.

## Releasing a new version

Raise `versionCode` and `versionName` in `app/src/main/AndroidManifest.xml` and push to `main`. GitHub builds it, signs it and publishes the release, and the app offers it as an update.

Signing uses a repository secret called `SIGNING`. Every update must be signed with the same key or Android will refuse it, so keep a private copy.

## Changing the pictures

Pictures are drawn in code in `tools/pics.py` and the `tools/more_*.py` files. Run `python3 tools/make.py` from this folder (it needs `pip install shapely`), then build again.

## Changing the words

The translations are in `tools/lang/`, one line per phrase with a column for each language. Run `python3 tools/make.py` afterwards; it stops if anything is missing.

## Font

Andika by SIL International, under the SIL Open Font License (`app/src/main/assets/Andika-OFL.txt`).
