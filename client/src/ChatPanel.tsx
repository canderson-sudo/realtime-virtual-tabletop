import { useEffect, useRef, useState } from 'react'
import { Box, Button, Group, Paper, ScrollArea, Stack, Text, TextInput } from '@mantine/core'
import type { ChatOut } from './types.ts'

function Message({ m }: { m: ChatOut }) {
  if (m.kind === 'system') {
    return <Text size="sm" c="red.4" fs="italic">{m.text}</Text>
  }
  if (m.kind === 'roll' && m.roll) {
    return (
      <Paper withBorder p="xs">
        <Text size="sm"><b>{m.name}</b> rolled {m.roll.expression}</Text>
        <Group gap="xs" wrap="nowrap">
          <Text fz={28} fw={700} c="yellow">{m.roll.total}</Text>
          <Text size="xs" c="dimmed">{m.roll.breakdown}</Text>
        </Group>
      </Paper>
    )
  }
  return <Text size="sm"><b>{m.name}:</b> {m.text}</Text>
}

type Props = {
  messages: ChatOut[]
  connected: boolean
  canSend: boolean
  onSend: (text: string) => void
}

export function ChatPanel({ messages, connected, canSend, onSend }: Props) {
  const [draft, setDraft] = useState('')
  const bottom = useRef<HTMLDivElement>(null)

  // Scroll to the newest message whenever one arrives
  useEffect(() => {
    bottom.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  function submit() {
    if (!draft.trim()) return
    onSend(draft)
    setDraft('')
  }

  return (
    <Stack h="100%" gap="sm">
      <ScrollArea style={{ flex: 1 }}>
        <Stack gap="xs">
          {messages.map((m, i) => <Message key={m.id ?? `local-${i}`} m={m} />)}
          <Box ref={bottom} />
        </Stack>
      </ScrollArea>
      {canSend && (
        <Group gap="xs" wrap="nowrap">
          <TextInput
            style={{ flex: 1 }}
            placeholder="Say something, or /r 1d20+5"
            value={draft}
            onChange={(e) => setDraft(e.currentTarget.value)}
            onKeyDown={(e) => e.key === 'Enter' && submit()}
          />
          <Button onClick={submit} disabled={!connected}>Send</Button>
        </Group>
      )}
    </Stack>
  )
}
