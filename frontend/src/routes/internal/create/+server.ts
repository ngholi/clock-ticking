import { json } from '@sveltejs/kit';
import type { RequestHandler } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const POST: RequestHandler = async ({ request, cookies }) => {
  const token = cookies.get('access_token');
  const body = await request.json();

  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  if (token) headers['Authorization'] = `Bearer ${token}`;

  const res = await fetch(`${SPRING_API}/countdowns`, {
    method: 'POST',
    headers,
    body: JSON.stringify(body)
  });

  const data = await res.json();
  return json(data, { status: res.status });
};
