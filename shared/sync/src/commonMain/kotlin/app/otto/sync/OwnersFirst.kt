package app.otto.sync

internal fun SyncedStore.ownersFirst(keys: Set<PartKey>): List<PartKey> = keys.sortedBy { key -> generateSequence(key, ::ownerOf).count() }
