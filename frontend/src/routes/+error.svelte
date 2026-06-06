<script lang="ts">
  import { page } from '$app/state';
</script>

<svelte:head>
  <title>{page.status} — Clock Ticking</title>
</svelte:head>

<main class="error-page">
  <div class="error-card">
    <p class="status-code">{page.status}</p>
    <h1>{page.status === 404 ? 'Not found' : 'Something went wrong'}</h1>
    <p class="message">
      {#if page.status === 404}
        That countdown doesn't exist or may have been deleted.
      {:else}
        {page.error?.message ?? 'An unexpected error occurred.'}
      {/if}
    </p>
    <a href="/" class="home-link">← Back to homepage</a>
  </div>
</main>

<style>
  .error-page {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #f8fafc;
    padding: 2rem;
    box-sizing: border-box;
  }

  .error-card {
    text-align: center;
    max-width: 400px;
  }

  .status-code {
    font-size: 5rem;
    font-weight: 800;
    color: #e5e7eb;
    margin: 0 0 0.25rem;
    line-height: 1;
  }

  h1 {
    font-size: 1.5rem;
    font-weight: 700;
    color: #111827;
    margin: 0 0 0.75rem;
  }

  .message {
    color: #6b7280;
    margin: 0 0 1.5rem;
    font-size: 0.95rem;
  }

  .home-link {
    color: #6366f1;
    text-decoration: none;
    font-weight: 500;
    font-size: 0.95rem;
  }

  .home-link:hover {
    text-decoration: underline;
  }
</style>
