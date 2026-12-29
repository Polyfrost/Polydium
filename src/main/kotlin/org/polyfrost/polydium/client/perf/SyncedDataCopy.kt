package org.polyfrost.polydium.client.perf

import net.minecraft.network.syncher.EntityDataAccessor

fun interface SyncedDataCopy {
    fun `polydium$storeSyncedValue`(accessor: EntityDataAccessor<*>, value: Any)
}
