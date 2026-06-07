<script lang="ts">
  import { cubicInOut } from 'svelte/easing';

  import type { CustomLink, SocialLinks } from '$lib/api.js';

  interface Props {
    title: string;
    targetDatetime: string;
    timezone: string;
    description?: string | null;
    theme?: string;
    compact?: boolean;
    customLinks?: CustomLink[] | null;
    socialLinks?: SocialLinks | null;
  }

  let { title, targetDatetime, timezone, description = null, theme = 'dusk', compact = false, customLinks = null, socialLinks = null }: Props = $props();

  let displayLinks = $derived(customLinks?.filter(l => l.label && l.url) ?? []);
  let displaySocial = $derived(socialLinks ?? {});
  let hasSocial = $derived(
    !!(displaySocial.twitter || displaySocial.instagram || displaySocial.facebook || displaySocial.youtube || displaySocial.tiktok)
  );

  let remaining = $state(0);
  let mounted = $state(false);

  let targetMs = $derived(new Date(targetDatetime).getTime());

  let formattedTarget = $derived(
    new Intl.DateTimeFormat('en-US', {
      timeZone: timezone,
      weekday: 'long',
      month: 'long',
      day: 'numeric',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    }).format(new Date(targetDatetime))
  );

  $effect(() => {
    mounted = true;
    const ms = targetMs;
    const initial = Math.max(0, ms - Date.now());
    remaining = initial;

    let localInterval: ReturnType<typeof setInterval> | null = null;
    if (initial > 0) {
      localInterval = setInterval(() => {
        remaining = Math.max(0, ms - Date.now());
        if (remaining === 0 && localInterval) {
          clearInterval(localInterval);
          localInterval = null;
        }
      }, 1000);
    }

    return () => {
      if (localInterval) clearInterval(localInterval);
    };
  });

  let days = $derived(Math.floor(remaining / 86_400_000));
  let hours = $derived(Math.floor((remaining % 86_400_000) / 3_600_000));
  let minutes = $derived(Math.floor((remaining % 3_600_000) / 60_000));
  let seconds = $derived(Math.floor((remaining % 60_000) / 1_000));
  let isExpired = $derived(mounted && remaining === 0);

  function pad(n: number): string {
    return String(n).padStart(2, '0');
  }

  // New digit rolls up into place from below
  function rollIn(_node: Element, { duration = 380 }: { duration?: number } = {}) {
    return {
      duration,
      easing: cubicInOut,
      css: (t: number) => `
        transform: translateY(${(1 - t) * 100}%);
        filter: blur(${(1 - t) * 2}px);
      `
    };
  }

  // Old digit rolls upward out of view
  function rollOut(_node: Element, { duration = 380 }: { duration?: number } = {}) {
    return {
      duration,
      easing: cubicInOut,
      css: (t: number) => `
        transform: translateY(-${(1 - t) * 100}%);
        filter: blur(${(1 - t) * 2}px);
      `
    };
  }
</script>

<div class="countdown theme-{theme}" class:compact>
  <div class="inner">
    <h1 class="countdown-title">{title}</h1>

    {#if description}
      <p class="countdown-description">{description}</p>
    {/if}

    {#if !mounted}
      <p class="target-text">Counting down to<br />{formattedTarget}</p>
    {:else if isExpired}
      <p class="timesup">Time's up!</p>
      <p class="target-text">{formattedTarget}</p>
    {:else}
      <div
        class="ticker"
        aria-live="polite"
        aria-label="{days} days, {pad(hours)} hours, {pad(minutes)} minutes, {pad(seconds)} seconds remaining"
      >
        <div class="segment">
          <div class="digit-track">
            {#key days}
              <span class="value" in:rollIn out:rollOut>{days}</span>
            {/key}
          </div>
          <span class="unit-label">DAYS</span>
        </div>
        <span class="sep" aria-hidden="true">:</span>
        <div class="segment">
          <div class="digit-track">
            {#key hours}
              <span class="value" in:rollIn out:rollOut>{pad(hours)}</span>
            {/key}
          </div>
          <span class="unit-label">HOURS</span>
        </div>
        <span class="sep" aria-hidden="true">:</span>
        <div class="segment">
          <div class="digit-track">
            {#key minutes}
              <span class="value" in:rollIn out:rollOut>{pad(minutes)}</span>
            {/key}
          </div>
          <span class="unit-label">MINUTES</span>
        </div>
        <span class="sep" aria-hidden="true">:</span>
        <div class="segment">
          <div class="digit-track">
            {#key seconds}
              <span class="value" in:rollIn out:rollOut>{pad(seconds)}</span>
            {/key}
          </div>
          <span class="unit-label">SECONDS</span>
        </div>
      </div>
      <p class="target-text">{formattedTarget} &nbsp;·&nbsp; {timezone}</p>
    {/if}

    {#if displayLinks.length > 0}
      <div class="links-row">
        {#each displayLinks as link}
          <a href={link.url} target="_blank" rel="noopener noreferrer" class="custom-link">{link.label}</a>
        {/each}
      </div>
    {/if}

    {#if hasSocial}
      <div class="social-row">
        {#if displaySocial.twitter}<a href={displaySocial.twitter} target="_blank" rel="noopener noreferrer" class="social-btn" aria-label="Twitter/X">𝕏</a>{/if}
        {#if displaySocial.instagram}<a href={displaySocial.instagram} target="_blank" rel="noopener noreferrer" class="social-btn" aria-label="Instagram">IG</a>{/if}
        {#if displaySocial.facebook}<a href={displaySocial.facebook} target="_blank" rel="noopener noreferrer" class="social-btn" aria-label="Facebook">fb</a>{/if}
        {#if displaySocial.youtube}<a href={displaySocial.youtube} target="_blank" rel="noopener noreferrer" class="social-btn" aria-label="YouTube">▶</a>{/if}
        {#if displaySocial.tiktok}<a href={displaySocial.tiktok} target="_blank" rel="noopener noreferrer" class="social-btn" aria-label="TikTok">♪</a>{/if}
      </div>
    {/if}
  </div>
</div>

<style>
  /* ── Base ───────────────────────────────────────────────── */
  .countdown {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: stretch;
    justify-content: center;
    min-height: 100vh;
    overflow: hidden;
    box-sizing: border-box;
  }

  .countdown.compact {
    min-height: 0;
    flex: 1;
  }

  .inner {
    position: relative;
    z-index: 2;
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    padding: 5rem 2rem;
    box-sizing: border-box;
  }

  .compact .inner {
    padding: 3rem 1.5rem;
  }

  /* ── Title ──────────────────────────────────────────────── */
  .countdown-title {
    font-size: clamp(1.8rem, 4.5vw, 3.75rem);
    font-weight: 700;
    letter-spacing: -0.028em;
    line-height: 1.1;
    margin: 0 0 0.6rem;
    max-width: 20ch;
  }

  /* ── Description ────────────────────────────────────────── */
  .countdown-description {
    font-size: clamp(0.9rem, 2vw, 1.05rem);
    line-height: 1.65;
    opacity: 0.68;
    margin: 0 0 2.5rem;
    max-width: 46ch;
  }

  /* ── Ticker ─────────────────────────────────────────────── */
  .ticker {
    display: flex;
    align-items: center;
    gap: 0.6rem;
    margin: 2rem 0 1.5rem;
    flex-wrap: wrap;
    justify-content: center;
  }

  /* ── Segment card ───────────────────────────────────────── */
  .segment {
    display: flex;
    flex-direction: column;
    align-items: center;
    min-width: 90px;
    padding: 1.5rem 1.25rem 1.15rem;
    border-radius: 20px;
  }

  /* ── Rolling digit container ────────────────────────────── */
  .digit-track {
    display: grid;
    place-items: center;
    overflow: hidden;
    font-size: clamp(2.75rem, 9vw, 5rem);
    height: 1em;
  }

  /* Both old and new digits share this cell during the roll */
  .value {
    grid-area: 1 / 1;
    font-weight: 700;
    line-height: 1;
    letter-spacing: -0.03em;
    font-variant-numeric: tabular-nums;
    will-change: transform, filter;
  }

  @media (prefers-reduced-motion: reduce) {
    .value {
      filter: none !important;
      transform: none !important;
    }
  }

  /* ── Unit label ─────────────────────────────────────────── */
  .unit-label {
    font-size: 0.58rem;
    text-transform: uppercase;
    letter-spacing: 0.22em;
    margin-top: 0.65rem;
    font-weight: 600;
    opacity: 0.52;
  }

  /* ── Separator ──────────────────────────────────────────── */
  .sep {
    font-size: clamp(1.75rem, 5vw, 2.75rem);
    font-weight: 200;
    line-height: 1;
    opacity: 0.22;
    padding-bottom: 1.8rem;
    flex-shrink: 0;
  }

  /* ── Expired state ──────────────────────────────────────── */
  .timesup {
    font-size: clamp(2.5rem, 7vw, 4.75rem);
    font-weight: 800;
    letter-spacing: -0.035em;
    margin: 1.5rem 0 0.75rem;
    line-height: 1;
  }

  /* ── Target date line ───────────────────────────────────── */
  .target-text {
    font-size: 0.77rem;
    letter-spacing: 0.03em;
    line-height: 1.65;
    opacity: 0.42;
    margin: 0.2rem 0 0;
  }

  /* ══════════════════════════════════════════════════════════
     THEMES
     ══════════════════════════════════════════════════════════ */

  /* ── Dusk (default) ─────────────────────────────────────── */
  .theme-dusk {
    background: linear-gradient(160deg, #07060f 0%, #0e0b1f 50%, #140d28 100%);
    color: #f0eeff;
    font-family:
      'Inter',
      -apple-system,
      BlinkMacSystemFont,
      'Segoe UI',
      sans-serif;
  }

  .theme-dusk::before {
    content: '';
    position: absolute;
    inset: 0;
    background:
      radial-gradient(ellipse 60% 50% at 80% 20%, rgba(168, 85, 247, 0.08) 0%, transparent 70%),
      radial-gradient(ellipse 50% 40% at 20% 80%, rgba(249, 115, 22, 0.06) 0%, transparent 70%);
    pointer-events: none;
    z-index: 0;
  }

  .theme-dusk .inner {
    align-items: flex-start;
    text-align: left;
    padding: 6rem clamp(2rem, 8vw, 8rem);
    max-width: 860px;
  }

  .theme-dusk.compact .inner {
    padding: 3rem clamp(1.5rem, 5vw, 4rem);
  }

  .theme-dusk .countdown-title {
    font-size: clamp(3rem, 6.5vw, 6rem);
    line-height: 1.05;
    letter-spacing: -0.04em;
    margin-bottom: 1rem;
    background: linear-gradient(115deg, #ffffff 0%, #ffffff 40%, #fb923c 62%, #c084fc 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
  }

  .theme-dusk .countdown-description {
    font-size: clamp(0.88rem, 1.8vw, 1rem);
    line-height: 1.72;
    opacity: 0.55;
    margin-bottom: 3rem;
    max-width: 44ch;
  }

  .theme-dusk .ticker {
    justify-content: flex-start;
    gap: clamp(1.5rem, 4vw, 3.5rem);
    margin: 2.5rem 0 1.25rem;
    flex-wrap: nowrap;
  }

  .theme-dusk .segment {
    background: none;
    border: none;
    box-shadow: none;
    padding: 0;
    min-width: 0;
    align-items: flex-start;
    flex-shrink: 1;
  }

  .theme-dusk .digit-track {
    font-size: clamp(3rem, 6vw, 5.5rem);
  }

  .theme-dusk .value {
    font-weight: 800;
    letter-spacing: -0.04em;
  }

  .theme-dusk .unit-label {
    font-size: 0.6rem;
    letter-spacing: 0.2em;
    opacity: 0.38;
    margin-top: 0.55rem;
    font-weight: 500;
  }

  .theme-dusk .sep {
    display: none;
  }

  .theme-dusk .target-text {
    font-size: 0.75rem;
    letter-spacing: 0.04em;
    opacity: 0.35;
    margin-top: 1.75rem;
  }

  .theme-dusk .timesup {
    background: linear-gradient(115deg, #fb923c 0%, #c084fc 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
  }

  /* ── Minimal Light ──────────────────────────────────────── */
  .theme-minimal-light {
    background: #f5f4f1;
    color: #111827;
  }

  .theme-minimal-light .segment {
    background: #ffffff;
    border: 1px solid rgba(0, 0, 0, 0.07);
    box-shadow:
      0 2px 8px rgba(0, 0, 0, 0.04),
      0 8px 32px rgba(0, 0, 0, 0.05);
  }

  .theme-minimal-light .sep {
    opacity: 0.18;
  }

  /* ── Minimal Dark ───────────────────────────────────────── */
  .theme-minimal-dark {
    background: linear-gradient(160deg, #080810 0%, #10101e 100%);
    color: #eeeef8;
  }

  .theme-minimal-dark .segment {
    background: rgba(255, 255, 255, 0.045);
    border: 1px solid rgba(255, 255, 255, 0.08);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    box-shadow:
      0 8px 40px rgba(0, 0, 0, 0.5),
      inset 0 1px 0 rgba(255, 255, 255, 0.06);
  }

  /* ── Gradient Sunset — "Dusk" split composition ─────────── */

  /* Left half: dark midnight-purple/slate → right half: warm sunset with mountain silhouettes */
  .theme-gradient-sunset {
    background: linear-gradient(
      to right,
      #0c0a1e 0%,
      #1a1535 20%,
      #231540 40%,
      #5a1855 50%,
      #a83520 57%,
      #e07030 65%,
      #f5a833 71%,
      #e07030 77%,
      #a83520 83%,
      #7b1d65 89%,
      #2a0e48 95%,
      #180a2a 100%
    );
    color: #fff;
  }

  /* Warm sun-glow in the right half */
  .theme-gradient-sunset::before {
    content: '';
    position: absolute;
    inset: 0;
    background:
      radial-gradient(ellipse 38% 32% at 70% 40%, rgba(255, 210, 80, 0.22) 0%, transparent 70%),
      radial-gradient(ellipse 55% 45% at 65% 55%, rgba(240, 110, 20, 0.15) 0%, transparent 70%);
    pointer-events: none;
    z-index: 0;
  }

  /* Mountain silhouettes at the bottom */
  .theme-gradient-sunset::after {
    content: '';
    position: absolute;
    bottom: 0;
    left: 0;
    right: 0;
    height: 40%;
    background: linear-gradient(to bottom, #100622 0%, #0a0418 55%, #070314 100%);
    clip-path: polygon(
      0% 100%, 0% 75%,
      2.5% 60%, 5% 48%, 7.5% 63%, 10% 40%,
      13% 55%, 16% 28%, 19% 47%,
      22% 63%, 25% 22%, 28% 40%,
      31% 53%, 35% 8%,
      38% 33%, 41% 18%,
      44% 37%, 47% 51%,
      50% 20%, 53% 36%,
      56% 47%, 59% 13%,
      62% 30%, 65% 20%, 68% 39%,
      71% 26%, 74% 41%, 77% 28%,
      80% 46%, 83% 34%, 86% 49%,
      89% 37%, 92% 53%, 95% 43%,
      98% 57%, 100% 63%,
      100% 100%
    );
    pointer-events: none;
    z-index: 1;
  }

  .theme-gradient-sunset .segment {
    background: rgba(255, 255, 255, 0.09);
    border: 1px solid rgba(255, 210, 130, 0.2);
    backdrop-filter: blur(16px);
    -webkit-backdrop-filter: blur(16px);
    box-shadow:
      0 8px 40px rgba(190, 55, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1);
  }

  /* ── Gradient Ocean ─────────────────────────────────────── */
  .theme-gradient-ocean {
    background: linear-gradient(160deg, #010c18 0%, #091e38 34%, #093c5c 62%, #0a6b5c 100%);
    color: #dff3ff;
  }

  .theme-gradient-ocean::before {
    content: '';
    position: absolute;
    inset: 0;
    background:
      radial-gradient(ellipse 72% 52% at 80% 18%, rgba(0, 160, 230, 0.15) 0%, transparent 68%),
      radial-gradient(ellipse 62% 48% at 18% 82%, rgba(0, 185, 165, 0.13) 0%, transparent 68%);
    pointer-events: none;
  }

  .theme-gradient-ocean .segment {
    background: rgba(255, 255, 255, 0.055);
    border: 1px solid rgba(80, 210, 255, 0.15);
    backdrop-filter: blur(16px);
    -webkit-backdrop-filter: blur(16px);
    box-shadow:
      0 8px 40px rgba(10, 80, 160, 0.3),
      inset 0 1px 0 rgba(255, 255, 255, 0.07);
  }

  /* ── Bold Color ─────────────────────────────────────────── */
  .theme-bold-color {
    background: linear-gradient(160deg, #110328 0%, #3b0d80 46%, #6d28d9 100%);
    color: #fff;
  }

  .theme-bold-color::before {
    content: '';
    position: absolute;
    inset: 0;
    background:
      radial-gradient(ellipse 72% 52% at 50% 5%, rgba(190, 120, 255, 0.22) 0%, transparent 68%),
      radial-gradient(ellipse 80% 60% at 50% 105%, rgba(80, 0, 180, 0.28) 0%, transparent 65%);
    pointer-events: none;
  }

  .theme-bold-color .segment {
    background: rgba(255, 255, 255, 0.09);
    border: 1px solid rgba(215, 175, 255, 0.2);
    backdrop-filter: blur(16px);
    -webkit-backdrop-filter: blur(16px);
    box-shadow:
      0 8px 40px rgba(80, 0, 200, 0.35),
      inset 0 1px 0 rgba(255, 255, 255, 0.1);
  }

  /* ── Custom links ───────────────────────────────────────── */
  .links-row {
    display: flex;
    flex-wrap: wrap;
    gap: 0.55rem;
    justify-content: center;
    margin-top: 2rem;
  }

  .custom-link {
    display: inline-block;
    padding: 0.5rem 1.1rem;
    border-radius: 999px;
    border: 1px solid currentColor;
    font-size: 0.82rem;
    font-weight: 500;
    text-decoration: none;
    opacity: 0.72;
    transition: opacity 0.15s;
  }

  .custom-link:hover { opacity: 1; }

  /* ── Social links ───────────────────────────────────────── */
  .social-row {
    display: flex;
    gap: 0.55rem;
    justify-content: center;
    margin-top: 1rem;
  }

  .social-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    border: 1px solid currentColor;
    font-size: 0.78rem;
    font-weight: 600;
    text-decoration: none;
    opacity: 0.58;
    transition: opacity 0.15s;
  }

  .social-btn:hover { opacity: 1; }

  /* Dusk overrides: left-align */
  .theme-dusk .links-row,
  .theme-dusk .social-row {
    justify-content: flex-start;
  }
</style>
