const BASE_URL = process.env.IMS_API_BASE_URL ?? 'http://localhost:8080/api/v1'
const API_KEY  = process.env.IMS_API_KEY ?? ''
const TENANT_ID = process.env.IMS_TENANT_ID ?? ''

export async function imsGet<T>(path: string): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: {
      Authorization: `Bearer ${API_KEY}`,
      'x-account-id': TENANT_ID,
      'Content-Type': 'application/json',
    },
    cache: 'no-store',
  })
  if (!res.ok) throw new Error(`IMS API error ${res.status}: ${path}`)
  return res.json() as Promise<T>
}

export async function imsPost<T>(path: string, body: unknown): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${API_KEY}`,
      'x-account-id': TENANT_ID,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(body),
    cache: 'no-store',
  })
  if (!res.ok) throw new Error(`IMS API error ${res.status}: ${path}`)
  return res.json() as Promise<T>
}
