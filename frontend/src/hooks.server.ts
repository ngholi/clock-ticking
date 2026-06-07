import type { Handle } from '@sveltejs/kit';

const SPRING_API = 'http://localhost:8080/api/v1';

export const handle: Handle = async ({ event, resolve }) => {
  event.locals.user = null;

  const token = event.cookies.get('access_token');
  if (token) {
    try {
      const res = await fetch(`${SPRING_API}/auth/me`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      if (res.ok) {
        const data = await res.json();
        event.locals.user = { email: data.email };
      }
    } catch {
      // backend unreachable — treat as unauthenticated
    }
  }

  return resolve(event);
};
