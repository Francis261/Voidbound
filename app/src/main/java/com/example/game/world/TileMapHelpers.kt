package com.example.game.world

import com.example.game.model.TileType
import com.example.game.model.WallSegment
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Extracts merged occlusion line segments from blocking tiles (WALL and PILLAR)
 * so the 2D raycast lighting engine has minimal edges to test per frame.
 */
object TileMapHelpers {

    fun buildOcclusionSegments(tiles: IntArray, width: Int, height: Int, tileSize: Float): List<WallSegment> {
        val segments = ArrayList<WallSegment>(512)

        fun blocks(tx: Int, ty: Int): Boolean {
            if (tx < 0 || ty < 0 || tx >= width || ty >= height) return true
            return TileType.blocksLight(tiles[ty * width + tx])
        }

        // Merge horizontal exposed top & bottom edges
        for (y in 0 until height) {
            var topStart = -1
            var bottomStart = -1
            for (x in 0..width) {
                val solid = x < width && blocks(x, y)
                val needTop = solid && !blocks(x, y - 1)
                val needBottom = solid && !blocks(x, y + 1)

                if (needTop && topStart == -1) {
                    topStart = x
                } else if (!needTop && topStart != -1) {
                    val py = y * tileSize
                    segments.add(WallSegment(topStart * tileSize, py, x * tileSize, py))
                    topStart = -1
                }

                if (needBottom && bottomStart == -1) {
                    bottomStart = x
                } else if (!needBottom && bottomStart != -1) {
                    val py = (y + 1) * tileSize
                    segments.add(WallSegment(bottomStart * tileSize, py, x * tileSize, py))
                    bottomStart = -1
                }
            }
        }

        // Merge vertical exposed left & right edges
        for (x in 0 until width) {
            var leftStart = -1
            var rightStart = -1
            for (y in 0..height) {
                val solid = y < height && blocks(x, y)
                val needLeft = solid && !blocks(x - 1, y)
                val needRight = solid && !blocks(x + 1, y)

                if (needLeft && leftStart == -1) {
                    leftStart = y
                } else if (!needLeft && leftStart != -1) {
                    val px = x * tileSize
                    segments.add(WallSegment(px, leftStart * tileSize, px, y * tileSize))
                    leftStart = -1
                }

                if (needRight && rightStart == -1) {
                    rightStart = y
                } else if (!needRight && rightStart != -1) {
                    val px = (x + 1) * tileSize
                    segments.add(WallSegment(px, rightStart * tileSize, px, y * tileSize))
                    rightStart = -1
                }
            }
        }

        return segments
    }

    fun countWalkableTiles(tiles: IntArray): Int {
        var count = 0
        for (tile in tiles) {
            if (!TileType.isSolid(tile)) count++
        }
        return count.coerceAtLeast(1)
    }

    /**
     * Resolves a circle entity against solid tile AABBs smoothly so the player/enemies slide cleanly along walls.
     */
    fun resolveCircleCollision(
        tiles: IntArray,
        width: Int,
        height: Int,
        tileSize: Float,
        x: Float,
        y: Float,
        radius: Float,
        outPos: FloatArray,
    ) {
        var px = x.coerceIn(tileSize + radius, (width - 1) * tileSize - radius)
        var py = y.coerceIn(tileSize + radius, (height - 1) * tileSize - radius)

        val minTx = floor((px - radius) / tileSize).toInt().coerceAtLeast(0)
        val maxTx = ceil((px + radius) / tileSize).toInt().coerceAtMost(width - 1)
        val minTy = floor((py - radius) / tileSize).toInt().coerceAtLeast(0)
        val maxTy = ceil((py + radius) / tileSize).toInt().coerceAtMost(height - 1)

        val rSq = radius * radius
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                if (!TileType.isSolid(tiles[ty * width + tx])) continue
                val rx1 = tx * tileSize
                val ry1 = ty * tileSize
                val rx2 = rx1 + tileSize
                val ry2 = ry1 + tileSize

                val closestX = px.coerceIn(rx1, rx2)
                val closestY = py.coerceIn(ry1, ry2)
                val dx = px - closestX
                val dy = py - closestY
                val distSq = dx * dx + dy * dy
                if (distSq < rSq) {
                    if (distSq > 0.0001f) {
                        val dist = kotlin.math.sqrt(distSq)
                        val push = radius - dist
                        px += (dx / dist) * push
                        py += (dy / dist) * push
                    } else {
                        // Inside tile center fallback
                        val left = px - rx1
                        val right = rx2 - px
                        val top = py - ry1
                        val bottom = ry2 - py
                        val minPen = minOf(left, right, top, bottom)
                        when (minPen) {
                            left -> px = rx1 - radius
                            right -> px = rx2 + radius
                            top -> py = ry1 - radius
                            else -> py = ry2 + radius
                        }
                    }
                }
            }
        }
        outPos[0] = px
        outPos[1] = py
    }

    /**
     * Checks line-of-sight between two world points against light-blocking tiles.
     */
    fun hasLineOfSight(
        tiles: IntArray,
        width: Int,
        height: Int,
        tileSize: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val dist = kotlin.math.hypot(dx, dy)
        if (dist < 1f) return true
        val step = tileSize * 0.25f
        val steps = (dist / step).toInt().coerceAtLeast(1)
        val sx = dx / steps
        val sy = dy / steps
        var cx = x1
        var cy = y1
        for (i in 1 until steps) {
            cx += sx
            cy += sy
            val tx = (cx / tileSize).toInt()
            val ty = (cy / tileSize).toInt()
            if (tx < 0 || ty < 0 || tx >= width || ty >= height) return false
            if (TileType.blocksLight(tiles[ty * width + tx])) return false
        }
        return true
    }
}
