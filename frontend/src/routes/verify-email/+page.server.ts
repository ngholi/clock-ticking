import { redirect } from '@sveltejs/kit';
import type { PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = async ({ url, locals }) => {
  if (locals.user) redirect(303, '/dashboard');

  const token = url.searchParams.get('token');
  if (!token) {
    return { success: false, error: 'missing' as const };
  }

  let res: Response;
  try {
    res = await fetch(`${SPRING_API}/auth/verify-email?token=${encodeURIComponent(token)}`, {
      method: 'POST'
    });
  } catch {
    return { success: false, error: 'server' as const };
  }

  if (res.ok) return { success: true, error: null };
  if (res.status === 400) return { success: false, error: 'expired' as const };
  return { success: false, error: 'invalid' as const };
};
