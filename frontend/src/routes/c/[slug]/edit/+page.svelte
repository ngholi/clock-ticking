<script lang="ts">
  import { onMount } from 'svelte';
  import { goto } from '$app/navigation';
  import CountdownDisplay from '$lib/components/CountdownDisplay.svelte';
  import LinkEditor from '$lib/components/LinkEditor.svelte';
  import SocialEditor from '$lib/components/SocialEditor.svelte';
  import { updateCountdown, deleteCountdown, updateCountdownAuth, deleteCountdownAuth } from '$lib/api.js';
  import type { CustomLink, SocialLinks } from '$lib/api.js';
  import type { PageData } from './$types';

  let { data }: { data: PageData } = $props();

  const THEMES = [
    { key: 'dusk',             label: 'Dusk',   bg: 'linear-gradient(135deg, #07060f, #140d28)' },
    { key: 'minimal-light',    label: 'Light',  bg: '#f5f4f1' },
    { key: 'minimal-dark',     label: 'Dark',   bg: 'linear-gradient(135deg, #080810, #10101e)' },
    { key: 'gradient-sunset',  label: 'Sunset', bg: 'linear-gradient(135deg, #1a1535, #a83520, #f5a833)' },
    { key: 'gradient-ocean',   label: 'Ocean',  bg: 'linear-gradient(135deg, #010c18, #093c5c, #0a6b5c)' },
    { key: 'bold-color',       label: 'Bold',   bg: 'linear-gradient(135deg, #110328, #3b0d80, #6d28d9)' },
  ];

  function toLocalInput(utcIso: string, tz: string): string {
    const date = new Date(utcIso);
    const str = date.toLocaleString('sv-SE', {
      timeZone: tz,
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit',
      hour12: false
    });
    return str.substring(0, 16).replace(' ', 'T');
  }

  const initialInput = toLocalInput(data.countdown.targetDatetime, data.countdown.timezone);

  let title = $state(data.countdown.title);
  let targetDatetimeInput = $state(initialInput);
  let timezone = $state(data.countdown.timezone);
  let description = $state(data.countdown.description ?? '');
  let theme = $state(data.countdown.theme);
  let customLinks = $state<CustomLink[]>(data.countdown.customLinks ?? []);
  let socialLinks = $state<SocialLinks>(data.countdown.socialLinks ?? {});

  // Snapshots for dirty tracking — updated after each successful save
  let savedTitle = $state(data.countdown.title);
  let savedDatetimeInput = $state(initialInput);
  let savedTimezone = $state(data.countdown.timezone);
  let savedDescription = $state(data.countdown.description ?? '');
  let savedTheme = $state(data.countdown.theme);
  let savedCustomLinks = $state<CustomLink[]>(data.countdown.customLinks ?? []);
  let savedSocialLinks = $state<SocialLinks>(data.countdown.socialLinks ?? {});

  // Preview datetime: use UTC ISO for initial accurate display; switch to input value when user edits
  let previewDatetime = $derived(
    targetDatetimeInput === initialInput
      ? data.countdown.targetDatetime
      : targetDatetimeInput + ':00'
  );

  let isDirty = $derived(
    title !== savedTitle ||
    targetDatetimeInput !== savedDatetimeInput ||
    timezone !== savedTimezone ||
    description !== savedDescription ||
    theme !== savedTheme ||
    JSON.stringify(customLinks) !== JSON.stringify(savedCustomLinks) ||
    JSON.stringify(socialLinks) !== JSON.stringify(savedSocialLinks)
  );

  let saving = $state(false);
  let saveError = $state('');
  let saveSuccess = $state(false);

  let showDeleteConfirm = $state(false);
  let deleting = $state(false);
  let deleteError = $state('');

  let timezones = $state<string[]>(['UTC']);
  let minDatetime = $state('');
  let copyMsg = $state('Copy link');

  onMount(() => {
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

  async function handleSave() {
    saveError = '';
    saveSuccess = false;
    saving = true;
    try {
      const dt = targetDatetimeInput.length === 16 ? targetDatetimeInput + ':00' : targetDatetimeInput;
      const payload = {
        title: title.trim(),
        targetDatetime: dt,
        timezone,
        description: description.trim() || undefined,
        theme,
        customLinks: customLinks.length ? customLinks : undefined,
        socialLinks: Object.values(socialLinks).some(Boolean) ? socialLinks : undefined,
      };
      if (data.isOwner) {
        await updateCountdownAuth(data.countdown.publicSlug, payload);
      } else {
        await updateCountdown(data.countdown.publicSlug, { ...payload, editToken: data.token! });
      }
      savedTitle = title;
      savedDatetimeInput = targetDatetimeInput;
      savedTimezone = timezone;
      savedDescription = description;
      savedTheme = theme;
      savedCustomLinks = JSON.parse(JSON.stringify(customLinks));
      savedSocialLinks = JSON.parse(JSON.stringify(socialLinks));
      saveSuccess = true;
      setTimeout(() => { saveSuccess = false; }, 3000);
    } catch (err) {
      saveError = (err as Error).message || 'Save failed. Please try again.';
    } finally {
      saving = false;
    }
  }

  async function handleDelete() {
    deleteError = '';
    deleting = true;
    try {
      if (data.isOwner) {
        await deleteCountdownAuth(data.countdown.publicSlug);
      } else {
        await deleteCountdown(data.countdown.publicSlug, data.token!);
      }
      goto('/');
    } catch (err) {
      deleteError = (err as Error).message || 'Delete failed. Please try again.';
      deleting = false;
      showDeleteConfirm = false;
    }
  }

  function shareUrl(): string {
    if (typeof window === 'undefined') return '';
    return `${window.location.origin}/c/${data.countdown.publicSlug}`;
  }

  async function copyShare() {
    try {
      await navigator.clipboard.writeText(shareUrl());
      copyMsg = 'Copied!';
    } catch {
      copyMsg = 'Failed';
    }
    setTimeout(() => { copyMsg = 'Copy link'; }, 2000);
  }
</script>

<svelte:head>
  <title>Edit: {data.countdown.title} — Clock Ticking</title>
</svelte:head>

<div class="editor-layout">
  <aside class="config-panel">
    <header class="panel-header">
      <h2>Edit Countdown</h2>
      {#if isDirty}
        <span class="unsaved-badge">Unsaved changes</span>
      {/if}
    </header>

    <div class="fields">
      <div class="field">
        <label for="title">Title <span class="req" aria-hidden="true">*</span></label>
        <input id="title" type="text" bind:value={title} maxlength="100" required autocomplete="off" />
        <span class="char-count">{title.length}/100</span>
      </div>

      <div class="field">
        <label for="targetDatetime">Target Date &amp; Time <span class="req" aria-hidden="true">*</span></label>
        <input id="targetDatetime" type="datetime-local" bind:value={targetDatetimeInput} min={minDatetime} />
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
        <label for="description">Description <span class="optional">(optional)</span></label>
        <textarea
          id="description"
          bind:value={description}
          maxlength="300"
          rows="3"
          placeholder="A short description shown on your countdown page..."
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
    </div>

    {#if saveError}
      <p class="msg error" role="alert">{saveError}</p>
    {/if}

    {#if saveSuccess}
      <p class="msg success" role="status">Saved successfully!</p>
    {/if}

    <div class="actions">
      <button class="btn-primary" onclick={handleSave} disabled={saving || !title.trim()}>
        {saving ? 'Saving…' : 'Save'}
      </button>
      <button class="btn-danger" onclick={() => { showDeleteConfirm = true; }}>
        Delete
      </button>
    </div>

    <div class="share-row">
      <button class="btn-copy-link" onclick={copyShare}>{copyMsg}</button>
      <a href="/c/{data.countdown.publicSlug}" target="_blank" rel="noopener" class="view-link">
        Open visitor page →
      </a>
    </div>
  </aside>

  <main class="preview-panel">
    <CountdownDisplay
      {title}
      targetDatetime={previewDatetime}
      {timezone}
      {description}
      {theme}
      customLinks={customLinks.length ? customLinks : null}
      socialLinks={Object.values(socialLinks).some(Boolean) ? socialLinks : null}
      compact={true}
    />
  </main>
</div>

{#if showDeleteConfirm}
  <div
    class="modal-overlay"
    role="dialog"
    aria-modal="true"
    aria-labelledby="delete-dialog-title"
  >
    <div class="modal">
      <h3 id="delete-dialog-title">Delete countdown?</h3>
      <p>This action is permanent and cannot be undone.</p>
      {#if deleteError}
        <p class="msg error" role="alert">{deleteError}</p>
      {/if}
      <div class="modal-actions">
        <button
          class="btn-secondary"
          onclick={() => { showDeleteConfirm = false; }}
          disabled={deleting}
        >
          Cancel
        </button>
        <button class="btn-danger" onclick={handleDelete} disabled={deleting}>
          {deleting ? 'Deleting…' : 'Delete'}
        </button>
      </div>
    </div>
  </div>
{/if}

<style>
  .editor-layout {
    display: grid;
    grid-template-columns: 420px 1fr;
    height: 100vh;
    overflow: hidden;
  }

  @media (max-width: 860px) {
    .editor-layout {
      grid-template-columns: 1fr;
      height: auto;
      overflow: visible;
    }
  }

  /* ── Config Panel ───────────────────────────────────────── */
  .config-panel {
    background: #0e0e1c;
    border-right: 1px solid rgba(255, 255, 255, 0.07);
    overflow-y: auto;
    display: flex;
    flex-direction: column;
  }

  .panel-header {
    padding: 1.25rem 1.5rem 1rem;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 0.5rem;
    flex-shrink: 0;
  }

  .panel-header h2 {
    font-size: 1rem;
    font-weight: 700;
    color: #eeeef8;
    margin: 0;
    letter-spacing: -0.01em;
  }

  .unsaved-badge {
    font-size: 0.68rem;
    font-weight: 600;
    color: #fcd34d;
    background: rgba(245, 158, 11, 0.12);
    border: 1px solid rgba(245, 158, 11, 0.25);
    border-radius: 999px;
    padding: 0.2rem 0.65rem;
    letter-spacing: 0.02em;
  }

  .fields {
    padding: 1.25rem 1.5rem;
    display: flex;
    flex-direction: column;
    gap: 1.1rem;
    flex: 1;
  }

  .field {
    display: flex;
    flex-direction: column;
    gap: 0.32rem;
    position: relative;
  }

  label {
    font-size: 0.8rem;
    font-weight: 500;
    color: rgba(200, 200, 225, 0.7);
  }

  .req { color: #f87171; }
  .optional { color: rgba(200, 200, 225, 0.38); font-weight: 400; }

  input[type='text'],
  input[type='datetime-local'],
  select,
  textarea {
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 0.5rem 0.7rem;
    font-size: 0.88rem;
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
    font-size: 0.7rem;
    color: rgba(200, 200, 225, 0.3);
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

  /* ── Messages ───────────────────────────────────────────── */
  .msg {
    margin: 0 1.5rem 0.5rem;
    font-size: 0.83rem;
    border-radius: 8px;
    padding: 0.55rem 0.75rem;
    flex-shrink: 0;
  }

  .msg.error {
    color: #fca5a5;
    background: rgba(220, 38, 38, 0.12);
    border: 1px solid rgba(220, 38, 38, 0.28);
  }

  .msg.success {
    color: #6ee7b7;
    background: rgba(16, 185, 129, 0.1);
    border: 1px solid rgba(16, 185, 129, 0.25);
  }

  /* ── Actions ────────────────────────────────────────────── */
  .actions {
    display: flex;
    gap: 0.6rem;
    padding: 0.25rem 1.5rem 1rem;
    flex-shrink: 0;
  }

  .btn-primary {
    flex: 1;
    background: linear-gradient(135deg, #6366f1 0%, #7c3aed 100%);
    color: #fff;
    border: none;
    border-radius: 8px;
    padding: 0.6rem 1.25rem;
    font-size: 0.88rem;
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
    transition: opacity 0.15s;
    box-shadow: 0 4px 20px rgba(99, 102, 241, 0.3);
  }

  .btn-primary:hover:not(:disabled) { opacity: 0.85; }
  .btn-primary:disabled { opacity: 0.4; cursor: not-allowed; }

  .btn-danger {
    background: transparent;
    color: #f87171;
    border: 1px solid rgba(248, 113, 113, 0.3);
    border-radius: 8px;
    padding: 0.6rem 1rem;
    font-size: 0.88rem;
    font-weight: 500;
    font-family: inherit;
    cursor: pointer;
    transition: background 0.15s, border-color 0.15s;
  }

  .btn-danger:hover:not(:disabled) {
    background: rgba(248, 113, 113, 0.1);
    border-color: rgba(248, 113, 113, 0.55);
  }

  .btn-danger:disabled { opacity: 0.4; cursor: not-allowed; }

  .share-row {
    display: flex;
    align-items: center;
    gap: 0.75rem;
    padding: 0.75rem 1.5rem 1.25rem;
    border-top: 1px solid rgba(255, 255, 255, 0.06);
    flex-shrink: 0;
  }

  .btn-copy-link {
    background: rgba(255, 255, 255, 0.06);
    color: rgba(200, 200, 225, 0.8);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 7px;
    padding: 0.42rem 0.9rem;
    font-size: 0.8rem;
    font-weight: 500;
    font-family: inherit;
    cursor: pointer;
    white-space: nowrap;
    transition: background 0.15s;
  }

  .btn-copy-link:hover { background: rgba(255, 255, 255, 0.1); }

  .view-link {
    font-size: 0.8rem;
    color: #a5b4fc;
    text-decoration: none;
  }

  .view-link:hover { text-decoration: underline; }

  /* ── Preview Panel ──────────────────────────────────────── */
  .preview-panel {
    background: #080810;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
  }

  /* ── Delete Modal ───────────────────────────────────────── */
  .modal-overlay {
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.65);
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
    margin: 0 0 0.5rem;
    font-size: 1.05rem;
    font-weight: 700;
    color: #eeeef8;
    letter-spacing: -0.015em;
  }

  .modal p {
    margin: 0 0 1rem;
    font-size: 0.88rem;
    color: rgba(200, 200, 225, 0.55);
    line-height: 1.5;
  }

  .modal-actions {
    display: flex;
    gap: 0.6rem;
    justify-content: flex-end;
  }

  .btn-secondary {
    background: transparent;
    color: rgba(200, 200, 225, 0.55);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 0.55rem 1rem;
    font-size: 0.86rem;
    font-family: inherit;
    cursor: pointer;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-secondary:hover {
    border-color: rgba(255, 255, 255, 0.2);
    color: rgba(200, 200, 225, 0.8);
  }

  .btn-secondary:disabled { opacity: 0.4; cursor: not-allowed; }
</style>
