import { useState } from 'react'
import { Button, ColorInput, FileButton, Group, Modal, SegmentedControl, Select, Stack, Text, TextInput } from '@mantine/core'
import { api } from './api.ts'
import type { AssetView, Member, TokenDetails } from './types.ts'

type Props = {
  campaignId: number
  members: Member[]
  start: TokenDetails // what the form starts with (blank for a new token)
  title: string
  onSave: (details: TokenDetails) => void
  onClose: () => void
}

export const BLANK_TOKEN: TokenDetails = {
  name: '', size: 1, color: '#e8590c', imageAssetId: null, ownerUserId: null, layer: 'TOKENS',
}

/** The GM's form for making or editing a token. */
export function TokenForm({ campaignId, members, start, title, onSave, onClose }: Props) {
  const [d, setD] = useState<TokenDetails>(start)
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState('')

  async function uploadPicture(file: File | null) {
    if (!file) return
    setUploading(true)
    setError('')
    try {
      const asset = await api.upload<AssetView>(`/api/campaigns/${campaignId}/assets?kind=TOKEN`, file)
      setD({ ...d, imageAssetId: asset.id })
    } catch {
      setError('That picture was refused. Try a PNG, JPEG or WebP.')
    } finally {
      setUploading(false)
    }
  }

  const owners = [
    { value: '', label: 'Nobody (GM only)' },
    ...members.filter((m) => m.role !== 'GM').map((m) => ({ value: String(m.userId), label: m.displayName })),
  ]

  return (
    <Modal opened onClose={onClose} title={title}>
      <Stack>
        <TextInput label="Name" value={d.name} maxLength={40} onChange={(e) => setD({ ...d, name: e.currentTarget.value })} />
        <Group grow>
          <Select label="Size" value={String(d.size)} allowDeselect={false}
            data={[{ value: '1', label: '1 square' }, { value: '2', label: '2×2 (large)' },
              { value: '3', label: '3×3 (huge)' }, { value: '4', label: '4×4 (gargantuan)' }]}
            onChange={(v) => setD({ ...d, size: Number(v) })} />
          <ColorInput label="Colour" value={d.color} format="hex" onChange={(color) => setD({ ...d, color })} />
        </Group>
        <Select label="Who can move it" value={d.ownerUserId ? String(d.ownerUserId) : ''} data={owners}
          allowDeselect={false} onChange={(v) => setD({ ...d, ownerUserId: v ? Number(v) : null })} />
        <SegmentedControl value={d.layer} onChange={(v) => setD({ ...d, layer: v as TokenDetails['layer'] })}
          data={[{ value: 'TOKENS', label: 'Visible' }, { value: 'GM', label: 'Hidden (GM only)' }]} />
        <Group>
          <FileButton accept="image/png,image/jpeg,image/webp,image/gif" onChange={uploadPicture}>
            {(props) => <Button variant="default" loading={uploading} {...props}>Picture…</Button>}
          </FileButton>
          <Text size="sm" c="dimmed">{d.imageAssetId ? 'picture set' : 'plain colour'}</Text>
          {d.imageAssetId && <Button variant="subtle" size="xs" onClick={() => setD({ ...d, imageAssetId: null })}>remove</Button>}
        </Group>
        {error && <Text c="red" size="sm">{error}</Text>}
        <Button disabled={!d.name.trim() || uploading} onClick={() => onSave({ ...d, name: d.name.trim() })}>Save</Button>
      </Stack>
    </Modal>
  )
}
