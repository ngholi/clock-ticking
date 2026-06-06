<script lang="ts">
  import { onMount, onDestroy } from 'svelte';

  interface Props {
    title: string;
    targetDatetime: string;
    timezone: string;
    description?: string | null;
    theme?: string;
  }

  let { title, targetDatetime, timezone, description = null, theme = 'minimal-light' }: Props = $props();

  const targetMs = new Date(targetDatetime).getTime();

  let remaining = $state(0);
  let mounted = $state(false);
  let interval: ReturnType<typeof setInterval> | null = null;

  onMount(() => {
    mounted = true;
    remaining = Math.max(0, targetMs - Date.now());
    if (remaining > 0) {
      interval = setInterval(() => {
        remaining = Math.max(0, targetMs - Date.now());
        if (remaining === 0 && interval) {
          clearInterval(interval);
          interval = null;
        }
      }, 1000);
    }
  });

  onDestroy(() => {
    if (interval) clearInterval(interval);
  });

  let days = $derived(Math.floor(remaining / 86_400_000));
  let hours = $derived(Math.floor((remaining % 86_400_000) / 3_600_000));
  let minutes = $derived(Math.floor((remaining % 3_600_000) / 60_000));
  let seconds = $derived(Math.floor((remaining % 60_000) / 1_000));
  let isExpired = $derived(mounted && remaining === 0);

  function pad(n: number): string {
    return String(n).padStart(2, '0');
  }

  const formattedTarget = new Intl.DateTimeFormat('en-US', {
    timeZone: timezone,
    dateStyle: 'long',
    timeStyle: 'short'
  }).format(new Date(targetDatetime));
</script>

<div class="countdown theme-{theme}">
  <h1 class="countdown-title">{title}</h1>
  {#if description}
    <p class="countdown-description">{description}</p>
  {/if}

  {#if !mounted}
    <p class="target-text">Countdown to {formattedTarget} ({timezone})</p>
  {:else if isExpired}
    <p class="timesup">Time's up!</p>
    <p class="target-text">Target was {formattedTarget} ({timezone})</p>
  {:else}
    <div
      class="ticker"
      aria-live="polite"
      aria-label="{days} days, {pad(hours)} hours, {pad(minutes)} minutes, {pad(seconds)} seconds remaining"
    >
      <span class="segment">
        <span class="value">{days}</span>
        <span class="unit-label">d</span>
      </span>
      <span class="colon">:</span>
      <span class="segment">
        <span class="value">{pad(hours)}</span>
        <span class="unit-label">h</span>
      </span>
      <span class="colon">:</span>
      <span class="segment">
        <span class="value">{pad(minutes)}</span>
        <span class="unit-label">m</span>
      </span>
      <span class="colon">:</span>
      <span class="segment">
        <span class="value">{pad(seconds)}</span>
        <span class="unit-label">s</span>
      </span>
    </div>
    <p class="target-text">{formattedTarget} &middot; {timezone}</p>
  {/if}
</div>

<style>
  .countdown {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
    padding: 4rem 2rem;
    min-height: 100vh;
    box-sizing: border-box;
  }

  .countdown-title {
    font-size: clamp(1.8rem, 5vw, 3rem);
    font-weight: 700;
    margin: 0 0 0.5rem;
    line-height: 1.2;
  }

  .countdown-description {
    font-size: 1.1rem;
    opacity: 0.7;
    margin: 0 0 2rem;
    max-width: 42ch;
  }

  .ticker {
    display: flex;
    align-items: flex-end;
    gap: 0.1rem;
    margin: 1.5rem 0 0.75rem;
    flex-wrap: wrap;
    justify-content: center;
  }

  .segment {
    display: flex;
    flex-direction: column;
    align-items: center;
    min-width: 4rem;
  }

  .value {
    font-size: clamp(3rem, 10vw, 5rem);
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    line-height: 1;
  }

  .unit-label {
    font-size: 0.7rem;
    text-transform: uppercase;
    letter-spacing: 0.12em;
    opacity: 0.55;
    margin-top: 0.3rem;
  }

  .colon {
    font-size: clamp(2rem, 7vw, 3.5rem);
    font-weight: 300;
    opacity: 0.35;
    padding-bottom: 1.4rem;
    line-height: 1;
  }

  .timesup {
    font-size: clamp(2rem, 6vw, 3.5rem);
    font-weight: 700;
    margin: 1.5rem 0 0.5rem;
  }

  .target-text {
    font-size: 0.82rem;
    opacity: 0.5;
    margin: 0.5rem 0 0;
    letter-spacing: 0.02em;
  }

  /* — Themes — */
  .theme-minimal-light {
    background: #ffffff;
    color: #111827;
  }

  .theme-minimal-dark {
    background: #111827;
    color: #f9fafb;
  }

  .theme-gradient-sunset {
    background: linear-gradient(135deg, #f97316 0%, #ec4899 100%);
    color: #ffffff;
  }

  .theme-gradient-ocean {
    background: linear-gradient(135deg, #0ea5e9 0%, #0d9488 100%);
    color: #ffffff;
  }

  .theme-bold-color {
    background: #7c3aed;
    color: #ffffff;
  }
  .theme-bold-color .value {
    font-size: clamp(4rem, 12vw, 6.5rem);
  }
</style>
