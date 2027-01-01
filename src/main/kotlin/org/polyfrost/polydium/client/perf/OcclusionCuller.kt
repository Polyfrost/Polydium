package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && sodium {
//? if >= 26.3
import net.minecraft.client.Minecraft
//? if >= 26.1 && < 26.2
/*import com.mojang.blaze3d.systems.RenderSystem*/
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.polyfrost.polydium.mixin.client.perf.sodium.MixinOcclusionListAccessor
import it.unimi.dsi.fastutil.HashCommon
import it.unimi.dsi.fastutil.ints.IntArrayList
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import java.util.Arrays
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.atomic.AtomicInteger
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices
import net.caffeinemc.mods.sodium.client.render.chunk.LocalSectionIndex
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass
import net.caffeinemc.mods.sodium.client.util.iterator.ByteIterator
import net.minecraft.core.SectionPos
import org.joml.Matrix4f

object OcclusionCuller {
    private val ENABLED = PolydiumMixinPlugin.SODIUM_PERF && !PolydiumMixinPlugin.isDisabled("OcclusionCull")
    private val FORCE = java.lang.Boolean.getBoolean("polydium.forceOcclusionCull")
    private const val WIDTH = OcclusionDepth.WIDTH
    private const val HEIGHT = OcclusionDepth.HEIGHT
    private const val MASK_WORDS = 4
    private const val NEAR = 0.1F
    private const val CLIP_NEAR = 0.01F
    private const val SCREEN_MARGIN = 0.01F
    private const val DEPTH_RELATIVE = 1.0e-3F

    //? if >= 26.2 {
    private const val DEPTH_ABSOLUTE = 0.0F

    //?} else {
    /*private const val DEPTH_ABSOLUTE = 1.0e-6F
    *///?}
    private const val LEVEL_SPAN = 4
    private const val CORNER_SLOTS = 256
    private const val CORNER_FLOATS = 32
    private const val SIZE_BITS = 6
    private const val MAX_CARVED = 4096
    private const val CARVE_TILE = 8
    private const val CARVE_COLUMNS = (WIDTH + CARVE_TILE - 1) / CARVE_TILE

    @JvmField internal val MIN_INTERVAL: Long = Integer.getInteger("polydium.occlusionCaptureMs", 100) * 1_000_000L
    private const val TEST_BUDGET = 0.5
    private const val EYE_TOLERANCE = 0.5

    // The pyramid is reused while the eye stays this fraction of the nearest occluder's view depth away,
    // so moving through scaffolding, ladders or fences never tests against faces the eye has already passed.
    private const val NEAR_TOLERANCE = 0.25
    private const val REPROJECT_LIMIT = 8.0
    private const val HIGH_YIELD = 0.15F
    private const val LOW_YIELD = 0.05F
    private const val YIELD_WEIGHT = 0.25F
    private const val YIELD_SAMPLES = 16
    private const val MAX_BACKOFF = 16
    private const val BACKOFF_CEILING = 500_000_000L
    private val CAN_BACK_OFF = !PolydiumMixinPlugin.isDisabled("OcclusionBoundsSection") && !PolydiumMixinPlugin.isDisabled("OcclusionBoundsSprite") && !PolydiumMixinPlugin.isDisabled("OcclusionBoundsConsumer")
    private val PYRAMID = createPyramid()
    private val LEVEL_WIDTHS = levelWidths()
    private val MATRIX = FloatArray(16)
    private val TESTED_DEPTH = FloatArray(WIDTH * HEIGHT)
    private val NDC_X = ndcColumns()
    private val REPROJECT_BANDS = Math.clamp((Runtime.getRuntime().availableProcessors() / 2).toLong(), 1, 4)
    private val BAND_DEPTH = bandDepths()
    private val BAND_NEAREST = FloatArray(REPROJECT_BANDS)

    // rows each band wrote last; the rest of its buffer is all infinity once it has run
    private val BAND_FROM = IntArray(REPROJECT_BANDS)
    private val BAND_TO = IntArray(REPROJECT_BANDS) { HEIGHT }
    private val NEXT_BAND = AtomicInteger(REPROJECT_BANDS)
    private val DONE_BANDS = AtomicInteger(REPROJECT_BANDS)
    private val QUEUED_HELPERS = AtomicInteger()
    private val CLAIM_BANDS: Runnable = Runnable {
        QUEUED_HELPERS.decrementAndGet()
        claimBands()
    }
    private val TESTED_MATRIX = FloatArray(16)
    private val CORNER_OFFSETS = FloatArray(CORNER_SLOTS * CORNER_FLOATS)
    private val CORNER_SIZES = IntArray(CORNER_SLOTS)
    private val CLIP_CORNERS = FloatArray(8 * 3)
    private val CARVE_HIGHEST = FloatArray(CARVE_COLUMNS * ((HEIGHT + CARVE_TILE - 1) / CARVE_TILE))
    private val HIDDEN = LongArray(MASK_WORDS)
    private val KEPT = LongArray(MASK_WORDS)
    private val VIEW_PROJECTION = Matrix4f()
    private val INVERSE = Matrix4f()
    private val REGIONS = ReferenceOpenHashSet<RenderRegion>()
    private val CULLED_REGIONS = ReferenceOpenHashSet<RenderRegion>()
    private val TESTED_REGIONS = ReferenceOpenHashSet<RenderRegion>()
    private val UNTESTED_REGIONS = ReferenceArrayList<RenderRegion>()
    private val UNTESTED_SECTIONS = IntArrayList()
    private val FILTERED = OcclusionSectionIterator()

    internal var nestedView = false
        private set

    private var culling = false
    private var sectionsChanged = false
    private var retestPending = false
    private var testGeneration = 0
    private var testedCount = 0
    private var hiddenCount = 0
    private var captureBackoff = 1
    private var yieldAverage = -1.0F
    private var testedVersion = 0L
    private var testedSequence = 0L
    private var excludedVersion = 0L
    private var testNanos = 0L
    private var fillStart = 0L
    private var testedX = 0.0
    private var testedY = 0.0
    private var testedZ = 0.0
    private var eyeTolerance = EYE_TOLERANCE
    private var reprojectShiftX = 0f
    private var reprojectShiftY = 0f
    private var reprojectShiftZ = 0f
    private var reprojectShiftW = 0f
    private var reprojectInverseX = 0f
    private var reprojectInverseY = 0f
    private var reprojectInverseZ = 0f
    private var reprojectInverseW = 0f
    private var sourceX = 0.0
    private var sourceY = 0.0
    private var sourceZ = 0.0

    @JvmStatic fun beginNestedView(sharesBatches: Boolean) {
        nestedView = true

        if (sharesBatches)
            showAll()
    }

    @JvmStatic fun endNestedView(nested: Boolean) {
        nestedView = nested
    }

    @JvmStatic fun filter(list: ChunkRenderList, sections: ByteIterator?): ByteIterator? {
        if (sections == null || nestedView || !CULLED_REGIONS.contains(list.region))
            return sections

        val start = System.nanoTime()
        val hidden = list.region.uncheckedCast<RegionOcclusion>().`polydium$getHiddenSections`()

        FILTERED.reset()

        while (sections.hasNext()) {
            val section = sections.nextByteAsInt()

            if (((hidden[section ushr 6] ushr section) and 1L) == 0L)
                FILTERED.add(section)
        }

        if (fillStart == 0L)
            GpuWaitMeter.addCullCost(System.nanoTime() - start)

        return if (FILTERED.isEmpty()) null else FILTERED
    }

    @JvmStatic fun filling(region: RenderRegion, pass: TerrainRenderPass) {
        if (!nestedView && region.uncheckedCast<RegionOcclusion>().`polydium$takeRefill`(pass))
            fillStart = System.nanoTime()
    }

    @JvmStatic fun filled() {
        if (fillStart == 0L)
            return

        GpuWaitMeter.addCullCost(System.nanoTime() - fillStart)
        fillStart = 0L
    }

    @JvmStatic fun cull(lists: ChunkRenderListIterable, matrices: ChunkRenderMatrices, cameraX: Double, cameraY: Double, cameraZ: Double) {
        if (nestedView)
            return

        VIEW_PROJECTION.set(matrices.projection()).mul(matrices.modelView()).get(MATRIX)

        if (!ENABLED)
            return

        GpuWaitMeter.frame()

        if (!canCull()) {
            val start = System.nanoTime()

            stopCulling()
            GpuWaitMeter.addCullCost(System.nanoTime() - start)

            return
        }

        val start = System.nanoTime()

        update(lists, matrices, cameraX, cameraY, cameraZ)

        if (OcclusionDepth.canCapture())
            collectAnimated(lists)

        GpuWaitMeter.addCullFrame(System.nanoTime() - start, culling, !CULLED_REGIONS.isEmpty())
    }

    @JvmStatic private fun canCull(): Boolean {
        if (!PolydiumToggles.occlusionCulling || IrisShaders.packInUse())
            return false

        //? if >= 26.3 {
        if (Minecraft.getInstance().gameRenderer.useImprovedTransparency() || OcclusionDepth.mainPassForeign())
            return false
        //?}

        return FORCE || GpuWaitMeter.cullingPays()
    }

    @JvmStatic private fun update(lists: ChunkRenderListIterable, matrices: ChunkRenderMatrices, cameraX: Double, cameraY: Double, cameraZ: Double) {
        //? if >= 26.1 && < 26.2 {
        /*val depthScale = if (RenderSystem.getDevice().isZZeroToOne) 1.0F else 0.5F

        var column = 0
        while (column < 16) {
            MATRIX[column + 2] = (MATRIX[column + 3] - MATRIX[column + 2]) * depthScale
            column += 4
            }
        *///?} else if < 26.2 {
        /*var column = 0
        while (column < 16) {
            MATRIX[column + 2] = (MATRIX[column + 3] - MATRIX[column + 2]) * 0.5F
            column += 4
            }
        *///?} else {
        if (matrices.projection().m22() > 0.5F) {
            var column = 0
            while (column < 16) {
                MATRIX[column + 2] = (MATRIX[column + 3] + MATRIX[column + 2]) * 0.5F
                column += 4
            }
        }
        //?}
        collectSections(lists)
        releaseAbsentRegions()

        OcclusionDepth.describeFrame(MATRIX, cameraX, cameraY, cameraZ)

        if (OcclusionDepth.latestVersion() == 0L)
            return

        if (isBeyond(cameraX, cameraY, cameraZ, OcclusionDepth.latestX(), OcclusionDepth.latestY(), OcclusionDepth.latestZ(), REPROJECT_LIMIT)) {
            showAll()

            return
        }

        val start = System.nanoTime()
        val freshDepth = OcclusionDepth.latestVersion() != testedVersion

        if (OcclusionDepth.latestVersion() != excludedVersion) {
            excludedVersion = OcclusionDepth.latestVersion()
            excludeOccluders()
        }

        if (isUnchanged(cameraX, cameraY, cameraZ))
            return

        val rebuild = !isPyramidCurrent(cameraX, cameraY, cameraZ)

        if (rebuild) {
            remember(cameraX, cameraY, cameraZ)
            buildPyramid()
        }

        if (rebuild)
            testGeneration++

        TESTED_REGIONS.clear()
        TESTED_REGIONS.addAll(REGIONS)
        testSections(lists, !rebuild)
        culling = true
        retestPending = false

        if (rebuild)
            testNanos = System.nanoTime() - start

        if (freshDepth)
            trackYield()
    }

    @JvmStatic internal fun captureInterval(): Long {
        val interval = if (FORCE) MIN_INTERVAL else Math.max(MIN_INTERVAL, (testNanos / (GpuWaitMeter.waitShare() * TEST_BUDGET)).toLong())
        val ceiling = Math.max(BACKOFF_CEILING, MIN_INTERVAL)

        return Math.min(Math.min(interval, ceiling) * captureBackoff, ceiling)
    }

    @JvmStatic fun reset() {
        stopCulling()
    }

    @JvmStatic fun hiddenRebuilt(region: RenderRegion, section: Int) {
        val hidden = region.uncheckedCast<RegionOcclusion>().`polydium$getHiddenSections`()

        if (((hidden[section ushr 6] ushr section) and 1L) != 0L)
            hiddenCount--

        hidden[section ushr 6] = hidden[section ushr 6] and ((1L shl section).inv())
        region.uncheckedCast<RegionOcclusion>().`polydium$clearBatches`()
        boundsChanged(region, section)

        if ((((hidden[0] or hidden[1]) or hidden[2]) or hidden[3]) == 0L)
            CULLED_REGIONS.remove(region)
    }

    @JvmStatic fun boundsChanged(region: RenderRegion, section: Int) {
        if (!culling)
            return

        UNTESTED_REGIONS.add(region)
        UNTESTED_SECTIONS.add(section)
    }

    @JvmStatic fun occluderChanged(region: RenderRegion, section: Int, bounds: Int, drawnThrough: Long) {
        val blockX = SectionPos.sectionToBlockCoord(region.chunkX + LocalSectionIndex.unpackX(section))
        val blockY = SectionPos.sectionToBlockCoord(region.chunkY + LocalSectionIndex.unpackY(section))
        val blockZ = SectionPos.sectionToBlockCoord(region.chunkZ + LocalSectionIndex.unpackZ(section))

        OcclusionDepth.excludeFromPending(blockX, blockY, blockZ, bounds, drawnThrough)

        if (OcclusionDepth.latestVersion() != 0L && OcclusionDepth.latestSequence() <= drawnThrough && clearDepth(blockX, blockY, blockZ, bounds, true, null))
            retestPending = true
    }

    @JvmStatic private fun excludeOccluders() {
        val excluded = OcclusionDepth.latestExcluded()

        val merged = if (excluded.size > MAX_CARVED * 4) CARVE_HIGHEST else null

        if (merged != null)
            Arrays.fill(merged, Float.NEGATIVE_INFINITY)

        var index = 0
        while (index < excluded.size) {
            clearDepth(excluded.getInt(index), excluded.getInt(index + 1), excluded.getInt(index + 2), excluded.getInt(index + 3), false, merged)
            index += 4
        }

        if (merged == null)
            return

        val depths = OcclusionDepth.latestDepth()

        for (index in depths.indices) {
            val depth = depths[index]

            if (depth > 0.0F && depth <= merged[index / WIDTH / CARVE_TILE * CARVE_COLUMNS + index % WIDTH / CARVE_TILE])
                depths[index] = 0.0F
        }
    }

    @JvmStatic private fun collectAnimated(lists: ChunkRenderListIterable) {
        for (list in iterable(lists)) {
            val region = list.region
            val occlusion = region.uncheckedCast<RegionOcclusion>()
            val animated = occlusion.`polydium$getAnimatedBounds`()
            val hidden = occlusion.`polydium$getHiddenSections`()
            val sections = list.sectionsWithGeometryIterator(false)

            if (sections == null)
                continue

            while (sections.hasNext()) {
                val section = sections.nextByteAsInt()

                if (animated[section] != 0 && ((hidden[section ushr 6] ushr section) and 1L) == 0L)
                    OcclusionDepth.addFrameAnimated(
                        SectionPos.sectionToBlockCoord(region.chunkX + LocalSectionIndex.unpackX(section)),
                        SectionPos.sectionToBlockCoord(region.chunkY + LocalSectionIndex.unpackY(section)),
                        SectionPos.sectionToBlockCoord(region.chunkZ + LocalSectionIndex.unpackZ(section)),
                        animated[section])
            }
        }
    }

    @JvmStatic private fun clearDepth(blockX: Int, blockY: Int, blockZ: Int, bounds: Int, rebuilt: Boolean, merged: FloatArray?): Boolean {
        val matrix = OcclusionDepth.latestMatrix()
        val originX = (blockX - OcclusionDepth.latestX()).toFloat()
        val originY = (blockY - OcclusionDepth.latestY()).toFloat()
        val originZ = (blockZ - OcclusionDepth.latestZ()).toFloat()
        var crossing = false
        var ahead = false
        var outside = 0b1111
        var nearest = Float.NEGATIVE_INFINITY
        var left = Float.POSITIVE_INFINITY
        var bottom = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var top = Float.NEGATIVE_INFINITY

        for (corner in 0 until 8) {
            val x = originX + (if ((corner and 1) == 0) SectionBounds.min(bounds, 0) else SectionBounds.max(bounds, 0))
            val y = originY + (if ((corner and 2) == 0) SectionBounds.min(bounds, 1) else SectionBounds.max(bounds, 1))
            val z = originZ + (if ((corner and 4) == 0) SectionBounds.min(bounds, 2) else SectionBounds.max(bounds, 2))
            val clipX = matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12]
            val clipY = matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13]
            val w = matrix[3] * x + matrix[7] * y + matrix[11] * z + matrix[15]

            CLIP_CORNERS[corner * 3] = clipX
            CLIP_CORNERS[corner * 3 + 1] = clipY
            CLIP_CORNERS[corner * 3 + 2] = w

            ahead = ahead or (w > 0.0F)
            crossing = crossing or (w <= NEAR)
            outside = outside and ((((if (clipX < -w) 1 else 0) or (if (clipX > w) 2 else 0)) or (if (clipY < -w) 4 else 0)) or (if (clipY > w) 8 else 0))

            if (w <= CLIP_NEAR)
                continue

            val inverseW = 1.0F / w
            val screenX = (clipX * inverseW * 0.5F + 0.5F) * WIDTH
            val screenY = (clipY * inverseW * 0.5F + 0.5F) * HEIGHT
            val depth = (matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14]) * inverseW

            nearest = Math.max(nearest, depth)
            left = Math.min(left, screenX)
            bottom = Math.min(bottom, screenY)
            right = Math.max(right, screenX)
            top = Math.max(top, screenY)
        }

        if (!ahead || outside != 0)
            return false

        if (crossing) {
            for (corner in 0 until 8) {
                var axis = 1
                while (axis < 8) {
                    if ((corner and axis) != 0)
                        { axis = axis shl 1; continue }

                    val start = corner * 3
                    val end = (corner or axis) * 3
                    val from = CLIP_CORNERS[start + 2]
                    val to = CLIP_CORNERS[end + 2]

                    if (from <= CLIP_NEAR == to <= CLIP_NEAR)
                        { axis = axis shl 1; continue }

                    val along = (CLIP_NEAR - from) / (to - from)
                    val screenX = ((CLIP_CORNERS[start] + (CLIP_CORNERS[end] - CLIP_CORNERS[start]) * along) / CLIP_NEAR * 0.5F + 0.5F) * WIDTH
                    val screenY = ((CLIP_CORNERS[start + 1] + (CLIP_CORNERS[end + 1] - CLIP_CORNERS[start + 1]) * along) / CLIP_NEAR * 0.5F + 0.5F) * HEIGHT

                    left = Math.min(left, screenX)
                    bottom = Math.min(bottom, screenY)
                    right = Math.max(right, screenX)
                    top = Math.max(top, screenY)
                    axis = axis shl 1
                }
            }

            if (left > right) {
                left = 0.0F
                bottom = 0.0F
                right = WIDTH.toFloat()
                top = HEIGHT.toFloat()
            }

            nearest = Float.POSITIVE_INFINITY
            left = Math.max(left, 0.0F)
            bottom = Math.max(bottom, 0.0F)
        }

        val depths = OcclusionDepth.latestDepth()
        val highest = nearest * (1.0F + DEPTH_RELATIVE) + DEPTH_ABSOLUTE
        val pixelMinX = Math.max((left - SCREEN_MARGIN).toInt() - 1, 0)
        val pixelMinY = Math.max((bottom - SCREEN_MARGIN).toInt() - 1, 0)
        val pixelMaxX = Math.min((right + SCREEN_MARGIN).toInt(), WIDTH - 1)
        val pixelMaxY = Math.min((top + SCREEN_MARGIN).toInt(), HEIGHT - 1)
        var cleared = false

        if (merged != null) {
            for (y in pixelMinY / CARVE_TILE..pixelMaxY / CARVE_TILE) {
                for (x in pixelMinX / CARVE_TILE..pixelMaxX / CARVE_TILE)
                    merged[y * CARVE_COLUMNS + x] = Math.max(merged[y * CARVE_COLUMNS + x], highest)
            }

            return false
        }

        for (y in pixelMinY..pixelMaxY) {
            for (x in pixelMinX..pixelMaxX) {
                val index = y * WIDTH + x
                val depth = depths[index]

                if (depth > 0.0F && depth <= highest) {
                    depths[index] = 0.0F
                    cleared = true
                }
            }
        }

        if (crossing && rebuilt && cleared)
            OcclusionDepth.requestCapture()

        return cleared
    }

    @JvmStatic private fun stopCulling() {
        showAll()
        REGIONS.clear()
        TESTED_REGIONS.clear()
        OcclusionDepth.reset()
        testedVersion = 0L
        excludedVersion = 0L
        retestPending = false
        captureBackoff = 1
        UNTESTED_REGIONS.clear()
        UNTESTED_SECTIONS.clear()
        yieldAverage = -1.0F
    }

    @JvmStatic private fun trackYield() {
        if (!CAN_BACK_OFF || testedCount < YIELD_SAMPLES)
            return

        val yield = hiddenCount.toFloat() / testedCount

        yieldAverage = if (yieldAverage < 0.0F) yield else yieldAverage + (yield - yieldAverage) * YIELD_WEIGHT

        if (yield >= HIGH_YIELD)
            captureBackoff = 1
        else if (yieldAverage <= LOW_YIELD)
            captureBackoff = Math.min(captureBackoff shl 1, MAX_BACKOFF)
        else
            captureBackoff = Math.max(captureBackoff shr 1, 1)
    }

    @JvmStatic private fun showAll() {
        for (region in CULLED_REGIONS)
            clearHidden(region)

        CULLED_REGIONS.clear()
        culling = false
    }

    @JvmStatic private fun isBeyond(x: Double, y: Double, z: Double, originX: Double, originY: Double, originZ: Double, limit: Double): Boolean {
        val moveX = x - originX
        val moveY = y - originY
        val moveZ = z - originZ

        return moveX * moveX + moveY * moveY + moveZ * moveZ > limit * limit
    }

    @JvmStatic private fun collectSections(lists: ChunkRenderListIterable) {
        REGIONS.clear()
        sectionsChanged = false

        for (list in iterable(lists)) {
            val region = list.region
            val occlusion = region.uncheckedCast<RegionOcclusion>()

            REGIONS.add(region)

            if (!sectionsChanged && (occlusion.`polydium$getTestedGeneration`() != testGeneration || !Arrays.equals(list.uncheckedCast<MixinOcclusionListAccessor>().`polydium$sectionsWithGeometryMap`(), occlusion.`polydium$getTestedSections`())))
                sectionsChanged = true
        }

        if (REGIONS.size != TESTED_REGIONS.size)
            sectionsChanged = true
    }

    @JvmStatic private fun releaseAbsentRegions() {
        for (region in TESTED_REGIONS) {
            if (!REGIONS.contains(region))
                region.uncheckedCast<RegionOcclusion>().`polydium$setTestedGeneration`(-1)
        }

        val iterator = CULLED_REGIONS.iterator()

        while (iterator.hasNext()) {
            val region = iterator.next()

            if (REGIONS.contains(region))
                continue

            clearHidden(region)
            iterator.remove()
        }
    }

    @JvmStatic private fun clearHidden(region: RenderRegion) {
        Arrays.fill(region.uncheckedCast<RegionOcclusion>().`polydium$getHiddenSections`(), 0L)
        region.uncheckedCast<RegionOcclusion>().`polydium$setTestedGeneration`(-1)
        region.uncheckedCast<RegionOcclusion>().`polydium$clearBatches`()
    }

    @JvmStatic private fun isUnchanged(cameraX: Double, cameraY: Double, cameraZ: Double): Boolean {
        if (!culling || sectionsChanged || isBeyond(cameraX, cameraY, cameraZ, testedX, testedY, testedZ, eyeTolerance))
            return false

        if (retestPending)
            return false

        if (OcclusionDepth.latestVersion() == testedVersion)
            return true

        val identical = OcclusionDepth.latestX() == sourceX && OcclusionDepth.latestY() == sourceY && OcclusionDepth.latestZ() == sourceZ && Arrays.equals(OcclusionDepth.latestMatrix(), TESTED_MATRIX) && Arrays.equals(OcclusionDepth.latestDepth(), TESTED_DEPTH)

        if (identical) {
            testedVersion = OcclusionDepth.latestVersion()
            testedSequence = OcclusionDepth.latestSequence()

            retestUntested()
            trackYield()
        }

        return identical
    }

    @JvmStatic private fun remember(cameraX: Double, cameraY: Double, cameraZ: Double) {
        testedVersion = OcclusionDepth.latestVersion()
        testedSequence = OcclusionDepth.latestSequence()
        sourceX = OcclusionDepth.latestX()
        sourceY = OcclusionDepth.latestY()
        sourceZ = OcclusionDepth.latestZ()
        testedX = cameraX
        testedY = cameraY
        testedZ = cameraZ

        System.arraycopy(OcclusionDepth.latestMatrix(), 0, TESTED_MATRIX, 0, TESTED_MATRIX.size)
        System.arraycopy(OcclusionDepth.latestDepth(), 0, TESTED_DEPTH, 0, TESTED_DEPTH.size)
        Arrays.fill(CORNER_SIZES, 0)
    }

    @JvmStatic private fun isPyramidCurrent(cameraX: Double, cameraY: Double, cameraZ: Double): Boolean = culling && !retestPending && OcclusionDepth.latestVersion() == testedVersion && !isBeyond(cameraX, cameraY, cameraZ, testedX, testedY, testedZ, eyeTolerance)

    @JvmStatic private fun retestUntested() {
        val count = UNTESTED_SECTIONS.size

        for (index in 0 until count) {
            val region = UNTESTED_REGIONS[index]
            val section = UNTESTED_SECTIONS.getInt(index)

            if (!REGIONS.contains(region))
                continue

            val occlusion = region.uncheckedCast<RegionOcclusion>()
            val hidden = occlusion.`polydium$getHiddenSections`()
            val bit = 1L shl section

            if ((occlusion.`polydium$getTestedSections`()[section ushr 6] and bit) == 0L || (hidden[section ushr 6] and bit) != 0L || !isOccluded(region, section, false))
                continue

            hidden[section ushr 6] = hidden[section ushr 6] or bit
            hiddenCount++
            occlusion.`polydium$setHiddenAfter`(OcclusionDepth.captureCount())
            occlusion.`polydium$clearBatches`()
            CULLED_REGIONS.add(region)
        }

        UNTESTED_REGIONS.removeElements(0, count)
        UNTESTED_SECTIONS.removeElements(0, count)
    }

    @JvmStatic private fun testSections(lists: ChunkRenderListIterable, incremental: Boolean) {
        testedCount = 0
        hiddenCount = 0

        if (!incremental) {
            UNTESTED_REGIONS.clear()
            UNTESTED_SECTIONS.clear()
        }

        for (list in iterable(lists)) {
            val occlusion = list.region.uncheckedCast<RegionOcclusion>()
            val listed = list.uncheckedCast<MixinOcclusionListAccessor>().`polydium$sectionsWithGeometryMap`()
            val known = incremental && occlusion.`polydium$getTestedGeneration`() == testGeneration

            if (!known || !Arrays.equals(listed, occlusion.`polydium$getTestedSections`()))
                testRegion(list, listed, known)

            testedCount += bitCount(listed)
            hiddenCount += bitCount(occlusion.`polydium$getHiddenSections`())
        }
    }

    @JvmStatic private fun testRegion(list: ChunkRenderList, listed: LongArray, known: Boolean) {
        val region = list.region
        val occlusion = region.uncheckedCast<RegionOcclusion>()
        val tested = occlusion.`polydium$getTestedSections`()
        val current = occlusion.`polydium$getHiddenSections`()

        for (word in 0 until MASK_WORDS) {
            KEPT[word] = if (known) listed[word] and tested[word] else 0L
            HIDDEN[word] = current[word] and KEPT[word]
        }

        val sections = list.sectionsWithGeometryIterator(false)
        val regionOccluded = isUnionOccluded(region, listed)

        System.arraycopy(listed, 0, tested, 0, MASK_WORDS)
        occlusion.`polydium$setTestedGeneration`(testGeneration)

        if (sections != null) {
            while (sections.hasNext()) {
                val section = sections.nextByteAsInt()

                if (((KEPT[section ushr 6] ushr section) and 1L) == 0L && isOccluded(region, section, regionOccluded))
                    HIDDEN[section ushr 6] = HIDDEN[section ushr 6] or (1L shl section)
            }
        }

        if (Arrays.equals(current, HIDDEN))
            return

        if (((((HIDDEN[0] and current[0].inv()) or (HIDDEN[1] and current[1].inv())) or (HIDDEN[2] and current[2].inv())) or (HIDDEN[3] and current[3].inv())) != 0L)
            occlusion.`polydium$setHiddenAfter`(OcclusionDepth.captureCount())

        System.arraycopy(HIDDEN, 0, current, 0, MASK_WORDS)
        occlusion.`polydium$clearBatches`()

        if ((((HIDDEN[0] or HIDDEN[1]) or HIDDEN[2]) or HIDDEN[3]) == 0L)
            CULLED_REGIONS.remove(region)
        else
            CULLED_REGIONS.add(region)
    }

    @JvmStatic private fun bitCount(mask: LongArray): Int = java.lang.Long.bitCount(mask[0]) + java.lang.Long.bitCount(mask[1]) + java.lang.Long.bitCount(mask[2]) + java.lang.Long.bitCount(mask[3])

    @JvmStatic private fun isOccluded(region: RenderRegion, section: Int, regionOccluded: Boolean): Boolean {
        val changedAt = region.uncheckedCast<RegionOcclusion>().`polydium$getChangedAt`()[section]

        if (changedAt >= testedSequence) {
            UNTESTED_REGIONS.add(region)
            UNTESTED_SECTIONS.add(section)
            return false
        }

        if (regionOccluded)
            return true

        val originX = SectionPos.sectionToBlockCoord(region.chunkX + LocalSectionIndex.unpackX(section)) - testedX
        val originY = SectionPos.sectionToBlockCoord(region.chunkY + LocalSectionIndex.unpackY(section)) - testedY
        val originZ = SectionPos.sectionToBlockCoord(region.chunkZ + LocalSectionIndex.unpackZ(section)) - testedZ

        var bounds = region.uncheckedCast<RegionOcclusion>().`polydium$getSectionBounds`()[section].toInt()

        if (bounds == 0)
            bounds = SectionBounds.FULL

        return isBoxOccluded(originX.toFloat(), originY.toFloat(), originZ.toFloat(), bounds)
    }

    @JvmStatic private fun isUnionOccluded(region: RenderRegion, listed: LongArray): Boolean {
        val occlusion = region.uncheckedCast<RegionOcclusion>()
        val changedAt = occlusion.`polydium$getChangedAt`()
        val allBounds = occlusion.`polydium$getSectionBounds`()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var count = 0

        for (word in 0 until MASK_WORDS) {
            var bits = listed[word] and KEPT[word].inv()
            while (bits != 0L) {
                val section = (word shl 6) or java.lang.Long.numberOfTrailingZeros(bits)

                if (changedAt[section] >= testedSequence)
                    { bits = bits and (bits - 1L); continue }

                var bounds = allBounds[section].toInt()

                if (bounds == 0)
                    bounds = SectionBounds.FULL

                val originX = (SectionPos.sectionToBlockCoord(region.chunkX + LocalSectionIndex.unpackX(section)) - testedX).toFloat()
                val originY = (SectionPos.sectionToBlockCoord(region.chunkY + LocalSectionIndex.unpackY(section)) - testedY).toFloat()
                val originZ = (SectionPos.sectionToBlockCoord(region.chunkZ + LocalSectionIndex.unpackZ(section)) - testedZ).toFloat()

                minX = Math.min(minX, originX + SectionBounds.min(bounds, 0))
                minY = Math.min(minY, originY + SectionBounds.min(bounds, 1))
                minZ = Math.min(minZ, originZ + SectionBounds.min(bounds, 2))
                maxX = Math.max(maxX, originX + SectionBounds.max(bounds, 0))
                maxY = Math.max(maxY, originY + SectionBounds.max(bounds, 1))
                maxZ = Math.max(maxZ, originZ + SectionBounds.max(bounds, 2))
                count++
                bits = bits and (bits - 1L)
            }
        }

        return count > 1 && isAabbOccluded(minX, minY, minZ, maxX, maxY, maxZ)
    }

    @JvmStatic private fun isAabbOccluded(minX: Float, minY: Float, minZ: Float, maxX: Float, maxY: Float, maxZ: Float): Boolean {
        val matrix = TESTED_MATRIX
        var nearest = Float.NEGATIVE_INFINITY
        var left = Float.POSITIVE_INFINITY
        var bottom = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var top = Float.NEGATIVE_INFINITY

        for (corner in 0 until 8) {
            val x = if ((corner and 1) == 0) minX else maxX
            val y = if ((corner and 2) == 0) minY else maxY
            val z = if ((corner and 4) == 0) minZ else maxZ
            val w = matrix[3] * x + matrix[7] * y + matrix[11] * z + matrix[15]

            if (w <= NEAR)
                return false

            val inverseW = 1.0F / w
            val screenX = ((matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12]) * inverseW * 0.5F + 0.5F) * WIDTH
            val screenY = ((matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13]) * inverseW * 0.5F + 0.5F) * HEIGHT

            nearest = Math.max(nearest, (matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14]) * inverseW)
            left = Math.min(left, screenX)
            bottom = Math.min(bottom, screenY)
            right = Math.max(right, screenX)
            top = Math.max(top, screenY)
        }

        return isRectOccluded(nearest, left, bottom, right, top)
    }

    @JvmStatic private fun placeCorners(bounds: Int): Int {
        var sizes = 1 shl (SIZE_BITS * 3)

        for (axis in 0 until 3)
            sizes = sizes or ((SectionBounds.max(bounds, axis) - SectionBounds.min(bounds, axis)) shl (axis * SIZE_BITS))

        val slot = HashCommon.mix(sizes) and (CORNER_SLOTS - 1)
        val start = slot * CORNER_FLOATS

        if (CORNER_SIZES[slot] == sizes)
            return start

        CORNER_SIZES[slot] = sizes

        for (axis in 0 until 3) {
            val size = SectionBounds.max(bounds, axis) - SectionBounds.min(bounds, axis)
            val count = 1 shl axis

            for (corner in 0 until count) {
                for (row in 0 until 4)
                    CORNER_OFFSETS[start + (corner + count) * 4 + row] = CORNER_OFFSETS[start + corner * 4 + row] + TESTED_MATRIX[axis * 4 + row] * size
            }
        }

        return start
    }

    @JvmStatic private fun isBoxOccluded(initialOriginX: Float, initialOriginY: Float, initialOriginZ: Float, bounds: Int): Boolean {
        var originX = initialOriginX
        var originY = initialOriginY
        var originZ = initialOriginZ
        originX += SectionBounds.min(bounds, 0)
        originY += SectionBounds.min(bounds, 1)
        originZ += SectionBounds.min(bounds, 2)

        val start = placeCorners(bounds)
        val matrix = TESTED_MATRIX
        val baseX = matrix[0] * originX + matrix[4] * originY + matrix[8] * originZ + matrix[12]
        val baseY = matrix[1] * originX + matrix[5] * originY + matrix[9] * originZ + matrix[13]
        val baseZ = matrix[2] * originX + matrix[6] * originY + matrix[10] * originZ + matrix[14]
        val baseW = matrix[3] * originX + matrix[7] * originY + matrix[11] * originZ + matrix[15]
        var nearest = Float.NEGATIVE_INFINITY
        var left = Float.POSITIVE_INFINITY
        var bottom = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var top = Float.NEGATIVE_INFINITY

        var offset = start
        while (offset < start + CORNER_FLOATS) {
            val w = baseW + CORNER_OFFSETS[offset + 3]

            if (w <= NEAR)
                return false

            val inverseW = 1.0F / w
            val screenX = ((baseX + CORNER_OFFSETS[offset]) * inverseW * 0.5F + 0.5F) * WIDTH
            val screenY = ((baseY + CORNER_OFFSETS[offset + 1]) * inverseW * 0.5F + 0.5F) * HEIGHT

            nearest = Math.max(nearest, (baseZ + CORNER_OFFSETS[offset + 2]) * inverseW)
            left = Math.min(left, screenX)
            bottom = Math.min(bottom, screenY)
            right = Math.max(right, screenX)
            top = Math.max(top, screenY)
            offset += 4
        }

        return isRectOccluded(nearest, left, bottom, right, top)
    }

    @JvmStatic private fun isRectOccluded(nearest: Float, left: Float, bottom: Float, right: Float, top: Float): Boolean {
        if (left - SCREEN_MARGIN < 0.0F || bottom - SCREEN_MARGIN < 0.0F || right + SCREEN_MARGIN >= WIDTH || top + SCREEN_MARGIN >= HEIGHT)
            return false

        val pixelMinX = Math.max((left - SCREEN_MARGIN).toInt(), 0)
        val pixelMinY = Math.max((bottom - SCREEN_MARGIN).toInt(), 0)
        val pixelMaxX = Math.min((right + SCREEN_MARGIN).toInt(), WIDTH - 1)
        val pixelMaxY = Math.min((top + SCREEN_MARGIN).toInt(), HEIGHT - 1)
        var level = 0

        while ((pixelMaxX shr level) - (pixelMinX shr level) >= LEVEL_SPAN || (pixelMaxY shr level) - (pixelMinY shr level) >= LEVEL_SPAN)
            level++

        val depths = PYRAMID[level]
        val levelWidth = LEVEL_WIDTHS[level]
        val threshold = nearest * (1.0F + DEPTH_RELATIVE) + DEPTH_ABSOLUTE

        for (y in (pixelMinY shr level)..(pixelMaxY shr level)) {
            for (x in (pixelMinX shr level)..(pixelMaxX shr level)) {
                if (depths[y * levelWidth + x] <= threshold)
                    return false
            }
        }

        return true
    }

    @JvmStatic private fun ndcColumns(): FloatArray {
        val columns = FloatArray(WIDTH)

        for (x in 0 until WIDTH)
            columns[x] = (x + 0.5F) / WIDTH * 2.0F - 1.0F

        return columns
    }

    // band 0 writes straight to its target, so it has no buffer of its own
    @JvmStatic private fun bandDepths(): Array<FloatArray> = Array(REPROJECT_BANDS) { band -> FloatArray(if (band == 0) 0 else WIDTH * HEIGHT) }

    @JvmStatic private fun reproject() {
        val target = PYRAMID[0]
        val moveX = (testedX - sourceX).toFloat()
        val moveY = (testedY - sourceY).toFloat()
        val moveZ = (testedZ - sourceZ).toFloat()
        val matrix = TESTED_MATRIX

        INVERSE.set(matrix).invert()
        reprojectInverseX = INVERSE.m03()
        reprojectInverseY = INVERSE.m13()
        reprojectInverseZ = INVERSE.m23()
        reprojectInverseW = INVERSE.m33()

        if (moveX == 0.0F && moveY == 0.0F && moveZ == 0.0F) {
            System.arraycopy(TESTED_DEPTH, 0, target, 0, TESTED_DEPTH.size)
            eyeTolerance = Math.min(EYE_TOLERANCE, nearestUnmoved() * NEAR_TOLERANCE)

            return
        }

        val shiftX = matrix[0] * moveX + matrix[4] * moveY + matrix[8] * moveZ
        val shiftY = matrix[1] * moveX + matrix[5] * moveY + matrix[9] * moveZ
        val shiftZ = matrix[2] * moveX + matrix[6] * moveY + matrix[10] * moveZ
        val shiftW = matrix[3] * moveX + matrix[7] * moveY + matrix[11] * moveZ

        reprojectShiftX = shiftX
        reprojectShiftY = shiftY
        reprojectShiftZ = shiftZ
        reprojectShiftW = shiftW

        if (REPROJECT_BANDS == 1)
            reprojectBand(0)
        else
            reprojectClaimed()

        var nearest = Float.POSITIVE_INFINITY

        for (bandNearest in BAND_NEAREST)
            nearest = Math.min(nearest, bandNearest)

        eyeTolerance = Math.min(EYE_TOLERANCE, nearest * NEAR_TOLERANCE)

        for (band in 1 until REPROJECT_BANDS)
            mergeBand(target, BAND_DEPTH[band], BAND_FROM[band] * WIDTH, BAND_TO[band] * WIDTH)

        for (index in target.indices) {
            if (target[index] == Float.POSITIVE_INFINITY)
                target[index] = 0.0F
        }
    }

    // kept this plain so the JIT vectorizes it
    @JvmStatic private fun mergeBand(target: FloatArray, band: FloatArray, from: Int, to: Int) {
        for (index in from until to)
            target[index] = Math.min(target[index], band[index])
    }

    @JvmStatic private fun reprojectClaimed() {
        DONE_BANDS.set(0)
        NEXT_BAND.set(0)

        repeat(REPROJECT_BANDS - 1 - QUEUED_HELPERS.get()) {
            QUEUED_HELPERS.incrementAndGet()
            ForkJoinPool.commonPool().execute(CLAIM_BANDS)
        }

        claimBands()

        while (DONE_BANDS.get() < REPROJECT_BANDS)
            Thread.onSpinWait()
    }

    @JvmStatic private fun claimBands() {
        var band: Int

        while ((NEXT_BAND.getAndIncrement().also { band = it }) < REPROJECT_BANDS) {
            try {
                reprojectBand(band)
            } finally {
                DONE_BANDS.incrementAndGet()
            }
        }
    }

    @JvmStatic private fun reprojectBand(band: Int) {
        val target = if (band == 0) PYRAMID[0] else BAND_DEPTH[band]
        val shiftX = reprojectShiftX
        val shiftY = reprojectShiftY
        val shiftZ = reprojectShiftZ
        val shiftW = reprojectShiftW
        val inverseX = reprojectInverseX
        val inverseY = reprojectInverseY
        val inverseZ = reprojectInverseZ
        val inverseW = reprojectInverseW

        val firstRow = band * HEIGHT / REPROJECT_BANDS
        val endRow = (band + 1) * HEIGHT / REPROJECT_BANDS

        var nearest = Float.POSITIVE_INFINITY
        var from = firstRow
        var to = endRow

        if (band == 0)
            Arrays.fill(target, Float.POSITIVE_INFINITY)
        else
            Arrays.fill(target, BAND_FROM[band] * WIDTH, BAND_TO[band] * WIDTH, Float.POSITIVE_INFINITY)

        for (y in firstRow until endRow) {
            val ndcY = (y + 0.5F) / HEIGHT * 2.0F - 1.0F
            val rowScale = inverseY * ndcY + inverseW
            val row = y * WIDTH

            for (x in 0 until WIDTH) {
                val index = row + x
                val depth = TESTED_DEPTH[index]

                if (depth <= 0.0F) {
                    target[index] = 0.0F

                    continue
                }

                val ndcX = NDC_X[x]
                val scale = inverseX * ndcX + rowScale + inverseZ * depth

                if (scale <= 0.0F)
                    continue

                val divisor = 1.0F - shiftW * scale

                if (divisor <= NEAR * scale)
                    continue

                val inverseDivisor = 1.0F / divisor
                val left = ((ndcX - shiftX * scale) * inverseDivisor * 0.5F + 0.5F) * WIDTH - 0.5F
                val bottom = ((ndcY - shiftY * scale) * inverseDivisor * 0.5F + 0.5F) * HEIGHT - 0.5F

                if (!(left > -1.0F && left < WIDTH && bottom > -1.0F && bottom < HEIGHT))
                    continue

                nearest = Math.min(nearest, divisor / scale)

                val moved = (depth - shiftZ * scale) * inverseDivisor
                val floorX = if (left >= 0.0F) left.toInt() else -1
                val floorY = if (bottom >= 0.0F) bottom.toInt() else -1
                val minX = Math.max(floorX, 0)
                val minY = Math.max(floorY, 0)
                val maxX = Math.min(if (floorX.toFloat() == left) floorX else floorX + 1, WIDTH - 1)
                val maxY = Math.min(if (floorY.toFloat() == bottom) floorY else floorY + 1, HEIGHT - 1)

                from = Math.min(from, minY)
                to = Math.max(to, maxY + 1)

                for (targetY in minY..maxY) {
                    for (targetX in minX..maxX)
                        target[targetY * WIDTH + targetX] = Math.min(target[targetY * WIDTH + targetX], moved)
                }
            }
        }

        BAND_NEAREST[band] = nearest
        BAND_FROM[band] = from
        BAND_TO[band] = to
    }

    @JvmStatic private fun nearestUnmoved(): Float {
        var nearest = Float.POSITIVE_INFINITY

        for (y in 0 until HEIGHT) {
            val rowScale = reprojectInverseY * ((y + 0.5F) / HEIGHT * 2.0F - 1.0F) + reprojectInverseW

            for (x in 0 until WIDTH) {
                val depth = TESTED_DEPTH[y * WIDTH + x]

                if (depth <= 0.0F)
                    continue

                val scale = reprojectInverseX * NDC_X[x] + rowScale + reprojectInverseZ * depth

                if (scale > 0.0F)
                    nearest = Math.min(nearest, 1.0F / scale)
            }
        }

        return nearest
    }

    @JvmStatic private fun buildPyramid() {
        reproject()

        var width = WIDTH
        var height = HEIGHT

        for (level in 1 until PYRAMID.size) {
            val source = PYRAMID[level - 1]
            val target = PYRAMID[level]
            val targetWidth = (width + 1) shr 1
            val targetHeight = (height + 1) shr 1

            for (y in 0 until targetHeight) {
                val sourceY0 = y shl 1
                val sourceY1 = Math.min(sourceY0 + 1, height - 1)

                for (x in 0 until targetWidth) {
                    val sourceX0 = x shl 1
                    val sourceX1 = Math.min(sourceX0 + 1, width - 1)

                    target[y * targetWidth + x] = Math.min(Math.min(source[sourceY0 * width + sourceX0], source[sourceY0 * width + sourceX1]), Math.min(source[sourceY1 * width + sourceX0], source[sourceY1 * width + sourceX1]))
                }
            }

            width = targetWidth
            height = targetHeight
        }
    }

    @JvmStatic private fun iterable(lists: ChunkRenderListIterable): Iterable<ChunkRenderList> = Iterable { lists.iterator(false) }

    @JvmStatic private fun levelWidths(): IntArray {
        val widths = IntArray(PYRAMID.size)
        var width = WIDTH

        for (level in widths.indices) {
            widths[level] = width
            width = (width + 1) shr 1
        }

        return widths
    }

    @JvmStatic private fun createPyramid(): Array<FloatArray> {
        var levels = 1
        var width = WIDTH
        var height = HEIGHT

        while (width > 1 || height > 1) {
            width = (width + 1) shr 1
            height = (height + 1) shr 1
            levels++
        }

        width = WIDTH
        height = HEIGHT

        return Array(levels) {
            val depths = FloatArray(width * height)
            width = (width + 1) shr 1
            height = (height + 1) shr 1
            depths
        }
    }
}
//?}
