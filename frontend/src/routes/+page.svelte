<script lang="ts">
  import { onMount } from 'svelte';
  import { createCountdown } from '$lib/api.js';
  import type { Countdown } from '$lib/api.js';

  let title = $state('');
  let targetDatetime = $state('');
  let timezone = $state('UTC');
  let description = $state('');

  let submitting = $state(false);
  let formError = $state('');
  let created = $state<Countdown | null>(null);

  let timezones = $state<string[]>(['UTC']);
  let minDatetime = $state('');
  let copyShareMsg = $state('Copy');
  let copyEditMsg = $state('Copy');

  onMount(() => {
    timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;

    if ('supportedValuesOf' in Intl) {
      timezones = (Intl as any).supportedValuesOf('timeZone') as string[];
    } else {
      timezones = [
        'UTC', 'America/New_York', 'America/Chicago', 'America/Denver', 'America/Los_Angeles',
        'Europe/London', 'Europe/Paris', 'Europe/Berlin', 'Europe/Moscow',
        'Asia/Dubai', 'Asia/Kolkata', 'Asia/Ho_Chi_Minh', 'Asia/Singapore',
        'Asia/Tokyo', 'Asia/Seoul', 'Australia/Sydney', 'Pacific/Auckland'
      ];
    }

    const min = new Date(Date.now() + 60_000);
    minDatetime = min.toISOString().slice(0, 16);
  });

  async function handleSubmit(e: SubmitEvent) {
    e.preventDefault();
    formError = '';
    submitting = true;
    try {
      const dt = targetDatetime.length === 16 ? targetDatetime + ':00' : targetDatetime;
      created = await createCountdown({
        title: title.trim(),
        targetDatetime: dt,
        timezone,
        description: description.trim() || undefined
      });
    } catch (err) {
      formError = (err as Error).message || 'Something went wrong. Please try again.';
    } finally {
      submitting = false;
    }
  }

  function shareUrl(): string {
    return `${window.location.origin}/c/${created!.publicSlug}`;
  }

  function editUrl(): string {
    return `${window.location.origin}/c/${created!.publicSlug}/edit?token=${created!.editToken}`;
  }

  async function copyShare() {
    try {
      await navigator.clipboard.writeText(shareUrl());
      copyShareMsg = 'Copied!';
    } catch {
      copyShareMsg = 'Failed';
    }
    setTimeout(() => { copyShareMsg = 'Copy'; }, 2000);
  }

  async function copyEdit() {
    try {
      await navigator.clipboard.writeText(editUrl());
      copyEditMsg = 'Copied!';
    } catch {
      copyEditMsg = 'Failed';
    }
    setTimeout(() => { copyEditMsg = 'Copy'; }, 2000);
  }

  function createAnother() {
    created = null;
    title = '';
    targetDatetime = '';
    description = '';
    formError = '';
    copyShareMsg = 'Copy';
    copyEditMsg = 'Copy';
  }
</script>

<svelte:head>
  <title>Clock Ticking — Create a Countdown</title>
  <meta name="description" content="Create a shareable countdown page for any event." />
</svelte:head>

{#if !created}
  <main class="page">
    <div class="card">
      <header>
        <h1>Clock Ticking</h1>
        <p class="subtitle">Create a shareable countdown page</p>
      </header>

      <form onsubmit={handleSubmit} novalidate>
        <div class="field">
          <label for="title">
            Title <span class="req" aria-hidden="true">*</span>
          </label>
          <input
            id="title"
            type="text"
            bind:value={title}
            placeholder="My Wedding Day"
            maxlength="100"
            required
            autocomplete="off"
          />
          <span class="char-count">{title.length}/100</span>
        </div>

        <div class="field">
          <label for="targetDatetime">
            Target Date &amp; Time <span class="req" aria-hidden="true">*</span>
          </label>
          <input
            id="targetDatetime"
            type="datetime-local"
            bind:value={targetDatetime}
            min={minDatetime}
            required
          />
        </div>

        <div class="field">
          <label for="timezone">Timezone</label>
          <select id="timezone" bind:value={timezone}>
            {#each timezones as tz}
              <option value={tz} selected={tz === timezone}>{tz}</option>
            {/each}
          </select>
        </div>

        <div class="field">
          <label for="description">
            Description <span class="optional">(optional)</span>
          </label>
          <textarea
            id="description"
            bind:value={description}
            placeholder="A short description shown on your countdown page..."
            maxlength="300"
            rows="3"
          ></textarea>
          <span class="char-count">{description.length}/300</span>
        </div>

        {#if formError}
          <p class="error" role="alert">{formError}</p>
        {/if}

        <button type="submit" class="btn-primary" disabled={submitting || !title.trim() || !targetDatetime}>
          {submitting ? 'Creating…' : 'Create Countdown'}
        </button>
      </form>
    </div>
  </main>
{:else}
  <main class="page">
    <div class="card share-card">
      <div class="success-icon" aria-hidden="true">✓</div>
      <h1>Countdown Created!</h1>
      <p class="subtitle">Share the link below with your audience.</p>

      <div class="link-group">
        <label>Public share link</label>
        <div class="link-row">
          <input type="text" readonly value={shareUrl()} />
          <button onclick={copyShare} class="btn-copy">{copyShareMsg}</button>
        </div>
        <a href="/c/{created.publicSlug}" target="_blank" rel="noopener" class="view-link">
          Open countdown &rarr;
        </a>
      </div>

      {#if created.editToken}
        <div class="link-group warning-group">
          <label>Edit link</label>
          <div class="warning-banner" role="alert">
            ⚠ Save this link — it's the only way to edit your countdown later.
          </div>
          <div class="link-row">
            <input type="text" readonly value={editUrl()} />
            <button onclick={copyEdit} class="btn-copy">{copyEditMsg}</button>
          </div>
        </div>
      {/if}

      <button onclick={createAnother} class="btn-secondary">Create another countdown</button>
    </div>
  </main>
{/if}

<style>
  .page {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 2rem 1rem;
    background: #f8fafc;
    box-sizing: border-box;
  }

  .card {
    background: #ffffff;
    border-radius: 12px;
    box-shadow: 0 1px 3px rgba(0,0,0,0.08), 0 8px 24px rgba(0,0,0,0.06);
    padding: 2.5rem 2rem;
    width: 100%;
    max-width: 520px;
  }

  header {
    margin-bottom: 2rem;
    text-align: center;
  }

  h1 {
    font-size: 1.75rem;
    font-weight: 700;
    color: #111827;
    margin: 0 0 0.4rem;
  }

  .subtitle {
    color: #6b7280;
    margin: 0;
    font-size: 0.95rem;
  }

  form {
    display: flex;
    flex-direction: column;
    gap: 1.2rem;
  }

  .field {
    display: flex;
    flex-direction: column;
    gap: 0.35rem;
    position: relative;
  }

  label {
    font-size: 0.875rem;
    font-weight: 500;
    color: #374151;
  }

  .req {
    color: #ef4444;
  }

  .optional {
    color: #9ca3af;
    font-weight: 400;
  }

  input[type="text"],
  input[type="datetime-local"],
  select,
  textarea {
    border: 1px solid #d1d5db;
    border-radius: 6px;
    padding: 0.55rem 0.75rem;
    font-size: 0.95rem;
    font-family: inherit;
    color: #111827;
    background: #fff;
    width: 100%;
    box-sizing: border-box;
    transition: border-color 0.15s, box-shadow 0.15s;
    outline: none;
  }

  input:focus,
  select:focus,
  textarea:focus {
    border-color: #6366f1;
    box-shadow: 0 0 0 3px rgba(99,102,241,0.12);
  }

  textarea {
    resize: vertical;
  }

  .char-count {
    font-size: 0.75rem;
    color: #9ca3af;
    text-align: right;
  }

  .error {
    color: #dc2626;
    font-size: 0.875rem;
    background: #fef2f2;
    border: 1px solid #fecaca;
    border-radius: 6px;
    padding: 0.6rem 0.8rem;
    margin: 0;
  }

  .btn-primary {
    background: #6366f1;
    color: #fff;
    border: none;
    border-radius: 8px;
    padding: 0.75rem 1.5rem;
    font-size: 1rem;
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
    transition: background 0.15s, transform 0.1s;
    margin-top: 0.5rem;
  }

  .btn-primary:hover:not(:disabled) {
    background: #4f46e5;
  }

  .btn-primary:active:not(:disabled) {
    transform: scale(0.98);
  }

  .btn-primary:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  /* Share screen */
  .share-card {
    text-align: center;
  }

  .success-icon {
    width: 3rem;
    height: 3rem;
    background: #d1fae5;
    color: #065f46;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 1.4rem;
    font-weight: 700;
    margin: 0 auto 1rem;
  }

  .link-group {
    background: #f9fafb;
    border: 1px solid #e5e7eb;
    border-radius: 8px;
    padding: 1rem;
    margin-top: 1.5rem;
    text-align: left;
  }

  .link-group label {
    display: block;
    margin-bottom: 0.5rem;
    font-weight: 600;
    color: #374151;
  }

  .link-row {
    display: flex;
    gap: 0.5rem;
  }

  .link-row input {
    flex: 1;
    font-size: 0.82rem;
    color: #374151;
    background: #fff;
    min-width: 0;
  }

  .btn-copy {
    background: #6366f1;
    color: #fff;
    border: none;
    border-radius: 6px;
    padding: 0.4rem 0.9rem;
    font-size: 0.85rem;
    font-weight: 500;
    font-family: inherit;
    cursor: pointer;
    white-space: nowrap;
    flex-shrink: 0;
    transition: background 0.15s;
  }

  .btn-copy:hover {
    background: #4f46e5;
  }

  .view-link {
    display: inline-block;
    margin-top: 0.6rem;
    font-size: 0.82rem;
    color: #6366f1;
    text-decoration: none;
  }

  .view-link:hover {
    text-decoration: underline;
  }

  .warning-group {
    border-color: #fde68a;
    background: #fffbeb;
  }

  .warning-banner {
    font-size: 0.82rem;
    color: #92400e;
    background: #fef3c7;
    border: 1px solid #fde68a;
    border-radius: 5px;
    padding: 0.5rem 0.7rem;
    margin-bottom: 0.6rem;
  }

  .btn-secondary {
    background: transparent;
    color: #6b7280;
    border: 1px solid #d1d5db;
    border-radius: 8px;
    padding: 0.65rem 1.25rem;
    font-size: 0.9rem;
    font-family: inherit;
    cursor: pointer;
    margin-top: 1.5rem;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-secondary:hover {
    border-color: #9ca3af;
    color: #374151;
  }
</style>
