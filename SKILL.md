---
name: patch-sync-bank
description: Make a bank of four Blackstar Beam Mini patches (Clean, Lead, Rhythm, and Crunch or a signature effect) for a band, song or player, as a file for the Patch Sync Android app. Use for any request for Beam Mini tones, patches or a bank.
---

# Patch Sync bank

The user asks for a band, song or player ("make me a Sum 41 bank"). Make one JSON file with four patches. The Patch Sync Android app picks it up from Downloads and loads it onto their Blackstar Beam Mini.

## Workflow

1. Research the gear every time, however well known the act is. Run two or three searches, then read the best one or two pages. Look for guitars, amps, cabs, effects and tuning, for the right era or song.
   - Best: interviews and rig rundowns with the player, producer or guitar tech (Guitar World, Premier Guitar, Guitar.com, MusicRadar).
   - Useful but weaker: Equipboard and fan wikis, which users write. Check what evidence they give.
   - Treat "amp settings" pages and forum posts as opinion, not fact.
   - If studio and live gear differ, aim for the record unless they say otherwise.
   - Map what you find to the nearest thing on the amp. If a source contradicts your first idea, change the patch. Don't add an effect as if it were theirs without a source; if it's your own choice, say so.
   - Stop after about six web calls. As close as reasonably possible is fine.
2. Always use this order, because it matches footswitches A to D:
   - A **Clean**: the artist's clean or quietest sound.
   - B **Lead**: solo sound. More mids and drive than Rhythm, slightly louder, usually with delay.
   - C **Rhythm**: main driven rhythm sound.
   - D **Crunch** by default: a sound between Clean and Rhythm. Use an effect instead only when the act is known for it, or a source ties it to a particular song or section, or the user asks for one. A pedal merely appearing on a gear list isn't enough. Pick the effect the act really used, not a stock phaser or chorus, and name the patch after it: "Autowah", "Fuzz", "Tremolo", "Echo", "Phaser". Never call it "Special" or "FX". In the reply, say which song it's for.
3. Run the builder below with the four patches filled in. Never write the bytes by hand.
4. Send the file with the file-sending tool. Name it `beam-bank-<artist>.json`, lower case with hyphens.
5. Reply briefly: a small table with patch, guitar and pickup, amp and drive, and what it's for. Then say in a few lines what's sourced, with citations, and what's a guess. Knob settings are nearly always your own judgement, so say so. Mention the artist's tuning if it isn't standard. Finish with one or two likely tweaks. Say it's a first go, because you can't hear it.

For a change to an existing bank ("Rhythm is too fizzy"), change only what's needed and send the whole bank again under the same bank name, which replaces it in the app.

Loading, if they ask: download the file, close the Beam app fully, open Patch Sync, tap Load onto amp, then reopen the Beam app for the pedal. It replaces slots 1 to 4 and leaves slot 5 alone.

## The user's gear

- Use the guitars and pickups the user has told you about. If you don't know, ask once, in one short question, or carry on and suggest a pickup type (bridge humbucker, neck single coil) for each patch.
- Name the guitar and pickup for each patch, and keep one guitar for the whole bank if possible.
- P90s and single coils hum, so put the gate on for driven patches.
- With a Beam Control pedal, switches A to D pick patches 1 to 4.
- The Beam's speakers are small, so go easy on bass.

## Limits

- All knobs are 0 to 100, shown as 0 to 10 in the app. Never send an amp knob above 100, because it crashed the amp.
- Built-in amps only. NAM captures can't go in a bank, and drives don't work in front of them.
- There is no foot-controlled wah, only autowah and envelope filter.
- Patch names: 20 plain characters or fewer. Use "<Artist> Clean", "<Artist> Lead", "<Artist> Rhythm" and "<Artist> Crunch" (or the effect's name), shortening the artist if needed.
- Typical gain: clean 20 to 40, crunch 40 to 55, rock 55 to 70, metal 65 to 85. Use less than instinct suggests, and less again with a drive in front.
- Level guide for amp volume: Clean about 75 to 80, Crunch about 68, Rhythm about 60, Lead about 66. On the Twin, volume is the only level control, so keep it near 55.

## What can be used

Values are given in the order shown. Leave a block out to switch it off.

**gate**: `gate` (threshold), `noise reduction` (amount)

**pre1**: `autowah` (range, sensitivity, q), `envelope filter` (gain, peak, type 0-2), `compressor` (sustain), `red squeeze` (squash, level)

**pre2**: `valve boost` (boost, tone), `ts` (drive, tone, level), `k drive` (gain, treble, output), `yellow drive` (drive, tone, level; SD-1 style), `og distortion` (distortion, tone, level; DS-1 style), `red drive` (drive, tone, level), `pie fuzz` (sustain, tone, volume; Big Muff style), `og fuzz` (attack, volume), `smile fuzz` (fuzz, volume; Fuzz Face style), `octave fuzz` (boost, volume), `rodent` (distortion, filter, volume; RAT style), `12 bar` (gain, tone, level; Blues Driver style)

**amp**: seven values.

| Name | Like | Values |
|---|---|---|
| `twin` | Fender Twin | volume, bright 0/1, bass, middle, treble, 0, 0 |
| `ace30` | Vox AC30 | gain, 0, bass, 0, treble, cut (higher is darker), volume |
| `800` | Marshall JCM800 | gain, 0, bass, middle, treble, presence, volume |
| `rec` | Mesa Rectifier | gain, 0, bass, middle, treble, presence, volume |
| `6l6` | EVH 5150 III | gain, 1, bass, middle, treble, presence, volume |
| `st james 6l6`, `st james el34`, `artisan 30`, `ht club 50`, `series one 100`, `st james 100` | Blackstar, roughly clean to heavy | gain, switch 0/1, bass, middle, treble, isf (low is American, high is British), volume |

**mod**: `bias tremolo` and `opto tremolo` (speed, depth, width, sync 0), `harmonic tremolo` (speed, crossover, depth, wide 0/1, sync 0), `phaser` (speed, depth, sync 0, width, res 0/1), `scripture phase` (speed, sync 0; Phase 90 style), `flanger` (speed, depth, sync 0, width, manual 0/1), `eclectic flanger` (colour, range, rate, sync 0), `vibrato` (speed, depth, sync 0), `chorus` (rate, depth, wide 0/1, sync 0), `vibe` (speed, intensity, volume, type 0/1, sync 0), `rotary` (slow, fast, volume, speed 0/1, drum/horn, sync 0)

**delay**: `digital` (mix, feedback, time, ping pong 0/1), `analogue` (mix, feedback, time), `tape` (mix, feedback, time, age 0/1), `multi tap` (mix, feedback, time, ping pong 0/1, mode 0-6), `shimmer` (mix, feedback, time, shimmer)

**reverb**: `chamber`, `hall`, `plate` (size, mix, tone, wide 0/1). `spring` and `cathedral` exist, but their knob order isn't confirmed, so avoid them.

**cab**: `1x12 open`, `1x12 closed`, `2x12 open`, `2x12 closed`, `4x12 classic`, `4x12 modern`. **mic**: `dynamic`, `condenser` (brighter), `ribbon` (darker), `in the room`. **room**: size 0 small, 1 medium, 2 large, then level 0-100.

Confirmed on the amp: the numbers for every effect, amp, cab and mic; the knob order for the amps, valve boost, chorus, multi tap and hall. The other knob orders are read from the pictures and factory patches. If the user says a knob is in the wrong place, believe them.

## Builder

Save this, change `BANK`, `FILE` and `PATCHES`, and run it. It stops with an error rather than write a bad file. The patches shown are an Oasis Clean and Rhythm, as a guide to format and levels.

```python
import json
GATE = {'gate': 0, 'noise reduction': 1}
PRE1 = {'autowah': 0, 'envelope filter': 1, 'compressor': 2, 'red squeeze': 3}
PRE2 = {'valve boost': 0, 'ts': 1, 'k drive': 2, 'yellow drive': 3, 'og distortion': 4, 'red drive': 5, 'pie fuzz': 6, 'og fuzz': 7, 'smile fuzz': 8, 'octave fuzz': 9, 'rodent': 10, '12 bar': 11}
AMP = {'st james 6l6': 0, 'artisan 30': 1, 'st james el34': 2, 'ht club 50': 3, 'series one 100': 4, 'st james 100': 5, '800': 10, 'twin': 11, 'ace30': 12, 'rec': 13, '6l6': 14}
MOD = {'bias tremolo': 0, 'opto tremolo': 1, 'harmonic tremolo': 2, 'phaser': 3, 'scripture phase': 4, 'flanger': 5, 'eclectic flanger': 6, 'vibrato': 7, 'chorus': 8, 'vibe': 9, 'rotary': 10}
DELAY = {'digital': 0, 'analogue': 1, 'tape': 2, 'multi tap': 3, 'shimmer': 4}
REVERB = {'chamber': 0, 'hall': 1, 'plate': 2, 'spring': 3, 'cathedral': 4}
CAB = {'1x12 open': 0, '1x12 closed': 1, '2x12 open': 2, '4x12 modern': 3, '4x12 classic': 4, '2x12 closed': 5}
MIC = {'dynamic': 1, 'condenser': 2, 'ribbon': 3, 'in the room': 4}
# used when a block is left out: stored switched off, ready to stomp on
OFF = {'gate': ('gate', 25), 'pre1': ('compressor', 25), 'pre2': ('ts', 30, 45, 60), 'mod': ('chorus', 30, 50, 1, 0), 'delay': ('multi tap', 25, 30, 53, 0, 2), 'reverb': ('hall', 35, 20, 50, 1)}

def block(table, value, default=None):
    on = value is not None
    kind, *knobs = value if on else default
    assert len(knobs) <= 12 and all(isinstance(k, int) and 0 <= k <= 100 for k in knobs), (kind, knobs)
    return [table[kind], int(on), *knobs] + [0] * (12 - len(knobs))

def patch(name, amp, cab, mic, room=(1, 25), gate=None, pre1=None, pre2=None, mod=None, delay=None, reverb=None):
    raw = name.encode('ascii')
    assert 0 < len(raw) <= 20, name
    assert len(amp) == 8, 'an amp needs its name and seven values'
    assert room[0] in (0, 1, 2) and 0 <= room[1] <= 100, room
    data = (block(GATE, gate, OFF['gate']) + block(PRE1, pre1, OFF['pre1']) + block(PRE2, pre2, OFF['pre2']) + block(AMP, amp)
            + block(MOD, mod, OFF['mod']) + block(DELAY, delay, OFF['delay']) + block(REVERB, reverb, OFF['reverb'])
            + [3, 88, CAB[cab], MIC[mic], 0, room[0], room[1], 2] + [0] * 16)
    assert len(data) == 122
    return {'name': list(raw) + [0] * (21 - len(raw)), 'data': data}

BANK = 'Oasis'
FILE = 'beam-bank-oasis.json'
PATCHES = [  # Clean, Lead, Rhythm, Crunch (or a signature effect)
    patch('Oasis Clean', amp=('ace30', 35, 0, 45, 0, 55, 40, 80), cab='2x12 open', mic='in the room', room=(0, 20),
          pre1=('compressor', 25), reverb=('hall', 35, 20, 50, 1)),
    patch('Oasis Rhythm', amp=('800', 60, 0, 50, 70, 55, 45, 60), cab='4x12 classic', mic='dynamic', room=(1, 40),
          gate=('gate', 30), pre2=('ts', 30, 45, 60), reverb=('plate', 40, 20, 50, 1)),
]

assert 1 <= len(PATCHES) <= 4 and 0 < len(BANK) <= 40
json.dump({'type': 'beam-patches', 'version': 1, 'bank': BANK, 'patches': PATCHES}, open(FILE, 'w'))
print('wrote', FILE, len(PATCHES), 'patches')
```