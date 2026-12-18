import { lazy, Suspense, useEffect, useState } from 'react'
import { Center, Loader } from '@mantine/core'
import { api } from './api.ts'
import { AuthScreen } from './AuthScreen.tsx'
import { CampaignList } from './CampaignList.tsx'
import { JoinScreen } from './JoinScreen.tsx'
import type { Me } from './types.ts'
import { useHashRoute } from './useHashRoute.ts'

// The map screen (with all of three.js) is only downloaded when someone opens a campaign
const CampaignScreen = lazy(() => import('./CampaignScreen.tsx').then((m) => ({ default: m.CampaignScreen })))

export default function App() {
  const route = useHashRoute()
  // undefined = still checking, null = not logged in
  const [me, setMe] = useState<Me | null | undefined>(undefined)

  // Ask the server who we are. An empty answer means "not logged in".
  function refreshMe() {
    api.get<Me | undefined>('/api/me').then((m) => setMe(m ?? null)).catch(() => setMe(null))
  }
  useEffect(refreshMe, [])

  if (me === undefined) {
    return <Center h="100%"><Loader /></Center>
  }

  const invite = route.match(/^\/join\/([A-Za-z0-9]+)$/)
  if (invite) {
    return <JoinScreen code={invite[1]} me={me} onLoggedIn={refreshMe} />
  }
  if (!me) {
    return <AuthScreen onLoggedIn={refreshMe} />
  }
  const campaign = route.match(/^\/c\/(\d+)$/)
  if (campaign) {
    return (
      <Suspense fallback={<Center h="100%"><Loader /></Center>}>
        <CampaignScreen id={Number(campaign[1])} me={me} />
      </Suspense>
    )
  }
  return <CampaignList me={me} onLoggedOut={() => setMe(null)} />
}
