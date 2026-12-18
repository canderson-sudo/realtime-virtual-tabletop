import { useEffect, useState } from 'react'

/**
 * Which "page" are we on? We keep it after the # in the address, e.g.
 *   #/            campaign list
 *   #/c/5         campaign 5
 *   #/join/CODE   an invite link
 * The part after # never reaches the server, so the server needs no extra setup.
 */
export function useHashRoute() {
  const [hash, setHash] = useState(location.hash)
  useEffect(() => {
    const update = () => setHash(location.hash)
    window.addEventListener('hashchange', update)
    return () => window.removeEventListener('hashchange', update)
  }, [])
  return hash.replace(/^#/, '') || '/'
}

export function go(path: string) {
  location.hash = path
}
