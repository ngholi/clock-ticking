import { json } from '@sveltejs/kit';
import type { RequestHandler } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const PUT: RequestHandler = async ({ request, cookies, params }) => {
  const token = cookies.get('access_token');
  const body = await request.json();

  const res = await fetch(`${SPRING_API}/countdowns/${params.slug}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify(body)
  });

  const data = await res.json();
  return json(data, { status: res.status });
};

export const DELETE: RequestHandler = async ({ cookies, params }) => {
  const token = cookies.get('access_token');

  const res = await fetch(`${SPRING_API}/countdowns/${params.slug}`, {
    method: 'DELETE',
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  });

  return new Response(null, { status: res.status });
};
