import { useRef } from 'react'
import { useFrame } from '@react-three/fiber'
import { Html } from '@react-three/drei'
import type * as THREE from 'three'
import type { PingShown } from '../useTable.ts'
import type { SceneView } from '../types.ts'

/** A ring that grows and fades where someone pinged. */
export function PingRing({ ping, scene }: { ping: PingShown; scene: SceneView }) {
  const ring = useRef<THREE.Mesh>(null)
  const born = useRef(performance.now())

  // runs every frame (about 60 times a second)
  useFrame(() => {
    const age = (performance.now() - born.current) / 2000 // 0 → 1 over two seconds
    if (!ring.current) return
    ring.current.scale.setScalar(0.3 + age * 1.2)
    ;(ring.current.material as THREE.MeshBasicMaterial).opacity = 1 - age
  })

  const radius = scene.gridSize
  return (
    <group position={[ping.x, 8, ping.y]}>
      <mesh ref={ring} rotation-x={-Math.PI / 2}>
        <ringGeometry args={[radius * 0.8, radius, 48]} />
        <meshBasicMaterial color="#ffd43b" transparent />
      </mesh>
      <Html center position={[0, 0, -radius * 1.3]} style={{ pointerEvents: 'none' }}>
        <div className="map-label">{ping.name}</div>
      </Html>
    </group>
  )
}
