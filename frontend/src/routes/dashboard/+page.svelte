<script lang="ts">
  import { enhance } from '$app/forms';
  import type { PageData } from './$types';

  let { data }: { data: PageData } = $props();

  type Countdown = {
    publicSlug: string;
    title: string;
    targetDatetime: string;
    timezone: string;
    theme: string;
    description: string | null;
  };

  function daysRemaining(iso: string, tz: string): number {
    const target = new Date(iso).getTime();
    const now = Date.now();
    return Math.ceil((target - now) / (1000 * 60 * 60 * 24));
  }

  function formatDate(iso: string, tz: string): string {
    return new Date(iso).toLocaleDateString('en-US', {
      timeZone: tz,
      year: 'numeric',
      month: 'short',
      day: 'numeric'
    });
  }

  const THEME_COLORS: Record<string, string> = {
    dusk: '#7c3aed',
    'minimal-light': '#6b7280',
    'minimal-dark': '#374151',
    'gradient-sunset': '#d97706',
    'gradient-ocean': '#0891b2',
    'bold-color': '#7c3aed'
  };

  let deletingSlug = $state<string | null>(null);
  let confirmSlug = $state<string | null>(null);

  let copyMessages = $state<Record<string, string>>({});
  async function copyShare(slug: string) {
    const url = `${window.location.origin}/c/${slug}`;
    try {
      await navigator.clipboard.writeText(url);
      copyMessages[slug] = 'Copied!';
    } catch {
      copyMessages[slug] = 'Failed';
    }
    setTimeout(() => { delete copyMessages[slug]; }, 2000);
  }
</script>

<svelte:head>
  <title>Dashboard — Clock Ticking</title>
</svelte:head>

<div class="page">
  <header class="topbar">
    <a href="/" class="wordmark">Clock Ticking</a>
    <div class="topbar-right">
      <span class="email">{data.user?.email}</span>
      <form method="POST" action="?/logout" use:enhance>
        <button type="submit" class="btn-logout">Log out</button>
      </form>
    </div>
  </header>

  <main class="content">
    <div class="page-header">
      <h1>Your Countdowns</h1>
      <a href="/" class="btn-create">+ New countdown</a>
    </div>

    {#if !data.countdowns || data.countdowns.length === 0}
      <div class="empty-state">
        <div class="empty-icon" aria-hidden="true">⏳</div>
        <p class="empty-title">No countdowns yet</p>
        <p class="empty-sub">Create your first countdown and it will appear here.</p>
        <a href="/" class="btn-primary">Create a countdown</a>
      </div>
    {:else}
      <div class="grid">
        {#each data.countdowns as c (c.publicSlug)}
          {@const days = daysRemaining(c.targetDatetime, c.timezone)}
          {@const expired = days <= 0}
          <div class="card" class:expired>
            <div class="card-top">
              <span class="theme-dot" style="background: {THEME_COLORS[c.theme] ?? '#6366f1'}"></span>
              <span class="theme-label">{c.theme}</span>
              <span class="status-badge" class:active={!expired} class:done={expired}>
                {expired ? 'Ended' : 'Active'}
              </span>
            </div>

            <h2 class="card-title">{c.title}</h2>

            <p class="card-date">
              {formatDate(c.targetDatetime, c.timezone)}
              {#if !expired}
                <span class="days-chip">{days}d left</span>
              {/if}
            </p>

            {#if c.description}
              <p class="card-desc">{c.description}</p>
            {/if}

            <div class="card-actions">
              <a href="/c/{c.publicSlug}" target="_blank" rel="noopener" class="btn-action">
                View
              </a>
              <a href="/c/{c.publicSlug}/edit" class="btn-action">
                Edit
              </a>
              <button
                class="btn-action"
                onclick={() => copyShare(c.publicSlug)}
              >
                {copyMessages[c.publicSlug] ?? 'Copy link'}
              </button>
              <button
                class="btn-action danger"
                onclick={() => { confirmSlug = c.publicSlug; }}
              >
                Delete
              </button>
            </div>
          </div>
        {/each}
      </div>
    {/if}
  </main>
</div>

{#if confirmSlug}
  {@const target = (data.countdowns as Countdown[]).find(c => c.publicSlug === confirmSlug)}
  <div class="modal-overlay" role="dialog" aria-modal="true" aria-labelledby="del-title">
    <div class="modal">
      <h3 id="del-title">Delete "{target?.title}"?</h3>
      <p>This is permanent and cannot be undone.</p>
      <div class="modal-actions">
        <button
          class="btn-secondary"
          onclick={() => { confirmSlug = null; }}
          disabled={!!deletingSlug}
        >
          Cancel
        </button>
        <form
          method="POST"
          action="?/delete"
          use:enhance={({ formData }) => {
            formData.set('slug', confirmSlug ?? '');
            deletingSlug = confirmSlug;
            return async ({ update }) => {
              await update({ reset: false });
              deletingSlug = null;
              confirmSlug = null;
            };
          }}
        >
          <input type="hidden" name="slug" value={confirmSlug} />
          <button type="submit" class="btn-danger" disabled={!!deletingSlug}>
            {deletingSlug ? 'Deleting…' : 'Delete'}
          </button>
        </form>
      </div>
    </div>
  </div>
{/if}

<style>
  .page {
    min-height: 100vh;
    background: linear-gradient(160deg, #080810 0%, #12102a 55%, #0c1828 100%);
    color: #eeeef8;
  }

  /* ── Topbar ─────────────────────────────────────────────── */
  .topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 2rem;
    height: 56px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.07);
    background: rgba(0, 0, 0, 0.2);
  }

  .wordmark {
    font-size: 0.82rem;
    font-weight: 700;
    color: rgba(165, 180, 252, 0.7);
    text-decoration: none;
    letter-spacing: 0.06em;
    text-transform: uppercase;
  }

  .wordmark:hover { color: #a5b4fc; }

  .topbar-right {
    display: flex;
    align-items: center;
    gap: 1rem;
  }

  .email {
    font-size: 0.82rem;
    color: rgba(200, 200, 225, 0.45);
  }

  .btn-logout {
    background: transparent;
    color: rgba(200, 200, 225, 0.55);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 7px;
    padding: 0.35rem 0.85rem;
    font-size: 0.8rem;
    font-family: inherit;
    cursor: pointer;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-logout:hover {
    border-color: rgba(255, 255, 255, 0.22);
    color: rgba(200, 200, 225, 0.85);
  }

  /* ── Content ────────────────────────────────────────────── */
  .content {
    max-width: 1100px;
    margin: 0 auto;
    padding: 2.5rem 1.5rem;
  }

  .page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 2rem;
  }

  h1 {
    font-size: 1.5rem;
    font-weight: 700;
    color: #f0f0fb;
    margin: 0;
    letter-spacing: -0.02em;
  }

  .btn-create {
    background: linear-gradient(135deg, #6366f1 0%, #7c3aed 100%);
    color: #fff;
    text-decoration: none;
    border-radius: 9px;
    padding: 0.55rem 1.2rem;
    font-size: 0.88rem;
    font-weight: 600;
    box-shadow: 0 4px 20px rgba(99, 102, 241, 0.3);
    transition: opacity 0.15s;
  }

  .btn-create:hover { opacity: 0.88; }

  /* ── Empty state ────────────────────────────────────────── */
  .empty-state {
    text-align: center;
    padding: 5rem 1rem;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 0.75rem;
  }

  .empty-icon { font-size: 2.5rem; line-height: 1; }

  .empty-title {
    font-size: 1.1rem;
    font-weight: 600;
    color: rgba(200, 200, 225, 0.75);
    margin: 0;
  }

  .empty-sub {
    font-size: 0.88rem;
    color: rgba(200, 200, 225, 0.4);
    margin: 0;
  }

  .btn-primary {
    margin-top: 0.5rem;
    background: linear-gradient(135deg, #6366f1 0%, #7c3aed 100%);
    color: #fff;
    text-decoration: none;
    border-radius: 10px;
    padding: 0.7rem 1.5rem;
    font-size: 0.9rem;
    font-weight: 600;
    box-shadow: 0 4px 20px rgba(99, 102, 241, 0.3);
  }

  /* ── Grid ───────────────────────────────────────────────── */
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
    gap: 1.25rem;
  }

  /* ── Card ───────────────────────────────────────────────── */
  .card {
    background: rgba(255, 255, 255, 0.04);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 14px;
    padding: 1.25rem;
    display: flex;
    flex-direction: column;
    gap: 0.5rem;
    transition: border-color 0.15s;
  }

  .card:hover { border-color: rgba(255, 255, 255, 0.14); }
  .card.expired { opacity: 0.6; }

  .card-top {
    display: flex;
    align-items: center;
    gap: 0.45rem;
    margin-bottom: 0.25rem;
  }

  .theme-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }

  .theme-label {
    font-size: 0.7rem;
    color: rgba(200, 200, 225, 0.4);
    text-transform: capitalize;
    flex: 1;
  }

  .status-badge {
    font-size: 0.65rem;
    font-weight: 600;
    border-radius: 999px;
    padding: 0.15rem 0.55rem;
    letter-spacing: 0.04em;
    text-transform: uppercase;
  }

  .status-badge.active {
    background: rgba(16, 185, 129, 0.12);
    color: #6ee7b7;
    border: 1px solid rgba(16, 185, 129, 0.25);
  }

  .status-badge.done {
    background: rgba(100, 100, 120, 0.12);
    color: rgba(200, 200, 225, 0.4);
    border: 1px solid rgba(100, 100, 120, 0.2);
  }

  .card-title {
    font-size: 1.05rem;
    font-weight: 700;
    color: #eeeef8;
    margin: 0;
    letter-spacing: -0.01em;
    line-height: 1.3;
  }

  .card-date {
    font-size: 0.8rem;
    color: rgba(200, 200, 225, 0.5);
    margin: 0;
    display: flex;
    align-items: center;
    gap: 0.5rem;
  }

  .days-chip {
    background: rgba(99, 102, 241, 0.12);
    color: #a5b4fc;
    border: 1px solid rgba(99, 102, 241, 0.2);
    border-radius: 999px;
    padding: 0.1rem 0.5rem;
    font-size: 0.68rem;
    font-weight: 600;
  }

  .card-desc {
    font-size: 0.8rem;
    color: rgba(200, 200, 225, 0.4);
    margin: 0;
    line-height: 1.5;
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .card-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 0.4rem;
    margin-top: 0.5rem;
  }

  .btn-action {
    background: rgba(255, 255, 255, 0.06);
    color: rgba(200, 200, 225, 0.75);
    border: 1px solid rgba(255, 255, 255, 0.09);
    border-radius: 7px;
    padding: 0.35rem 0.75rem;
    font-size: 0.78rem;
    font-weight: 500;
    font-family: inherit;
    cursor: pointer;
    text-decoration: none;
    transition: background 0.12s, color 0.12s;
    white-space: nowrap;
  }

  .btn-action:hover {
    background: rgba(255, 255, 255, 0.1);
    color: #eeeef8;
  }

  .btn-action.danger {
    color: rgba(248, 113, 113, 0.7);
    border-color: rgba(248, 113, 113, 0.15);
  }

  .btn-action.danger:hover {
    background: rgba(248, 113, 113, 0.08);
    color: #f87171;
    border-color: rgba(248, 113, 113, 0.3);
  }

  /* ── Delete modal ───────────────────────────────────────── */
  .modal-overlay {
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.6);
    backdrop-filter: blur(4px);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 50;
    padding: 1rem;
  }

  .modal {
    background: #16162a;
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 16px;
    padding: 1.75rem;
    max-width: 380px;
    width: 100%;
    box-shadow: 0 24px 80px rgba(0, 0, 0, 0.6);
  }

  .modal h3 {
    margin: 0 0 0.4rem;
    font-size: 1rem;
    font-weight: 700;
    color: #eeeef8;
  }

  .modal p {
    margin: 0 0 1.25rem;
    font-size: 0.85rem;
    color: rgba(200, 200, 225, 0.5);
    line-height: 1.5;
  }

  .modal-actions {
    display: flex;
    gap: 0.6rem;
    justify-content: flex-end;
  }

  .btn-secondary {
    background: transparent;
    color: rgba(200, 200, 225, 0.5);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 0.55rem 1rem;
    font-size: 0.85rem;
    font-family: inherit;
    cursor: pointer;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-secondary:hover {
    border-color: rgba(255, 255, 255, 0.2);
    color: rgba(200, 200, 225, 0.8);
  }

  .btn-secondary:disabled { opacity: 0.4; cursor: not-allowed; }

  .btn-danger {
    background: rgba(220, 38, 38, 0.12);
    color: #f87171;
    border: 1px solid rgba(220, 38, 38, 0.3);
    border-radius: 8px;
    padding: 0.55rem 1rem;
    font-size: 0.85rem;
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
    transition: background 0.15s;
  }

  .btn-danger:hover:not(:disabled) {
    background: rgba(220, 38, 38, 0.2);
  }

  .btn-danger:disabled { opacity: 0.4; cursor: not-allowed; }
</style>
