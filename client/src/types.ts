// These match the Java records on the server. If you change one side, change the other.

export type Role = 'GM' | 'PLAYER' | 'SPECTATOR'

export type Me = { id: number; username: string; displayName: string }

export type CampaignSummary = { id: number; name: string; role: Role }

export type Member = { userId: number; displayName: string; role: Role }

export type CampaignDetail = {
  id: number
  name: string
  role: Role
  inviteCode: string | null // only the GM gets this
  members: Member[]
}

export type DiceResult = { expression: string; total: number; breakdown: string }

export type ChatOut = {
  id: number | null
  kind: 'chat' | 'roll' | 'system'
  name: string | null
  text: string | null
  roll: DiceResult | null
  at: string
}

export type Layer = 'TOKENS' | 'GM'

export type TokenView = {
  id: number
  name: string
  x: number // centre of the token, in map pixels
  y: number
  size: number // in grid squares
  color: string
  imageAssetId: string | null
  ownerUserId: number | null
  layer: Layer
  hpMax: number // 0 means "doesn't track hit points"
  hpCurrent: number
  conditions: string // comma-separated, set by the GM
}

/** What the GM fills in when making or editing a token. HP lives elsewhere (tokens/stats). */
export type TokenDetails = Omit<TokenView, 'id' | 'x' | 'y' | 'hpMax' | 'hpCurrent' | 'conditions'>

export type SceneView = {
  id: number
  name: string
  mapAssetId: string | null
  width: number
  height: number
  gridSize: number
  gridOffsetX: number
  gridOffsetY: number
  tokens: TokenView[]
}

export type TokenEvent = { type: 'upsert' | 'remove'; id: number; token: TokenView | null }

export type PingOut = { name: string; x: number; y: number }

export type AssetView = { id: string; kind: 'MAP' | 'TOKEN'; width: number; height: number }
