# App lock (approved 1 Jan 2027)

The lock is approved. This file is written before the screen exists, because the recovery
path is the part that decides whether the lock is safe. A lock that can shut a woman out of
her own health records is worse than no lock.

## 1. What it protects

Locked:
- the journal (her own entries, and the notes she wrote on check-ins)
- memories (the things Lumi remembers about her)
- export (the button that puts her data in a file)

Not locked, deliberately:
- the cycle calendar, tracking, recipes, the comfort kit, help, and the safety block.
- the safety block is never behind the lock. A screen that offers "call someone" or
  "you are not alone" must open in one tap from a locked app. If the lock covered it, the
  lock would be the reason she could not get help.

The lock is optional and off by default. It is her choice, in Settings, with a plain
sentence about what it does: someone holding the phone cannot open the journal, the
memories or the export without her PIN.

## 2. How it opens

- A PIN she chooses (4 to 8 digits), or the phone's own biometric if she has one, or both.
- Biometric is a shortcut, never the only way in. The PIN always works.
- Wrong PIN: no lockout that destroys data, no countdown that grows without limit. After
  five wrong tries the screen waits thirty seconds between attempts and says so. Nothing
  is deleted, ever, no matter how many attempts.

## 3. One tap to a neutral screen

From anywhere in the locked area, one tap takes her to a neutral screen: the cycle
calendar, or a plain calendar-shaped screen with nothing written on it. Nothing in the
neutral screen names the journal, Lumi, or her cycle. The point is a phone that can be
handed to someone for a moment without a conversation.

The neutral screen is not a panic button that hides evidence: it does not delete anything,
and going back needs the PIN again, which is what makes it safe to use.

## 4. Recovery: the part that must never fail

She will forget the PIN. The recovery path, in order:

1. **The PIN is not the only key to her records.** The journal is encrypted with a key that
   lives in the phone's own keystore, not with the PIN. The PIN gates the screen; it does
   not derive the data key. So forgetting the PIN does not make the entries unreadable.
2. **Biometric as the way back in.** If the phone has a fingerprint or face enrolled, that
   opens the lock even when the PIN is forgotten, because the PIN and the biometric are two
   doors to the same room, not one door with two handles.
3. **The device credential as the way back in.** If biometric is unavailable, the phone's own
   screen lock (the PIN or pattern she uses to unlock the phone itself) can reset Lumi's
   lock. This is the standard Android route and it is the reason a forgotten Lumi PIN is
   never the end of the road.
4. **Reset the lock, keep the records.** A "I forgot my PIN" control on the lock screen
   resets the lock after the phone's own screen lock confirms it is her. It clears the PIN
   and keeps everything else: entries, memories, settings, account. She sets a new PIN or
   turns the lock off.
5. **If the phone's own screen lock is also gone** (a wiped phone, a new phone), the account
   is the way back for what syncs. The journal does not sync, by design, so a journal that
   existed only on a lost phone is lost. That is the price of the promise that the journal
   never leaves the phone, and the app says so in plain words on the screen where she turns
   the lock on, not in a policy page.

There is no path in which the app deletes her records to solve a forgotten PIN. If a
future change makes the PIN part of the key, this file is the thing it has to argue with.

## 5. What the screen must say

Turning the lock on shows, in her register and before the first PIN is set:

- what gets locked (journal, memories, export)
- that the safety screen stays open, always
- that forgetting the PIN does not lose her entries, and how she gets back in
- that if she loses the phone, the journal goes with it, because it never leaves the phone

## 6. Where it lives in the code

- Settings: the switch and the plain explanation.
- A lock gate in front of the journal, memories and export routes only.
- The PIN stored as a salted hash in DataStore, never the PIN itself, never in a log.
- The data key stays in the Android keystore. The PIN is compared, not used as a key.
- Tests: forgetting the PIN still opens the journal through the recovery route; the safety
  screen opens with the lock on; the neutral screen reveals nothing; five wrong tries wait
  and delete nothing.

## Removing the lock when she has forgotten the PIN

Decided in round five, and recorded here rather than left as a warning on a screen:

1. **The phone's own lock first.** `createConfirmDeviceCredentialIntent` asks for the fingerprint
   or the phone's PIN. It is the only credential that is not the PIN she just forgot.
2. **Then the account.** When the phone has no screen lock, removing Lumi's lock asks for the
   account password and signs in again. A code would arrive on the phone the person holding it is
   already holding, so it is the password, not a code.
3. **Neither exists.** Removal is still allowed, because she must never be locked out of her own
   records, and the dialog says plainly that on this phone the lock cannot be enforced: anyone
   holding it can open Lumi.

`AppLockRules.canRemoveLock` is the single place that decides, and `AppLockRulesTest` covers all
three cases.
