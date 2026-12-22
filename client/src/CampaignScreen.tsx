import { useEffect, useState } from 'react'
import {
  ActionIcon, Anchor, Badge, Button, CopyButton, Drawer, Group, Paper, Popover, SegmentedControl, Stack, Text,
  TextInput, Title,
} from '@mantine/core'
import { useMediaQuery } from '@mantine/hooks'
import { api } from './api.ts'
import { ChatPanel } from './ChatPanel.tsx'
import { GmTools } from './GmTools.tsx'
import { HpEditor } from './HpEditor.tsx'
import { MapView, type Tool } from './map/MapView.tsx'
import { BLANK_TOKEN, TokenForm } from './TokenForm.tsx'
import type { CampaignDetail, Me, TokenDetails } from './types.ts'
import { go } from './useHashRoute.ts'
import { useTable } from './useTable.ts'

export function CampaignScreen({ id, me }: { id: number; me: Me }) {
  const [campaign, setCampaign] = useState<CampaignDetail | null>(null)
  const [missing, setMissing] = useState(false)

  useEffect(() => {
    api.get<CampaignDetail>(`/api/campaigns/${id}`).then(setCampaign).catch(() => setMissing(true))
  }, [id])

  if (missing) {
    return <Stack p="md"><Text>Campaign not found.</Text><Anchor onClick={() => go('/')}>Back</Anchor></Stack>
  }
  if (!campaign) return null
  return <TableScreen campaign={campaign} me={me} onCampaignChanged={setCampaign} />
}

type TableProps = { campaign: CampaignDetail; me: Me; onCampaignChanged: (c: CampaignDetail) => void }

function TableScreen({ campaign, me, onCampaignChanged }: TableProps) {
  const isGm = campaign.role === 'GM'
  const table = useTable(campaign.id, isGm)
  const wide = useMediaQuery('(min-width: 900px)') // big screen: chat beside the map; phone: chat in a drawer
  const [chatOpen, setChatOpen] = useState(false)
  const [tool, setTool] = useState<Tool>('move')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  // the token form: null = closed; "new" = making a token; a number = editing that token
  const [form, setForm] = useState<'new' | number | null>(null)
  const [pending, setPending] = useState<TokenDetails | null>(null) // a new token waiting to be placed

  const selected = table.tokens.find((t) => t.id === selectedId) ?? null

  // Refresh the member list first, so players who joined a minute ago can be picked as owners
  async function openForm(which: 'new' | number) {
    onCampaignChanged(await api.get<CampaignDetail>(`/api/campaigns/${campaign.id}`))
    setForm(which)
  }

  function saveForm(details: TokenDetails) {
    if (form === 'new') {
      setPending(details)
      setTool('place') // next tap on the map drops it
    } else if (typeof form === 'number') {
      table.updateToken(form, details)
    }
    setForm(null)
  }

  function place(x: number, y: number) {
    if (pending) table.createToken(x, y, pending)
    setPending(null)
    setTool('move')
  }

  const chat = (
    <ChatPanel messages={table.messages} connected={table.connected}
      canSend={campaign.role !== 'SPECTATOR'} onSend={table.sendChat} />
  )

  return (
    <div style={{ display: 'flex', height: '100%' }}>
      <div style={{ flex: 1, position: 'relative', minWidth: 0 }}>
        <MapView table={table} me={me} isGm={isGm} tool={tool}
          selectedId={selectedId} onSelect={setSelectedId} onPlace={place} />

        {/* top bar, floating over the map */}
        <Group className="map-bar" style={{ top: 8, left: 8, right: 8 }} justify="space-between">
          <Group gap="xs">
            <Anchor onClick={() => go('/')}>←</Anchor>
            <Title order={4}>{campaign.name}</Title>
            <Badge variant="light">{campaign.role}</Badge>
            <Badge color={table.connected ? 'green' : 'red'} variant="dot">
              {table.connected ? 'live' : 'reconnecting…'}
            </Badge>
          </Group>
          <Group gap="xs">
            {isGm && table.scene && (
              <GmTools key={table.scene.id} campaignId={campaign.id} scene={table.scene} />
            )}
            {isGm && <Button size="xs" onClick={() => openForm('new')}>Add token</Button>}
            <PlayersButton campaign={campaign} onChanged={onCampaignChanged} />
            {!wide && <Button size="xs" variant="default" onClick={() => setChatOpen(true)}>Chat</Button>}
          </Group>
        </Group>

        {/* bottom bar: tools, and what's selected */}
        <Group className="map-bar" style={{ bottom: 8, left: 8 }} gap="xs">
          {tool === 'place' ? (
            <Paper p="xs">
              <Group gap="xs">
                <Text size="sm">Tap the map to place <b>{pending?.name}</b></Text>
                <Button size="xs" variant="subtle" onClick={() => { setPending(null); setTool('move') }}>Cancel</Button>
              </Group>
            </Paper>
          ) : (
            <SegmentedControl size="xs" value={tool} onChange={(v) => setTool(v as Tool)}
              data={[{ value: 'move', label: 'Move' }, { value: 'ruler', label: 'Ruler' }, { value: 'ping', label: 'Ping' }]} />
          )}
          {selected && tool === 'move' && (
            <Paper p={4} px="xs">
              <Group gap="xs">
                <Text size="sm" fw={600}>{selected.name}</Text>
                {isGm && <HpEditor token={selected} onStats={table.setStats} />}
                {isGm && <Button size="compact-xs" variant="default" onClick={() => openForm(selected.id)}>Edit</Button>}
                {isGm && (
                  <ActionIcon size="sm" color="red" variant="subtle" aria-label="Delete token"
                    onClick={() => { table.deleteToken(selected.id); setSelectedId(null) }}>✕</ActionIcon>
                )}
              </Group>
            </Paper>
          )}
        </Group>
      </div>

      {wide ? (
        <div style={{ width: 340, padding: 12, borderLeft: '1px solid var(--mantine-color-dark-4)' }}>{chat}</div>
      ) : (
        <Drawer opened={chatOpen} onClose={() => setChatOpen(false)} position="bottom" size="70%" title="Chat">
          <div style={{ height: 'calc(70vh - 80px)' }}>{chat}</div>
        </Drawer>
      )}

      {form !== null && (
        <TokenForm
          campaignId={campaign.id}
          members={campaign.members}
          title={form === 'new' ? 'New token' : 'Edit token'}
          start={form === 'new' ? BLANK_TOKEN : (table.tokens.find((t) => t.id === form) ?? BLANK_TOKEN)}
          onSave={saveForm}
          onClose={() => setForm(null)}
        />
      )}
    </div>
  )
}

/** Who's here, and (for the GM) the invite link. */
function PlayersButton({ campaign, onChanged }: { campaign: CampaignDetail; onChanged: (c: CampaignDetail) => void }) {
  const inviteLink = campaign.inviteCode ? `${location.origin}/#/join/${campaign.inviteCode}` : null

  async function refresh() {
    onChanged(await api.get<CampaignDetail>(`/api/campaigns/${campaign.id}`)) // pick up newly joined players
  }

  async function newInvite() {
    onChanged(await api.post<CampaignDetail>(`/api/campaigns/${campaign.id}/invite`))
  }

  return (
    <Popover width={320} position="bottom-end" withArrow onOpen={refresh}>
      <Popover.Target>
        <Button size="xs" variant="default">Players</Button>
      </Popover.Target>
      <Popover.Dropdown>
        <Stack gap="xs">
          {campaign.members.map((m) => (
            <Group key={m.userId} justify="space-between">
              <Text size="sm">{m.displayName}</Text>
              <Badge size="xs" variant="light">{m.role}</Badge>
            </Group>
          ))}
          {inviteLink && (
            <>
              <TextInput size="xs" label="Invite link" value={inviteLink} readOnly />
              <Group gap="xs">
                <CopyButton value={inviteLink}>
                  {({ copied, copy }) => <Button size="xs" onClick={copy}>{copied ? 'Copied' : 'Copy link'}</Button>}
                </CopyButton>
                <Button size="xs" variant="subtle" color="red" onClick={newInvite}>New link</Button>
              </Group>
            </>
          )}
        </Stack>
      </Popover.Dropdown>
    </Popover>
  )
}
