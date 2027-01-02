# Sync decisions (settled by the user, 30 Dec 2026)

These govern the sync milestone. The privacy page and the code change in the same pass.

## 1. What syncs, what does not

Syncs to the account:
- cycle entries and cycle settings
- check-in status (the mood she picked, per day)
- preferences (language, favourites, dislikes, dietary, allergies, personality, check-in schedule)
- display name
- profile picture

Stays on the device only, encrypted with a key that never leaves the phone:
- journal entries
- free-text notes attached to check-ins

Journal entries and free-text notes are excluded from anything that leaves the phone,
including any export, unless she explicitly exports them herself.

## 2. Firestore rules

- Every read and write is scoped to the signed-in user's own documents.
- No collection may be readable or writable by another account.
- Rules ship with the sync work; they are not left in the default lock state.
- Cycle data is special-category health data: a rule that lets one user read another's
  records is the worst possible bug in this app.

## 3. Privacy page

Rewrite in the same pass so it describes this split exactly: what is stored on the
account, what never leaves the phone, and how the journal is encrypted. Do not describe
everything as encrypted on the phone once sync exists.
