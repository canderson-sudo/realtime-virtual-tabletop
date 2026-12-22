import { useState } from 'react'
import { Button, NumberInput, Popover, Stack, TextInput } from '@mantine/core'
import type { TokenView } from './types.ts'

/**
 * The GM's control for one token's live hit points and conditions.
 * HP is live state, not token settings, so it gets its own endpoint
 * (tokens/stats) and its own little editor — the server clamps and
 * broadcasts the result back to everyone.
 */
export function HpEditor({ token, onStats }: {
  token: TokenView
  onStats: (tokenId: number, hpMax: number, hpCurrent: number, conditions: string) => void
}) {
  const [open, setOpen] = useState(false)
  const [hpMax, setHpMax] = useState(token.hpMax)
  const [hpCurrent, setHpCurrent] = useState(token.hpCurrent)
  const [conditions, setConditions] = useState(token.conditions)

  // every time the popover opens, start from what the server currently says
  function refresh() {
    setHpMax(token.hpMax)
    setHpCurrent(token.hpCurrent)
    setConditions(token.conditions)
  }

  return (
    <Popover opened={open} onChange={setOpen} position="top" withArrow onOpen={refresh}>
      <Popover.Target>
        <Button size="compact-xs" variant="default">HP</Button>
      </Popover.Target>
      <Popover.Dropdown>
        <Stack gap="xs" style={{ width: 230 }}>
          <NumberInput label="Max HP" value={hpMax} min={0}
            onChange={(v) => setHpMax(typeof v === 'number' ? v : 0)} />
          <NumberInput label="Current HP" value={hpCurrent} min={0}
            onChange={(v) => setHpCurrent(typeof v === 'number' ? v : 0)} />
          <TextInput label="Conditions" description="comma-separated: poisoned,frightened"
            value={conditions} onChange={(e) => setConditions(e.currentTarget.value)} />
          <Button size="compact-xs" onClick={() => { onStats(token.id, hpMax, hpCurrent, conditions); setOpen(false) }}>
            Save
          </Button>
        </Stack>
      </Popover.Dropdown>
    </Popover>
  )
}