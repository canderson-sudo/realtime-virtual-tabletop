import { useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { api } from './api.ts'
import type { ChatOut, PingOut, SceneView, TokenDetails, TokenEvent, TokenView } from './types.ts'

export type PingShown = PingOut & { key: number }

// Same address as the page, but ws:// (or wss:// when the page is https)
function socketUrl() {
  const scheme = location.protocol === 'https:' ? 'wss' : 'ws'
  return `${scheme}://${location.host}/ws`
}

/**
 * Everything live about one campaign: chat, the scene, tokens and pings.
 * One connection carries it all; each kind of news has its own topic.
 */
export function useTable(campaignId: number, isGm: boolean) {
  const [messages, setMessages] = useState<ChatOut[]>([])
  const [connected, setConnected] = useState(false)
  const [scene, setScene] = useState<SceneView | null>(null)
  const [tokens, setTokens] = useState<Record<number, TokenView>>({})
  const [pings, setPings] = useState<PingShown[]>([])
  const clientRef = useRef<Client | null>(null)

  useEffect(() => {
    const addMessage = (m: ChatOut) => setMessages((old) => [...old.slice(-199), m])

    const applyTokenEvent = (e: TokenEvent) =>
      setTokens((old) => {
        const next = { ...old }
        if (e.type === 'upsert' && e.token) next[e.id] = e.token
        else delete next[e.id]
        return next
      })

    const showPing = (p: PingOut) => {
      const key = Math.random()
      setPings((old) => [...old, { ...p, key }])
      setTimeout(() => setPings((old) => old.filter((x) => x.key !== key)), 2000) // gone after 2 s
    }

    const client = new Client({
      brokerURL: socketUrl(),
      reconnectDelay: 2000, // dropped connection (phone in a tunnel)? try again every 2 s
      onConnect: () => {
        setConnected(true)
        const topic = `/topic/campaigns/${campaignId}`
        const json = <T,>(handler: (value: T) => void) => (f: { body: string }) => handler(JSON.parse(f.body))
        client.subscribe(`${topic}/chat`, json(addMessage))
        client.subscribe(`${topic}/scene`, json<SceneView>(setScene))
        client.subscribe(isGm ? `${topic}/gm-tokens` : `${topic}/tokens`, json(applyTokenEvent))
        client.subscribe(`${topic}/pings`, json(showPing))
        client.subscribe('/user/queue/errors', json(addMessage))
        // (Re)load everything, so nothing that happened while we were away is missed
        api.get<ChatOut[]>(`/api/campaigns/${campaignId}/messages`).then(setMessages)
        api.get<SceneView>(`/api/campaigns/${campaignId}/scene`).then((s) => {
          setScene(s)
          setTokens(Object.fromEntries(s.tokens.map((t) => [t.id, t])))
        })
      },
      onWebSocketClose: () => setConnected(false),
    })
    client.activate()
    clientRef.current = client
    return () => {
      client.deactivate() // leaving the page: hang up
    }
  }, [campaignId, isGm])

  function publish(path: string, body: unknown) {
    clientRef.current?.publish({ destination: `/app/campaigns/${campaignId}/${path}`, body: JSON.stringify(body) })
  }

  return {
    messages,
    connected,
    scene,
    tokens: Object.values(tokens),
    pings,
    sendChat: (text: string) => publish('chat', { text }),
    moveToken: (tokenId: number, x: number, y: number) => {
      // move it on our own screen straight away; the server's answer confirms (or corrects) it
      setTokens((old) => (old[tokenId] ? { ...old, [tokenId]: { ...old[tokenId], x, y } } : old))
      publish('tokens/move', { tokenId, x, y })
    },
    createToken: (x: number, y: number, details: TokenDetails) => publish('tokens/create', { x, y, details }),
    updateToken: (tokenId: number, details: TokenDetails) => publish('tokens/update', { tokenId, details }),
    deleteToken: (tokenId: number) => publish('tokens/delete', { tokenId }),
    setStats: (tokenId: number, hpMax: number, hpCurrent: number, conditions: string) =>
      publish('tokens/stats', { tokenId, hpMax, hpCurrent, conditions }),
    ping: (x: number, y: number) => publish('ping', { x, y }),
  }
}

export type Table = ReturnType<typeof useTable>
