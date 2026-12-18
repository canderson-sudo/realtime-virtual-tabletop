import { useEffect, useState } from 'react'
import { Badge, Button, Card, Container, Group, Stack, Text, TextInput, Title } from '@mantine/core'
import { api } from './api.ts'
import type { CampaignSummary, Me } from './types.ts'
import { go } from './useHashRoute.ts'

export function CampaignList({ me, onLoggedOut }: { me: Me; onLoggedOut: () => void }) {
  const [campaigns, setCampaigns] = useState<CampaignSummary[]>([])
  const [newName, setNewName] = useState('')

  useEffect(() => {
    api.get<CampaignSummary[]>('/api/campaigns').then(setCampaigns)
  }, [])

  async function create() {
    if (!newName.trim()) return
    const created = await api.post<CampaignSummary>('/api/campaigns', { name: newName })
    go(`/c/${created.id}`)
  }

  async function logout() {
    await api.logout()
    onLoggedOut()
  }

  return (
    <Container size="sm" py="md">
      <Stack>
        <Group justify="space-between">
          <Title order={2}>Your campaigns</Title>
          <Group gap="xs">
            <Text size="sm" c="dimmed">{me.displayName}</Text>
            <Button variant="subtle" size="xs" onClick={logout}>Log out</Button>
          </Group>
        </Group>
        {campaigns.length === 0 && <Text c="dimmed">None yet. Start one below, or open an invite link.</Text>}
        {campaigns.map((c) => (
          <Card key={c.id} withBorder onClick={() => go(`/c/${c.id}`)} style={{ cursor: 'pointer' }}>
            <Group justify="space-between">
              <Text fw={600}>{c.name}</Text>
              <Badge variant="light">{c.role}</Badge>
            </Group>
          </Card>
        ))}
        <Group gap="xs" wrap="nowrap">
          <TextInput style={{ flex: 1 }} placeholder="New campaign name" value={newName}
            onChange={(e) => setNewName(e.currentTarget.value)} onKeyDown={(e) => e.key === 'Enter' && create()} />
          <Button onClick={create}>Create</Button>
        </Group>
      </Stack>
    </Container>
  )
}
