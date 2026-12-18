import { useState } from 'react'
import { Button, FileButton, Group, NumberInput, Popover, Stack, Text } from '@mantine/core'
import { api } from './api.ts'
import type { AssetView, SceneView } from './types.ts'

type Props = { campaignId: number; scene: SceneView }

/**
 * GM buttons: change the map picture and line up the grid.
 * We don't update the screen from the server's answer here: the change comes back to
 * everyone (us included) over the live connection, in the order it happened.
 */
export function GmTools({ campaignId, scene }: Props) {
  const [grid, setGrid] = useState({ size: scene.gridSize, x: scene.gridOffsetX, y: scene.gridOffsetY })
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState('')

  async function applyGrid() {
    const body = { gridSize: grid.size, gridOffsetX: grid.x, gridOffsetY: grid.y }
    await api.put(`/api/campaigns/${campaignId}/scene/grid`, body)
  }

  async function uploadMap(file: File | null) {
    if (!file) return
    setUploading(true)
    setError('')
    try {
      const asset = await api.upload<AssetView>(`/api/campaigns/${campaignId}/assets?kind=MAP`, file)
      await api.put(`/api/campaigns/${campaignId}/scene/map`, { mapAssetId: asset.id })
    } catch {
      setError('That picture was refused.')
    } finally {
      setUploading(false)
    }
  }

  return (
    <Group gap="xs">
      <FileButton accept="image/png,image/jpeg,image/webp,image/gif" onChange={uploadMap}>
        {(props) => <Button size="xs" variant="default" loading={uploading} {...props}>Map picture</Button>}
      </FileButton>
      <Popover width={240} position="bottom-start" withArrow>
        <Popover.Target>
          <Button size="xs" variant="default">Grid</Button>
        </Popover.Target>
        <Popover.Dropdown>
          <Stack gap="xs">
            <Text size="xs" c="dimmed">Match the squares on your map picture.</Text>
            <NumberInput label="Square size (px)" min={20} max={300} value={grid.size}
              onChange={(v) => setGrid({ ...grid, size: Number(v) || 70 })} />
            <Group grow>
              <NumberInput label="Shift →" min={-300} max={300} value={grid.x} onChange={(v) => setGrid({ ...grid, x: Number(v) || 0 })} />
              <NumberInput label="Shift ↓" min={-300} max={300} value={grid.y} onChange={(v) => setGrid({ ...grid, y: Number(v) || 0 })} />
            </Group>
            <Button size="xs" onClick={applyGrid}>Apply</Button>
          </Stack>
        </Popover.Dropdown>
      </Popover>
      {error && <Text c="red" size="xs">{error}</Text>}
    </Group>
  )
}
