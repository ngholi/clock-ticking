const BASE = '/api/v1';

export interface Countdown {
  publicSlug: string;
  editToken: string | null;
  title: string;
  targetDatetime: string;
  timezone: string;
  description: string | null;
  theme: string;
  customLinks: string | null;
  socialLinks: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCountdownPayload {
  title: string;
  targetDatetime: string;
  timezone: string;
  description?: string;
  theme?: string;
}

export async function createCountdown(payload: CreateCountdownPayload): Promise<Countdown> {
  const res = await fetch(`${BASE}/countdowns`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `Request failed (${res.status})`);
  }
  return res.json();
}
