<script lang="ts">
  import CountdownDisplay from '$lib/components/CountdownDisplay.svelte';
  import type { PageData } from './$types';

  let { data }: { data: PageData } = $props();

  const { countdown } = data;
</script>

<svelte:head>
  <title>{countdown.title} — Clock Ticking</title>
  <meta name="description" content={countdown.description ?? `Counting down to ${countdown.title}`} />
  <meta property="og:title" content="{countdown.title} — Clock Ticking" />
  <meta property="og:description" content={countdown.description ?? `Counting down to ${countdown.title}`} />
</svelte:head>

<CountdownDisplay
  title={countdown.title}
  targetDatetime={countdown.targetDatetime}
  timezone={countdown.timezone}
  description={countdown.description}
  theme={countdown.theme}
  customLinks={countdown.customLinks}
  socialLinks={countdown.socialLinks}
/>
