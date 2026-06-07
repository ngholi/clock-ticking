const BASE = '/api/v1';
const PROXY = '/internal';

export interface CustomLink {
  label: string;
  url: string;
}

export interface SocialLinks {
  twitter?: string | null;
  instagram?: string | null;
  facebook?: string | null;
  youtube?: string | null;
  tiktok?: string | null;
}

export interface Countdown {
  publicSlug: string;
  editToken: string | null;
  title: string;
  targetDatetime: string;
  timezone: string;
  description: string | null;
  theme: string;
  customLinks: CustomLink[] | null;
  socialLinks: SocialLinks | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCountdownPayload {
  title: string;
  targetDatetime: string;
  timezone: string;
  description?: string;
  theme?: string;
  customLinks?: CustomLink[];
  socialLinks?: SocialLinks;
}

export interface UpdateCountdownPayload {
  title: string;
  targetDatetime: string;
  timezone: string;
  description?: string;
  theme?: string;
  editToken?: string;
  customLinks?: CustomLink[];
  socialLinks?: SocialLinks;
}

export async function createCountdown(payload: CreateCountdownPayload): Promise<Countdown> {
  const res = await fetch(`${PROXY}/create`, {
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

export async function updateCountdown(slug: string, payload: UpdateCountdownPayload): Promise<Countdown> {
  const res = await fetch(`${BASE}/countdowns/${slug}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  if (res.status === 403) throw new Error('Invalid or expired edit token');
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `Request failed (${res.status})`);
  }
  return res.json();
}

export async function deleteCountdown(slug: string, editToken: string): Promise<void> {
  const params = new URLSearchParams({ editToken });
  const res = await fetch(`${BASE}/countdowns/${slug}?${params}`, {
    method: 'DELETE'
  });
  if (res.status === 403) throw new Error('Invalid or expired edit token');
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `Request failed (${res.status})`);
  }
}

export async function updateCountdownAuth(
  slug: string,
  payload: Omit<UpdateCountdownPayload, 'editToken'>
): Promise<Countdown> {
  const res = await fetch(`${PROXY}/countdowns/${slug}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  if (res.status === 403) throw new Error('Access denied');
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `Request failed (${res.status})`);
  }
  return res.json();
}

export async function deleteCountdownAuth(slug: string): Promise<void> {
  const res = await fetch(`${PROXY}/countdowns/${slug}`, { method: 'DELETE' });
  if (res.status === 403) throw new Error('Access denied');
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `Request failed (${res.status})`);
  }
}
