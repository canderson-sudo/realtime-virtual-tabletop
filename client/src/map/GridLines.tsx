import { useMemo } from 'react'
import type { SceneView } from '../types.ts'

/** The square grid, drawn as one batch of thin lines just above the map. */
export function GridLines({ scene }: { scene: SceneView }) {
  const points = useMemo(() => {
    const { width, height, gridSize, gridOffsetX, gridOffsetY } = scene
    const out: number[] = []
    // first line at or after the left/top edge, then one every gridSize pixels
    const startX = ((gridOffsetX % gridSize) + gridSize) % gridSize
    for (let x = startX; x <= width; x += gridSize) out.push(x, 1, 0, x, 1, height)
    const startY = ((gridOffsetY % gridSize) + gridSize) % gridSize
    for (let y = startY; y <= height; y += gridSize) out.push(0, 1, y, width, 1, y)
    return new Float32Array(out)
  }, [scene])

  return (
    <lineSegments key={points.length}>
      <bufferGeometry>
        <bufferAttribute attach="attributes-position" args={[points, 3]} />
      </bufferGeometry>
      <lineBasicMaterial color="#000000" transparent opacity={0.35} />
    </lineSegments>
  )
}
