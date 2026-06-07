<script lang="ts">
  import { onMount } from 'svelte';
  import { page } from '$app/state';
  import { createCountdown } from '$lib/api.js';
  import type { Countdown, CustomLink, SocialLinks } from '$lib/api.js';
  import LinkEditor from '$lib/components/LinkEditor.svelte';
  import SocialEditor from '$lib/components/SocialEditor.svelte';

  const THEMES = [
    { key: 'dusk',             label: 'Dusk',   bg: 'linear-gradient(135deg, #07060f, #140d28)' },
    { key: 'minimal-light',    label: 'Light',  bg: '#f5f4f1' },
    { key: 'minimal-dark',     label: 'Dark',   bg: 'linear-gradient(135deg, #080810, #10101e)' },
    { key: 'gradient-sunset',  label: 'Sunset', bg: 'linear-gradient(135deg, #1a1535, #a83520, #f5a833)' },
    { key: 'gradient-ocean',   label: 'Ocean',  bg: 'linear-gradient(135deg, #010c18, #093c5c, #0a6b5c)' },
    { key: 'bold-color',       label: 'Bold',   bg: 'linear-gradient(135deg, #110328, #3b0d80, #6d28d9)' },
  ];

  let title = $state('');
  let targetDatetime = $state('');
  let timezone = $state('UTC');
  let description = $state('');
  let theme = $state('dusk');
  let customLinks = $state<CustomLink[]>([]);
  let socialLinks = $state<SocialLinks>({});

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
        description: description.trim() || undefined,
        theme,
        customLinks: customLinks.length ? customLinks : undefined,
        socialLinks: Object.values(socialLinks).some(Boolean) ? socialLinks : undefined,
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
    theme = 'dusk';
    customLinks = [];
    socialLinks = {};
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
        <div class="header-row">
          <h1>Clock Ticking</h1>
          {#if page.data.user}
            <a href="/dashboard" class="nav-link">Dashboard</a>
          {:else}
            <a href="/login" class="nav-link">Log in</a>
          {/if}
        </div>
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

        <div class="field">
          <label>Theme</label>
          <div class="theme-grid">
            {#each THEMES as t}
              <button
                type="button"
                class="theme-swatch"
                class:selected={theme === t.key}
                style="background: {t.bg}"
                onclick={() => { theme = t.key; }}
                title={t.label}
              >
                <span class="theme-swatch-name">{t.label}</span>
                {#if theme === t.key}<span class="theme-check" aria-hidden="true">✓</span>{/if}
              </button>
            {/each}
          </div>
        </div>

        <div class="field">
          <label>Custom links <span class="optional">(optional, max 5)</span></label>
          <LinkEditor bind:links={customLinks} />
        </div>

        <div class="field">
          <label>Social profiles <span class="optional">(optional)</span></label>
          <SocialEditor bind:social={socialLinks} />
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
      {:else}
        <div class="link-group">
          <label>Manage your countdown</label>
          <a href="/dashboard" class="btn-primary dashboard-btn">Go to dashboard →</a>
          <a href="/c/{created.publicSlug}/edit" class="view-link">Open editor directly</a>
        </div>
      {/if}

      <button onclick={createAnother} class="btn-secondary">Create another countdown</button>
    </div>
  </main>
{/if}

<style>
  /* ── Page shell ─────────────────────────────────────────── */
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

  /* ── Card ───────────────────────────────────────────────── */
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
    max-width: 520px;
  }

  header {
    margin-bottom: 2rem;
    text-align: center;
  }

  .header-row {
    display: flex;
    align-items: baseline;
    justify-content: center;
    gap: 1rem;
    flex-wrap: wrap;
  }

  .nav-link {
    font-size: 0.78rem;
    color: rgba(165, 180, 252, 0.6);
    text-decoration: none;
    font-weight: 500;
  }

  .nav-link:hover { color: #a5b4fc; }

  h1 {
    font-size: 1.8rem;
    font-weight: 700;
    color: #f0f0fb;
    margin: 0 0 0.4rem;
    letter-spacing: -0.02em;
  }

  .subtitle {
    color: rgba(200, 200, 220, 0.6);
    margin: 0;
    font-size: 0.9rem;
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
    font-size: 0.835rem;
    font-weight: 500;
    color: rgba(200, 200, 225, 0.75);
  }

  .req { color: #f87171; }

  .optional {
    color: rgba(200, 200, 225, 0.4);
    font-weight: 400;
  }

  input[type='text'],
  input[type='datetime-local'],
  select,
  textarea {
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 0.6rem 0.8rem;
    font-size: 0.92rem;
    font-family: inherit;
    color: #eeeef8;
    background: rgba(255, 255, 255, 0.055);
    width: 100%;
    box-sizing: border-box;
    outline: none;
    transition: border-color 0.15s, box-shadow 0.15s;
    color-scheme: dark;
  }

  input:focus,
  select:focus,
  textarea:focus {
    border-color: #818cf8;
    box-shadow: 0 0 0 3px rgba(129, 140, 248, 0.18);
  }

  textarea { resize: vertical; }

  .char-count {
    font-size: 0.72rem;
    color: rgba(200, 200, 225, 0.35);
    text-align: right;
  }

  /* ── Theme picker ───────────────────────────────────────── */
  .theme-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 0.45rem;
  }

  .theme-swatch {
    position: relative;
    height: 52px;
    border-radius: 10px;
    border: 2px solid transparent;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    padding-bottom: 0.35rem;
    transition: border-color 0.15s, transform 0.1s;
    overflow: hidden;
  }

  .theme-swatch:hover { transform: translateY(-1px); }

  .theme-swatch.selected {
    border-color: #818cf8;
    box-shadow: 0 0 0 3px rgba(129, 140, 248, 0.2);
  }

  .theme-swatch-name {
    font-size: 0.65rem;
    font-weight: 600;
    letter-spacing: 0.04em;
    color: rgba(255, 255, 255, 0.75);
    text-shadow: 0 1px 3px rgba(0, 0, 0, 0.6);
    position: relative;
    z-index: 1;
  }

  .theme-swatch[style*="#f5f4f1"] .theme-swatch-name {
    color: rgba(0, 0, 0, 0.65);
    text-shadow: none;
  }

  .theme-check {
    position: absolute;
    top: 5px;
    right: 7px;
    font-size: 0.7rem;
    color: #fff;
    font-weight: 700;
    text-shadow: 0 1px 3px rgba(0, 0, 0, 0.6);
  }

  .theme-swatch[style*="#f5f4f1"] .theme-check {
    color: #111;
    text-shadow: none;
  }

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
    background: linear-gradient(135deg, #6366f1 0%, #7c3aed 100%);
    color: #fff;
    border: none;
    border-radius: 10px;
    padding: 0.8rem 1.5rem;
    font-size: 0.96rem;
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
    transition: opacity 0.15s, transform 0.1s;
    margin-top: 0.5rem;
    box-shadow: 0 4px 24px rgba(99, 102, 241, 0.35);
  }

  .btn-primary:hover:not(:disabled) { opacity: 0.88; }
  .btn-primary:active:not(:disabled) { transform: scale(0.98); }
  .btn-primary:disabled { opacity: 0.4; cursor: not-allowed; }

  /* ── Share screen ───────────────────────────────────────── */
  .share-card { text-align: center; }

  .success-icon {
    width: 3rem;
    height: 3rem;
    background: rgba(16, 185, 129, 0.15);
    color: #6ee7b7;
    border: 1px solid rgba(16, 185, 129, 0.3);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 1.4rem;
    font-weight: 700;
    margin: 0 auto 1rem;
  }

  .link-group {
    background: rgba(255, 255, 255, 0.04);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 10px;
    padding: 1rem;
    margin-top: 1.5rem;
    text-align: left;
  }

  .link-group label {
    display: block;
    margin-bottom: 0.5rem;
    font-weight: 600;
    color: rgba(200, 200, 225, 0.8);
    font-size: 0.82rem;
    text-transform: uppercase;
    letter-spacing: 0.06em;
  }

  .link-row {
    display: flex;
    gap: 0.5rem;
  }

  .link-row input {
    flex: 1;
    font-size: 0.8rem;
    min-width: 0;
  }

  .btn-copy {
    background: rgba(99, 102, 241, 0.7);
    color: #fff;
    border: none;
    border-radius: 7px;
    padding: 0.4rem 0.9rem;
    font-size: 0.82rem;
    font-weight: 500;
    font-family: inherit;
    cursor: pointer;
    white-space: nowrap;
    flex-shrink: 0;
    transition: background 0.15s;
  }

  .btn-copy:hover { background: rgba(99, 102, 241, 0.9); }

  .view-link {
    display: inline-block;
    margin-top: 0.6rem;
    font-size: 0.8rem;
    color: #a5b4fc;
    text-decoration: none;
  }

  .view-link:hover { text-decoration: underline; }

  .warning-group {
    border-color: rgba(245, 158, 11, 0.3) !important;
    background: rgba(245, 158, 11, 0.07) !important;
  }

  .warning-banner {
    font-size: 0.8rem;
    color: #fcd34d;
    background: rgba(245, 158, 11, 0.1);
    border: 1px solid rgba(245, 158, 11, 0.25);
    border-radius: 6px;
    padding: 0.5rem 0.7rem;
    margin-bottom: 0.6rem;
  }

  .dashboard-btn {
    display: block;
    text-decoration: none;
    text-align: center;
    margin-bottom: 0.6rem;
  }

  .btn-secondary {
    background: transparent;
    color: rgba(200, 200, 225, 0.5);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 10px;
    padding: 0.65rem 1.25rem;
    font-size: 0.9rem;
    font-family: inherit;
    cursor: pointer;
    margin-top: 1.5rem;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-secondary:hover {
    border-color: rgba(255, 255, 255, 0.2);
    color: rgba(200, 200, 225, 0.8);
  }
</style>
