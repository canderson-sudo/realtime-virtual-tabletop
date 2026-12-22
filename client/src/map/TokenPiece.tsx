import { Suspense, useState } from 'react'
import { useThree, type ThreeEvent } from '@react-three/fiber'
import { Html, useTexture } from '@react-three/drei'
import * as THREE from 'three'
import type { SceneView, TokenView } from '../types.ts'
import type { Controls, Tool } from './MapView.tsx'
import { snap } from './grid.ts'

const GROUND = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0) // the flat y = 0 floor

type Props = {
  token: TokenView
  scene: SceneView
  tool: Tool
  canMove: boolean
  selected: boolean
  onSelect: (id: number) => void
  onMove: (id: number, x: number, y: number) => void
}

/** Hit points as a 0-100 percentage; 0 max means "doesn't track HP". */
function hpPercent(t: TokenView) {
  return t.hpMax > 0 ? Math.max(0, Math.min(100, Math.round((t.hpCurrent / t.hpMax) * 100))) : 0
}

/** Green above half, yellow above a quarter, red below that. */
function hpColor(t: TokenView) {
  const p = hpPercent(t)
  return p > 50 ? '#40c057' : p > 25 ? '#ffd43b' : '#e03131'
}

export function TokenPiece({ token, scene, tool, canMove, selected, onSelect, onMove }: Props) {
  // while dragging: where the token is under your finger (not yet sent to the server)
  const [drag, setDrag] = useState<[number, number] | null>(null)
  const controls = useThree((s) => s.controls) as unknown as Controls | null
  const radius = (token.size * scene.gridSize) / 2

  function down(e: ThreeEvent<PointerEvent>) {
    if (tool !== 'move') return // let other tools (ruler, ping) work on top of tokens
    e.stopPropagation()
    onSelect(token.id)
    if (!canMove) return
    ;(e.target as Element).setPointerCapture(e.pointerId) // keep getting moves even off the token
    if (controls) controls.enabled = false // don't pan the map while dragging a token
    setDrag([token.x, token.y])
  }

  function move(e: ThreeEvent<PointerEvent>) {
    if (!drag) return
    e.stopPropagation()
    const point = e.ray.intersectPlane(GROUND, new THREE.Vector3())
    if (point) setDrag([point.x, point.z])
  }

  function up(e: ThreeEvent<PointerEvent>) {
    if (!drag) return
    e.stopPropagation()
    ;(e.target as Element).releasePointerCapture(e.pointerId)
    if (controls) controls.enabled = true
    onMove(
      token.id,
      snap(drag[0], token.size, scene.gridSize, scene.gridOffsetX),
      snap(drag[1], token.size, scene.gridSize, scene.gridOffsetY),
    )
    setDrag(null)
  }

  const [x, y] = drag ?? [token.x, token.y]
  const hidden = token.layer === 'GM'
  const disc = (texture?: THREE.Texture) => (
    <mesh rotation-x={-Math.PI / 2} onPointerDown={down} onPointerMove={move} onPointerUp={up}>
      <circleGeometry args={[radius * 0.9, 48]} />
      <meshBasicMaterial color={texture ? '#ffffff' : token.color} map={texture ?? null}
        transparent opacity={hidden ? 0.45 : 1} />
    </mesh>
  )

  return (
    <group position={[x, drag ? 20 : 10, y]}>
      {token.imageAssetId ? (
        <Suspense fallback={disc()}>
          <TokenPicture assetId={token.imageAssetId}>{disc}</TokenPicture>
        </Suspense>
      ) : (
        disc()
      )}
      {/* coloured rim; yellow when selected */}
      <mesh rotation-x={-Math.PI / 2} position-y={-1}>
        <ringGeometry args={[radius * 0.86, radius * 0.97, 48]} />
        <meshBasicMaterial color={selected ? '#ffd43b' : token.color} transparent opacity={hidden ? 0.45 : 1} />
      </mesh>
      <Html center position={[0, 0, radius * 0.9 + 12]} style={{ pointerEvents: 'none' }}>
        <div className="map-label">
          {hidden ? `${token.name} (hidden)` : token.name}
          {token.hpMax > 0 && (
            <div className="hp-track">
              <div className="hp-fill" style={{ width: `${hpPercent(token)}%`, background: hpColor(token) }} />
            </div>
          )}
          {token.conditions && <div className="hp-conditions">{token.conditions}</div>}
        </div>
      </Html>
    </group>
  )
}

function TokenPicture({ assetId, children }: { assetId: string; children: (t: THREE.Texture) => React.ReactNode }) {
  const texture = useTexture(`/api/assets/${assetId}`)
  texture.colorSpace = THREE.SRGBColorSpace
  return <>{children(texture)}</>
}
