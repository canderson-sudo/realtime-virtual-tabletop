import { useEffect, useState } from 'react'
import { Alert, Button, Center, Paper, Stack, Text, Title } from '@mantine/core'
import { api } from './api.ts'
import { AuthScreen } from './AuthScreen.tsx'
import type { CampaignSummary, Me } from './types.ts'
import { go } from './useHashRoute.ts'

type Props = { code: string; me: Me | null; onLoggedIn: () => void }

/** What you see after clicking an invite link. */
export function JoinScreen({ code, me, onLoggedIn }: Props) {
  // undefined = loading, null = the link is no good
  const [campaignName, setCampaignName] = useState<string | null | undefined>(undefined)

  useEffect(() => {
    api.get<{ campaignName: string }>(`/api/invites/${code}`)
      .then((p) => setCampaignName(p.campaignName))
      .catch(() => setCampaignName(null))
  }, [code])

  async function join() {
    const joined = await api.post<CampaignSummary>(`/api/invites/${code}/join`)
    go(`/c/${joined.id}`)
  }

  if (campaignName === null) {
    return (
      <Center h="100%" p="md">
        <Alert color="red" title="Invite link not valid">Ask your GM for a fresh link.</Alert>
      </Center>
    )
  }
  if (!me) {
    // Not logged in yet: sign up (or log in), then come back to this screen
    return <AuthScreen onLoggedIn={onLoggedIn} inviteCode={code} />
  }
  return (
    <Center h="100%" p="md">
      <Paper withBorder p="lg" w="100%" maw={380}>
        <Stack>
          <Text c="dimmed">You're invited to</Text>
          <Title order={2}>{campaignName ?? '…'}</Title>
          <Button onClick={join}>Join as {me.displayName}</Button>
        </Stack>
      </Paper>
    </Center>
  )
}
