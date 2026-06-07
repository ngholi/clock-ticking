import { error } from '@sveltejs/kit';
import type { PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = async ({ params, url, locals, cookies }) => {
  const token = url.searchParams.get('token');
  const isOwner = !!locals.user;

  if (!isOwner && !token) {
    throw error(403, 'Edit token required. Use the edit link from your countdown creation page.');
  }

  const headers: Record<string, string> = {};
  let apiUrl: string;

  if (isOwner) {
    const accessToken = cookies.get('access_token');
    if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`;
    apiUrl = `${SPRING_API}/countdowns/${params.slug}/edit`;
  } else {
    apiUrl = `${SPRING_API}/countdowns/${params.slug}/edit?token=${encodeURIComponent(token!)}`;
  }

  let res: Response;
  try {
    res = await fetch(apiUrl, { headers });
  } catch {
    throw error(503, 'Could not reach the server. Please try again later.');
  }

  if (res.status === 403) {
    throw error(403, isOwner ? 'You do not own this countdown' : 'Invalid or expired edit token');
  }
  if (res.status === 404) throw error(404, 'Countdown not found');
  if (!res.ok) throw error(500, 'Failed to load countdown');

  const countdown = await res.json();
  return { countdown, token: token ?? null, isOwner };
};
