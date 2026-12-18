import { useState } from 'react'
import { Alert, Button, Center, Paper, PasswordInput, Stack, Tabs, TextInput, Title } from '@mantine/core'
import { api, ApiError } from './api.ts'

type Props = {
  onLoggedIn: () => void
  inviteCode?: string // set when arriving through an invite link
}

// Turn a server error code into words a person understands
function explain(e: unknown, action: 'login' | 'register') {
  if (!(e instanceof ApiError)) return 'Could not reach the server.'
  if (action === 'login' && e.status === 401) return 'Wrong username or password.'
  if (e.status === 429) return 'Too many wrong passwords. Wait 15 minutes and try again.'
  if (e.status === 403) return 'You need an invite link from your GM to sign up.'
  if (e.status === 409) return 'That username is taken.'
  if (e.status === 400) return 'Check the fields: username 2-32 letters/digits, password at least 10 characters.'
  return `Something went wrong (${e.status}).`
}

export function AuthScreen({ onLoggedIn, inviteCode }: Props) {
  const [tab, setTab] = useState<string | null>(inviteCode ? 'register' : 'login')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function login() {
    setBusy(true)
    setError('')
    try {
      await api.login(username, password)
      onLoggedIn()
    } catch (e) {
      setError(explain(e, 'login'))
    } finally {
      setBusy(false)
    }
  }

  async function register() {
    setBusy(true)
    setError('')
    try {
      await api.post('/api/auth/register', { username, password, displayName, inviteCode })
      await api.login(username, password)
      onLoggedIn()
    } catch (e) {
      setError(explain(e, 'register'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Center h="100%" p="md">
      <Paper withBorder p="lg" w="100%" maw={380}>
        <Stack>
          <Title order={2}>Cheeseboard</Title>
          <Tabs value={tab} onChange={setTab}>
            <Tabs.List grow>
              <Tabs.Tab value="login">Log in</Tabs.Tab>
              <Tabs.Tab value="register">Sign up</Tabs.Tab>
            </Tabs.List>
          </Tabs>
          <TextInput label="Username" value={username} onChange={(e) => setUsername(e.currentTarget.value)}
            autoCapitalize="none" autoComplete="username" />
          {tab === 'register' && (
            <TextInput label="Name others see" value={displayName}
              onChange={(e) => setDisplayName(e.currentTarget.value)} />
          )}
          <PasswordInput label="Password" value={password} onChange={(e) => setPassword(e.currentTarget.value)}
            autoComplete={tab === 'login' ? 'current-password' : 'new-password'}
            onKeyDown={(e) => e.key === 'Enter' && (tab === 'login' ? login() : register())} />
          {error && <Alert color="red">{error}</Alert>}
          <Button loading={busy} onClick={tab === 'login' ? login : register}>
            {tab === 'login' ? 'Log in' : 'Create account'}
          </Button>
        </Stack>
      </Paper>
    </Center>
  )
}
