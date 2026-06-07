import { redirect } from '@sveltejs/kit';
import type { Actions, PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = async ({ locals, cookies }) => {
  if (!locals.user) redirect(303, '/login');

  const token = cookies.get('access_token');
  let countdowns: unknown[] = [];

  try {
    const res = await fetch(`${SPRING_API}/countdowns`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (res.ok) {
      countdowns = await res.json();
    } else if (res.status === 401) {
      redirect(303, '/login');
    }
  } catch {
    // backend unreachable — show empty list
  }

  return { countdowns, user: locals.user };
};

export const actions: Actions = {
  logout: async ({ cookies }) => {
    const refreshToken = cookies.get('refresh_token');
    try {
      await fetch(`${SPRING_API}/auth/logout`, {
        method: 'POST',
        headers: { Cookie: `refresh_token=${refreshToken ?? ''}` }
      });
    } catch { /* ignore */ }

    cookies.delete('access_token', { path: '/' });
    redirect(303, '/login');
  },

  delete: async ({ request, cookies }) => {
    const data = await request.formData();
    const slug = String(data.get('slug') ?? '');
    const token = cookies.get('access_token');

    try {
      await fetch(`${SPRING_API}/countdowns/${slug}`, {
        method: 'DELETE',
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
    } catch { /* ignore */ }

    return {};
  }
};
