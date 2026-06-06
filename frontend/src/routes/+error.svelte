<script lang="ts">
  import { page } from '$app/state';
</script>

<svelte:head>
  <title>{page.status} — Clock Ticking</title>
</svelte:head>

<main class="error-page">
  <div class="error-card">
    <p class="status-code">{page.status}</p>
    <h1>
      {#if page.status === 404}Not found
      {:else if page.status === 403}Access denied
      {:else}Something went wrong
      {/if}
    </h1>
    <p class="message">
      {#if page.status === 404}
        That countdown doesn't exist or may have been deleted.
      {:else if page.status === 403}
        {page.error?.message ?? 'You do not have permission to access this page.'}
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
    background: linear-gradient(160deg, #080810 0%, #12102a 55%, #0c1828 100%);
    padding: 2rem;
    box-sizing: border-box;
  }

  .error-card {
    text-align: center;
    max-width: 420px;
  }

  .status-code {
    font-size: 6rem;
    font-weight: 800;
    color: rgba(255, 255, 255, 0.06);
    margin: 0 0 0.1rem;
    line-height: 1;
    letter-spacing: -0.04em;
  }

  h1 {
    font-size: 1.5rem;
    font-weight: 700;
    color: #eeeef8;
    margin: 0 0 0.75rem;
    letter-spacing: -0.02em;
  }

  .message {
    color: rgba(200, 200, 225, 0.55);
    margin: 0 0 2rem;
    font-size: 0.93rem;
    line-height: 1.6;
  }

  .home-link {
    color: #a5b4fc;
    text-decoration: none;
    font-weight: 500;
    font-size: 0.93rem;
  }

  .home-link:hover { text-decoration: underline; }
</style>
