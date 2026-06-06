import { error } from '@sveltejs/kit';
import type { PageServerLoad } from './$types';

const SPRING_API = 'http://localhost:8080/api/v1';

export const load: PageServerLoad = async ({ params }) => {
  let res: Response;
  try {
    res = await fetch(`${SPRING_API}/countdowns/${params.slug}`);
  } catch {
    throw error(503, 'Could not reach the server. Please try again later.');
  }

  if (res.status === 404) {
    throw error(404, 'Countdown not found');
  }
  if (!res.ok) {
    throw error(500, 'Failed to load countdown');
  }

  const countdown = await res.json();
  return { countdown };
};
