<script lang="ts">
  import type { PageData } from './$types';

  let { data }: { data: PageData } = $props();

  const errorMessages: Record<string, string> = {
    missing: 'No verification token was found in this link.',
    expired: 'This verification link has expired. Links are valid for 24 hours.',
    invalid: 'This verification link is invalid or has already been used.',
    server: 'Could not reach the server. Please try again later.'
  };
</script>

<svelte:head>
  <title>Verify email — Clock Ticking</title>
</svelte:head>

<main class="page">
  <div class="card">
    <a href="/" class="wordmark">Clock Ticking</a>

    {#if data.success}
      <div class="icon success-icon" aria-hidden="true">✓</div>
      <h1>Email verified</h1>
      <p class="subtitle">Your account is active. You can now log in.</p>
      <a href="/login" class="btn-primary">Log in</a>
    {:else}
      <div class="icon error-icon" aria-hidden="true">✕</div>
      <h1>Verification failed</h1>
      <p class="subtitle">{errorMessages[data.error ?? 'invalid']}</p>
      <a href="/register" class="btn-primary">Create a new account</a>
      <p class="footer-link">Already verified? <a href="/login">Log in</a></p>
    {/if}
  </div>
</main>

<style>
  .page {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 2.5rem 1rem;
    background: linear-gradient(160deg, #080810 0%, #12102a 55%, #0c1828 100%);
    box-sizing: border-box;
    position: relative;
    overflow: hidden;
  }

  .page::before {
    content: '';
    position: absolute;
    inset: 0;
    background:
      radial-gradient(ellipse 65% 45% at 20% 15%, rgba(99, 102, 241, 0.12) 0%, transparent 70%),
      radial-gradient(ellipse 55% 40% at 80% 85%, rgba(139, 92, 246, 0.1) 0%, transparent 70%);
    pointer-events: none;
  }

  .card {
    position: relative;
    z-index: 1;
    background: rgba(255, 255, 255, 0.035);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 20px;
    backdrop-filter: blur(24px);
    -webkit-backdrop-filter: blur(24px);
    box-shadow:
      0 24px 80px rgba(0, 0, 0, 0.5),
      inset 0 1px 0 rgba(255, 255, 255, 0.07);
    padding: 2.5rem 2rem;
    width: 100%;
    max-width: 400px;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 0.6rem;
  }

  .wordmark {
    font-size: 0.8rem;
    font-weight: 600;
    color: rgba(165, 180, 252, 0.7);
    text-decoration: none;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    margin-bottom: 0.75rem;
  }

  .wordmark:hover { color: #a5b4fc; }

  .icon {
    width: 56px;
    height: 56px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 1.5rem;
    font-weight: 700;
    margin-bottom: 0.25rem;
  }

  .success-icon {
    background: rgba(34, 197, 94, 0.15);
    border: 1px solid rgba(34, 197, 94, 0.3);
    color: #86efac;
  }

  .error-icon {
    background: rgba(220, 38, 38, 0.12);
    border: 1px solid rgba(220, 38, 38, 0.3);
    color: #fca5a5;
  }

  h1 {
    font-size: 1.6rem;
    font-weight: 700;
    color: #f0f0fb;
    margin: 0;
    letter-spacing: -0.02em;
  }

  .subtitle {
    color: rgba(200, 200, 220, 0.6);
    margin: 0 0 0.6rem;
    font-size: 0.9rem;
    line-height: 1.6;
  }

  .btn-primary {
    display: block;
    width: 100%;
    box-sizing: border-box;
    background: linear-gradient(135deg, #6366f1 0%, #7c3aed 100%);
    color: #fff;
    border: none;
    border-radius: 10px;
    padding: 0.8rem 1.5rem;
    font-size: 0.96rem;
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
    text-decoration: none;
    text-align: center;
    transition: opacity 0.15s, transform 0.1s;
    box-shadow: 0 4px 24px rgba(99, 102, 241, 0.35);
    margin-top: 0.25rem;
  }

  .btn-primary:hover { opacity: 0.88; }
  .btn-primary:active { transform: scale(0.98); }

  .footer-link {
    margin: 0.5rem 0 0;
    font-size: 0.85rem;
    color: rgba(200, 200, 225, 0.45);
  }

  .footer-link a {
    color: #a5b4fc;
    text-decoration: none;
  }

  .footer-link a:hover { text-decoration: underline; }
</style>
