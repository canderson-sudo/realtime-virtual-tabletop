import { Suspense, useEffect, useState } from 'react'
import { Canvas, useThree, type ThreeEvent } from '@react-three/fiber'
import { Html, Line, MapControls, OrthographicCamera, useTexture } from '@react-three/drei'
import * as THREE from 'three'
import type { Me, SceneView } from '../types.ts'
import type { Table } from '../useTable.ts'
import { GridLines } from './GridLines.tsx'
import { PingRing } from './PingRing.tsx'
import { TokenPiece } from './TokenPiece.tsx'
import { snap, squaresBetween } from './grid.ts'

export type Tool = 'move' | 'ruler' | 'ping' | 'place'

/** The parts of the map's pan/zoom controls we touch ourselves. */
export type Controls = { enabled: boolean; target: THREE.Vector3; update: () => void }

type Props = {
  table: Table
  me: Me
  isGm: boolean
  tool: Tool
  selectedId: number | null
  onSelect: (id: number | null) => void
  onPlace: (x: number, y: number) => void
}

/*
 * How the 3D world is laid out (so Part 6 can tilt the camera into real 3D):
 *   the map lies flat on the ground: map pixel (x, y) is world point (x, 0, y)
 *   the camera floats above, looking straight down
 */
export function MapView({ table, me, isGm, tool, selectedId, onSelect, onPlace }: Props) {
  const scene = table.scene
  if (!scene) return null
  return (
    <Canvas style={{ touchAction: 'none' }}>
      <OrthographicCamera makeDefault position={[scene.width / 2, 1000, scene.height / 2]} near={1} far={5000} />
      <MapControls makeDefault enableRotate={false} enabled={tool === 'move'} minZoom={0.05} maxZoom={8} />
      <FitMap scene={scene} />
      <Ground scene={scene} tool={tool} onPing={table.ping} onPlace={onPlace} onDeselect={() => onSelect(null)} />
      <GridLines scene={scene} />
      {table.tokens.map((token) => (
        <TokenPiece
          key={token.id}
          token={token}
          scene={scene}
          tool={tool}
          canMove={isGm || token.ownerUserId === me.id}
          selected={token.id === selectedId}
          onSelect={onSelect}
          onMove={table.moveToken}
        />
      ))}
      {table.pings.map((p) => <PingRing key={p.key} ping={p} scene={scene} />)}
    </Canvas>
  )
}

/** When a new map arrives: zoom so the whole map fits on screen, centred. */
function FitMap({ scene }: { scene: SceneView }) {
  const camera = useThree((s) => s.camera) as THREE.OrthographicCamera
  const size = useThree((s) => s.size)
  const controls = useThree((s) => s.controls) as unknown as Controls | null
  useEffect(() => {
    if (!controls) return
    camera.zoom = Math.min(size.width / scene.width, size.height / scene.height) * 0.95
    camera.position.set(scene.width / 2, 1000, scene.height / 2)
    camera.updateProjectionMatrix()
    controls.target.set(scene.width / 2, 0, scene.height / 2)
    controls.update()
  }, [controls, scene.id, scene.mapAssetId, scene.width, scene.height]) // only refit when the map changes
  return null
}

type GroundProps = {
  scene: SceneView
  tool: Tool
  onPing: (x: number, y: number) => void
  onPlace: (x: number, y: number) => void
  onDeselect: () => void
}

/** The map itself. Also where the ruler, ping and place tools listen for taps. */
function Ground({ scene, tool, onPing, onPlace, onDeselect }: GroundProps) {
  const [ruler, setRuler] = useState<{ from: [number, number]; to: [number, number]; dragging: boolean } | null>(null)
  useEffect(() => setRuler(null), [tool]) // switching tools clears the ruler

  function down(e: ThreeEvent<PointerEvent>) {
    const at: [number, number] = [e.point.x, e.point.z]
    if (tool === 'move') onDeselect()
    if (tool === 'ping') onPing(...at)
    if (tool === 'place') {
      onPlace(snap(at[0], 1, scene.gridSize, scene.gridOffsetX), snap(at[1], 1, scene.gridSize, scene.gridOffsetY))
    }
    if (tool === 'ruler') {
      ;(e.target as Element).setPointerCapture(e.pointerId)
      setRuler({ from: at, to: at, dragging: true })
    }
  }

  function move(e: ThreeEvent<PointerEvent>) {
    if (ruler?.dragging) setRuler({ ...ruler, to: [e.point.x, e.point.z] })
  }

  function up(e: ThreeEvent<PointerEvent>) {
    if (!ruler?.dragging) return
    ;(e.target as Element).releasePointerCapture(e.pointerId)
    setRuler({ ...ruler, dragging: false })
  }

  const center: [number, number, number] = [scene.width / 2, 0, scene.height / 2]
  return (
    <>
      <mesh position={center} rotation-x={-Math.PI / 2} onPointerDown={down} onPointerMove={move} onPointerUp={up}>
        <planeGeometry args={[scene.width, scene.height]} />
        {scene.mapAssetId ? (
          <Suspense fallback={<meshBasicMaterial color="#2b2b2b" />}>
            <MapPicture assetId={scene.mapAssetId} />
          </Suspense>
        ) : (
          <meshBasicMaterial color="#2b2b2b" />
        )}
      </mesh>
      {ruler && <Ruler scene={scene} from={ruler.from} to={ruler.to} />}
    </>
  )
}

function MapPicture({ assetId }: { assetId: string }) {
  const texture = useTexture(`/api/assets/${assetId}`)
  texture.colorSpace = THREE.SRGBColorSpace // show the colours exactly as in the picture
  return <meshBasicMaterial map={texture} />
}

function Ruler({ scene, from, to }: { scene: SceneView; from: [number, number]; to: [number, number] }) {
  const squares = squaresBetween(scene, from, to)
  return (
    <>
      <Line points={[[from[0], 5, from[1]], [to[0], 5, to[1]]]} color="#ffd43b" lineWidth={3} />
      <Html position={[to[0], 5, to[1]]} style={{ pointerEvents: 'none' }}>
        <div className="map-label map-label-ruler">{squares} sq · {squares * 5} ft</div>
      </Html>
    </>
  )
}
