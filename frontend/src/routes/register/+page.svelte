<script lang="ts">
  import { enhance } from '$app/forms';
  import type { ActionData } from './$types';

  let { form }: { form: ActionData } = $props();
  let submitting = $state(false);
</script>

<svelte:head>
  <title>Create account — Clock Ticking</title>
</svelte:head>

<main class="page">
  <div class="card">
    {#if form?.success}
      <div class="success-state">
        <div class="success-icon" aria-hidden="true">✉</div>
        <h1>Check your inbox</h1>
        <p class="subtitle">
          We sent a verification link to <strong>{form.email}</strong>.
          Click it to activate your account, then log in.
        </p>
        <a href="/login" class="btn-primary">Go to log in</a>
      </div>
    {:else}
      <header>
        <a href="/" class="wordmark">Clock Ticking</a>
        <h1>Create account</h1>
        <p class="subtitle">Start building shareable countdowns</p>
      </header>

      <form
        method="POST"
        use:enhance={() => {
          submitting = true;
          return async ({ update }) => {
            submitting = false;
            await update();
          };
        }}
      >
        <div class="field">
          <label for="email">Email</label>
          <input
            id="email"
            name="email"
            type="email"
            placeholder="you@example.com"
            autocomplete="email"
            required
          />
        </div>

        <div class="field">
          <label for="password">Password</label>
          <input
            id="password"
            name="password"
            type="password"
            placeholder="Min. 8 characters"
            autocomplete="new-password"
            minlength="8"
            required
          />
        </div>

        {#if form?.error}
          <p class="error" role="alert">{form.error}</p>
        {/if}

        <button type="submit" class="btn-primary" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Create account'}
        </button>
      </form>

      <p class="footer-link">
        Already have an account? <a href="/login">Log in</a>
      </p>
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
  }

  /* ── Success state ──────────────────────────────────────── */
  .success-state {
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 0.75rem;
  }

  .success-icon {
    font-size: 2.5rem;
    line-height: 1;
    margin-bottom: 0.25rem;
  }

  /* ── Form state ─────────────────────────────────────────── */
  header {
    margin-bottom: 2rem;
    text-align: center;
  }

  .wordmark {
    display: inline-block;
    font-size: 0.8rem;
    font-weight: 600;
    color: rgba(165, 180, 252, 0.7);
    text-decoration: none;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    margin-bottom: 1rem;
  }

  .wordmark:hover { color: #a5b4fc; }

  h1 {
    font-size: 1.6rem;
    font-weight: 700;
    color: #f0f0fb;
    margin: 0 0 0.35rem;
    letter-spacing: -0.02em;
  }

  .subtitle {
    color: rgba(200, 200, 220, 0.55);
    margin: 0;
    font-size: 0.88rem;
    line-height: 1.6;
  }

  .subtitle strong {
    color: rgba(200, 200, 220, 0.85);
    font-weight: 600;
  }

  form {
    display: flex;
    flex-direction: column;
    gap: 1.1rem;
  }

  .field {
    display: flex;
    flex-direction: column;
    gap: 0.35rem;
  }

  label {
    font-size: 0.835rem;
    font-weight: 500;
    color: rgba(200, 200, 225, 0.75);
  }

  input {
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 0.65rem 0.85rem;
    font-size: 0.92rem;
    font-family: inherit;
    color: #eeeef8;
    background: rgba(255, 255, 255, 0.055);
    width: 100%;
    box-sizing: border-box;
    outline: none;
    transition: border-color 0.15s, box-shadow 0.15s;
  }

  input:focus {
    border-color: #818cf8;
    box-shadow: 0 0 0 3px rgba(129, 140, 248, 0.18);
  }

  input::placeholder { color: rgba(200, 200, 225, 0.25); }

  .error {
    color: #fca5a5;
    font-size: 0.875rem;
    background: rgba(220, 38, 38, 0.12);
    border: 1px solid rgba(220, 38, 38, 0.3);
    border-radius: 8px;
    padding: 0.6rem 0.8rem;
    margin: 0;
  }

  .btn-primary {
    display: block;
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
    margin-top: 0.25rem;
    box-shadow: 0 4px 24px rgba(99, 102, 241, 0.35);
    width: 100%;
    box-sizing: border-box;
  }

  .btn-primary:hover:not(:disabled) { opacity: 0.88; }
  .btn-primary:active:not(:disabled) { transform: scale(0.98); }
  .btn-primary:disabled { opacity: 0.45; cursor: not-allowed; }

  .footer-link {
    margin: 1.5rem 0 0;
    text-align: center;
    font-size: 0.85rem;
    color: rgba(200, 200, 225, 0.45);
  }

  .footer-link a {
    color: #a5b4fc;
    text-decoration: none;
  }

  .footer-link a:hover { text-decoration: underline; }
</style>
