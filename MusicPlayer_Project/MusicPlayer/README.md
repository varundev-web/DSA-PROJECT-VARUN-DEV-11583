# 🎵 Music Player

**DSA Project #77 — Section 3L**
**Student:** Varun Dev  |  **ERP:** RU-25-11583
**Required concepts:** Doubly Linked List · Circular List · Stack · Binary Search Tree

A console music player with a searchable song library, editable playlists with undo, and a playback
engine (next / previous, repeat, shuffle). Playback is simulated: time moves forward with a "tick",
so songs finish and auto-advance exactly like a real player, without needing audio files.

> **Every data structure is implemented from scratch** – no `LinkedList`, `Stack`, `TreeMap` or
> `Collections.shuffle` is used for the project logic.

---

## Where each data structure is used

| Structure | Role in the player | Key operations |
|---|---|---|
| **Binary Search Tree** (two trees: by title, by artist) | Song library | Insert, delete (leaf / one child / two children), **prefix autocomplete** and **"all songs by artist" as range queries** in O(log n + k), A-Z listing by in-order walk |
| **Doubly Linked List** | Playlist | O(1) next / previous neighbour, insert at any position, remove, move a song, reverse |
| **Circular Linked List** | Repeat-all and shuffle ring | `advance()` never falls off the end – the last song links back to the first |
| **Stack** | (1) play history for the **Previous** button, (2) **undo** of playlist edits | push / pop in O(1) |

## Features

- Add / delete songs with validation (duplicate title+artist rejected, sensible duration and year)
- Browse A-Z, **autocomplete search**, browse by artist
- Multiple playlists; add at a position, remove, move, reverse, **undo any edit**
- Player: play, pause / resume, next, previous (restarts the song if more than 3 s in, like real players), jump to a song
- **Repeat off / all / one**, **shuffle** (Fisher-Yates, every song exactly once per lap)
- **Time simulation:** songs auto-advance and leftover time carries into the next song
- Deleting a song also removes it from every playlist, and the player keeps working
- **Self-balancing safeguard:** the BST is rebuilt perfectly balanced if sorted input makes it too deep
- Auto-save to `data/songs.csv` and `data/playlists.csv` (atomic write)
- 18 dependency-free tests + GitHub Actions workflow

## Project structure

```
src/main/java/musicplayer/
├── Main.java          console menu          Demo.java   scripted walkthrough (--demo)
├── ds/                DoublyLinkedList, CircularLinkedList, ArrayStack, BinarySearchTree
├── model/             Song
├── service/           MusicLibrary, Playlist, Player, MusicApp, MusicPlayerException
└── storage/           CsvStore
src/test/java/musicplayer/TestRunner.java
```

## How to run

Requires **JDK 17+**.

```bash
./run.sh            # interactive menu          (Windows: run.bat)
./run.sh --demo     # scripted demo
./run.sh test       # run all tests
```

Manual: `mkdir out && javac -d out $(find src -name '*.java') && java -cp out musicplayer.Main`

## Sample output (`--demo`)

```
--- 2. Autocomplete: titles starting with "mi" (one range query on the BST) ---
  S0001  Midnight Rain     Aria Vale     Night Drive   3:34  Pop        2021
  S0009  Mirage            Kairo         City Pulse    4:12  Electronic 2020

--- 7. Repeat-all uses the circular list: it never runs off the end ---
  an hour later: PLAYING  Midnight Rain - Aria Vale  [0:54 / 3:34]  repeat=ALL shuffle=off
```

## Possible extensions

Real audio playback (JavaFX / javax.sound), lyrics and album art, smart playlists by genre or year,
a queue ("play next"), a GUI.
