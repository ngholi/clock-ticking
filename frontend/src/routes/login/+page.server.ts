import { fail, redirect } from '@sveltejs/kit';
import type { Actions, PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = ({ locals }) => {
  if (locals.user) redirect(303, '/');
  return {};
};

export const actions: Actions = {
  default: async ({ request, cookies }) => {
    const data = await request.formData();
    const email = String(data.get('email') ?? '');
    const password = String(data.get('password') ?? '');

    if (!email || !password) {
      return fail(400, { error: 'Email and password are required.' });
    }

    let res: Response;
    try {
      res = await fetch(`${SPRING_API}/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password })
      });
    } catch {
      return fail(503, { error: 'Could not reach the server. Please try again.' });
    }

    if (res.status === 401) return fail(401, { error: 'Invalid email or password.' });
    if (res.status === 403) return fail(403, { error: 'Email not verified. Please check your inbox.' });
    if (!res.ok) return fail(500, { error: 'Something went wrong. Please try again.' });

    const { accessToken } = await res.json();
    cookies.set('access_token', accessToken, {
      path: '/',
      httpOnly: true,
      sameSite: 'lax',
      maxAge: 15 * 60
    });

    redirect(303, '/');
  }
};
