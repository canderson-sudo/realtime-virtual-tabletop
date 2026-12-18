import type { SceneView } from '../types.ts'

/**
 * Where a token's centre should land so it sits neatly in the squares.
 * Size 1 (odd) lands in the middle of a square; size 2 (even) lands on a corner.
 */
export function snap(value: number, size: number, gridSize: number, offset: number) {
  const half = (size * gridSize) / 2
  const leftEdge = Math.round((value - half - offset) / gridSize) * gridSize + offset
  return leftEdge + half
}

/** Distance in squares, D&D 5e style: a diagonal step counts as 1 square. */
export function squaresBetween(scene: SceneView, a: [number, number], b: [number, number]) {
  const dx = Math.abs(b[0] - a[0]) / scene.gridSize
  const dy = Math.abs(b[1] - a[1]) / scene.gridSize
  return Math.round(Math.max(dx, dy))
}
