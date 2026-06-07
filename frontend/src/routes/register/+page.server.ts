import { fail, redirect } from '@sveltejs/kit';
import type { Actions, PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = ({ locals }) => {
  if (locals.user) redirect(303, '/');
  return {};
};

export const actions: Actions = {
  default: async ({ request }) => {
    const data = await request.formData();
    const email = String(data.get('email') ?? '');
    const password = String(data.get('password') ?? '');

    if (!email || !password) {
      return fail(400, { error: 'Email and password are required.' });
    }
    if (password.length < 8) {
      return fail(400, { error: 'Password must be at least 8 characters.' });
    }

    let res: Response;
    try {
      res = await fetch(`${SPRING_API}/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password })
      });
    } catch {
      return fail(503, { error: 'Could not reach the server. Please try again.' });
    }

    if (res.status === 409) return fail(409, { error: 'An account with this email already exists.' });
    if (!res.ok) return fail(500, { error: 'Something went wrong. Please try again.' });

    return { success: true, email };
  }
};
